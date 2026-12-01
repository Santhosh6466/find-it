package com.example.project.network

import android.content.Context
import android.util.Log
import com.example.project.chat.ChatMessageDto
import com.example.project.chat.ReadReceiptPayload
import com.example.project.chat.SendChatMessagePayload
import com.example.project.chat.TypingIndicatorPayload
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class StompConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

/**
 * Lightweight native STOMP-over-WebSocket client built on OkHttp.
 * Handles JWT handshake authentication, topic subscription, ping/heartbeat, and auto-reconnect.
 */
class StompChatClient private constructor(private val context: Context) {

    private val tag = "STOMP_CLIENT"
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // Keep-alive for WebSocket
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var webSocket: WebSocket? = null
    private var subCounter = AtomicInteger(1)
    private var reconnectJob: Job? = null
    private var isExplicitDisconnect = false
    private var cachedToken: String? = null

    // Reactive StateFlows
    private val _connectionState = MutableStateFlow(StompConnectionState.DISCONNECTED)
    val connectionState: StateFlow<StompConnectionState> = _connectionState

    private val _incomingMessages = MutableSharedFlow<ChatMessageDto>(extraBufferCapacity = 50)
    val incomingMessages: SharedFlow<ChatMessageDto> = _incomingMessages

    private val _typingEvents = MutableSharedFlow<TypingIndicatorPayload>(extraBufferCapacity = 50)
    val typingEvents: SharedFlow<TypingIndicatorPayload> = _typingEvents

    private val _readReceipts = MutableSharedFlow<ReadReceiptPayload>(extraBufferCapacity = 50)
    val readReceipts: SharedFlow<ReadReceiptPayload> = _readReceipts

    private val _handoverUpdates = MutableSharedFlow<Map<String, Any>>(extraBufferCapacity = 50)
    val handoverUpdates: SharedFlow<Map<String, Any>> = _handoverUpdates

    companion object {
        @Volatile
        private var instance: StompChatClient? = null

        fun getInstance(context: Context): StompChatClient {
            return instance ?: synchronized(this) {
                instance ?: StompChatClient(context.applicationContext).also { instance = it }
            }
        }
    }

    /**
     * Connect to backend STOMP WebSocket at ws://<host>:<port>/ws
     */
    fun connect() {
        val token = TokenManager.getToken(context)
        if (token == null) {
            Log.w(tag, "Cannot connect STOMP: No JWT token found in TokenManager")
            _connectionState.value = StompConnectionState.DISCONNECTED
            return
        }

        cachedToken = token
        isExplicitDisconnect = false

        if (_connectionState.value == StompConnectionState.CONNECTED ||
            _connectionState.value == StompConnectionState.CONNECTING) {
            return
        }

        _connectionState.value = StompConnectionState.CONNECTING

        // Resolve WS URL from RetrofitInstance base URL
        val httpUrl = RetrofitInstance.getBaseUrl(context)
        val wsUrl = httpUrl
            .replace("https://", "wss://")
            .replace("http://", "ws://")
            .trimEnd('/') + "/ws"

        Log.d(tag, "Connecting to STOMP WebSocket: $wsUrl")

        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                Log.d(tag, "Underlying WebSocket opened. Sending STOMP CONNECT frame...")
                sendStompConnect(ws, token)
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleStompFrame(text)
            }

            override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                Log.d(tag, "WebSocket closing: $code / $reason")
                _connectionState.value = StompConnectionState.DISCONNECTED
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                Log.d(tag, "WebSocket closed: $code / $reason")
                _connectionState.value = StompConnectionState.DISCONNECTED
                if (!isExplicitDisconnect) scheduleReconnect()
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.e(tag, "WebSocket failure: ${t.message}")
                _connectionState.value = StompConnectionState.ERROR
                if (!isExplicitDisconnect) scheduleReconnect()
            }
        })
    }

    private fun sendStompConnect(ws: WebSocket, token: String) {
        val connectFrame = buildString {
            append("CONNECT\n")
            append("accept-version:1.2,1.1,1.0\n")
            append("heart-beat:10000,10000\n")
            append("Authorization:Bearer $token\n")
            append("\n")
            append('\u0000')
        }
        ws.send(connectFrame)
    }

    private fun handleStompFrame(raw: String) {
        val lines = raw.split("\n")
        if (lines.isEmpty()) return

        val command = lines[0].trim()

        when (command) {
            "CONNECTED" -> {
                Log.i(tag, "STOMP protocol connected! Subscribing to user queues...")
                _connectionState.value = StompConnectionState.CONNECTED
                subscribeToUserQueues()
            }
            "MESSAGE" -> {
                parseAndDispatchMessage(raw)
            }
            "ERROR" -> {
                Log.e(tag, "STOMP ERROR received from server: $raw")
                _connectionState.value = StompConnectionState.ERROR
            }
            else -> {
                // Heartbeat / ping
            }
        }
    }

    private fun subscribeToUserQueues() {
        subscribe("/user/queue/messages")
        subscribe("/user/queue/typing")
        subscribe("/user/queue/read-receipts")
        subscribe("/user/queue/handover")
        subscribe("/user/queue/notifications")
    }

    private fun subscribe(destination: String) {
        val subId = "sub-${subCounter.getAndIncrement()}"
        val frame = buildString {
            append("SUBSCRIBE\n")
            append("id:$subId\n")
            append("destination:$destination\n")
            append("ack:auto\n")
            append("\n")
            append('\u0000')
        }
        webSocket?.send(frame)
        Log.d(tag, "Subscribed to $destination with id=$subId")
    }

    private fun parseAndDispatchMessage(raw: String) {
        val parts = raw.split("\n\n", limit = 2)
        if (parts.size < 2) return

        val headers = parts[0].split("\n")
        var destination = ""
        for (h in headers) {
            if (h.startsWith("destination:")) {
                destination = h.substringAfter("destination:").trim()
            }
        }

        val body = parts[1].trimEnd('\u0000', '\n', '\r')

        scope.launch {
            try {
                when {
                    destination.endsWith("/queue/messages") -> {
                        val messageDto = gson.fromJson(body, ChatMessageDto::class.java)
                        if (messageDto != null) {
                            _incomingMessages.emit(messageDto)
                        }
                    }
                    destination.endsWith("/queue/typing") -> {
                        val typing = gson.fromJson(body, TypingIndicatorPayload::class.java)
                        if (typing != null) {
                            _typingEvents.emit(typing)
                        }
                    }
                    destination.endsWith("/queue/read-receipts") -> {
                        val receipt = gson.fromJson(body, ReadReceiptPayload::class.java)
                        if (receipt != null) {
                            _readReceipts.emit(receipt)
                        }
                    }
                    destination.endsWith("/queue/handover") -> {
                        @Suppress("UNCHECKED_CAST")
                        val map = gson.fromJson(body, Map::class.java) as? Map<String, Any>
                        if (map != null) {
                            _handoverUpdates.emit(map)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(tag, "Error parsing STOMP frame body for dest: $destination", e)
            }
        }
    }

    /**
     * Send chat message via STOMP to /app/chat.send
     */
    fun sendChatMessage(conversationId: String, text: String): Boolean {
        if (_connectionState.value != StompConnectionState.CONNECTED || webSocket == null) {
            Log.w(tag, "STOMP not connected. Falling back to REST.")
            return false
        }

        val payload = gson.toJson(SendChatMessagePayload(conversationId, text.trim()))
        val frame = buildString {
            append("SEND\n")
            append("destination:/app/chat.send\n")
            append("content-type:application/json\n")
            append("\n")
            append(payload)
            append('\u0000')
        }
        return webSocket?.send(frame) ?: false
    }

    /**
     * Send typing indicator via STOMP to /app/chat.typing
     */
    fun sendTyping(conversationId: String, isTyping: Boolean) {
        if (_connectionState.value != StompConnectionState.CONNECTED || webSocket == null) return

        val payload = gson.toJson(TypingIndicatorPayload(conversationId, isTyping))
        val frame = buildString {
            append("SEND\n")
            append("destination:/app/chat.typing\n")
            append("content-type:application/json\n")
            append("\n")
            append(payload)
            append('\u0000')
        }
        webSocket?.send(frame)
    }

    /**
     * Send read receipt via STOMP to /app/chat.read
     */
    fun sendReadReceipt(conversationId: String) {
        if (_connectionState.value != StompConnectionState.CONNECTED || webSocket == null) return

        val payload = gson.toJson(ReadReceiptPayload(conversationId))
        val frame = buildString {
            append("SEND\n")
            append("destination:/app/chat.read\n")
            append("content-type:application/json\n")
            append("\n")
            append(payload)
            append('\u0000')
        }
        webSocket?.send(frame)
    }

    private fun scheduleReconnect() {
        if (isExplicitDisconnect) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3000)
            Log.d(tag, "Attempting STOMP reconnect...")
            connect()
        }
    }

    fun disconnect() {
        isExplicitDisconnect = true
        reconnectJob?.cancel()
        try {
            val frame = "DISCONNECT\n\n\u0000"
            webSocket?.send(frame)
            webSocket?.close(1000, "User disconnected")
        } catch (_: Exception) {}
        webSocket = null
        _connectionState.value = StompConnectionState.DISCONNECTED
    }
}

