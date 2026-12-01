package com.example.project.network

import android.content.Context
import android.os.Build
import com.example.project.common.Constants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
    fun getDefaultBaseUrl(): String {
        val isEmulator = Build.FINGERPRINT.startsWith("generic") || Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("Emulator") || Build.MODEL.contains("Android SDK") ||
            Build.PRODUCT.contains("sdk")
        return if (isEmulator) Constants.EMULATOR_URL else Constants.BASE_URL
    }

    fun getBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val defaultUrl = getDefaultBaseUrl()
        val url = resolveServerUrl(prefs.getString(Constants.KEY_SERVER_URL, null),
            prefs.getString(Constants.KEY_DEFAULT_SERVER_URL, null), defaultUrl,
            prefs.getBoolean(Constants.KEY_SERVER_URL_IS_CUSTOM, false))
        prefs.edit().putString(Constants.KEY_SERVER_URL, url)
            .putString(Constants.KEY_DEFAULT_SERVER_URL, defaultUrl).apply()
        return url
    }

    fun setBaseUrl(context: Context, newUrl: String) {
        val cleanUrl = normalizeServerUrl(newUrl)
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(Constants.KEY_SERVER_URL, cleanUrl)
            .putBoolean(Constants.KEY_SERVER_URL_IS_CUSTOM, true)
            .apply()
    }

    fun resetBaseUrl(context: Context) {
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(Constants.KEY_SERVER_URL)
            .remove(Constants.KEY_SERVER_URL_IS_CUSTOM)
            .apply()
    }

    suspend fun testServerConnection(url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = normalizeServerUrl(url)
            val testClient = OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build()
            val request = okhttp3.Request.Builder()
                .url("${cleanUrl}health")
                .get()
                .build()
            testClient.newCall(request).execute().use { response ->
                response.isSuccessful && response.body?.string()?.let {
                    val json = org.json.JSONObject(it)
                    json.optString("service") == "find-it" && json.optString("status") == "UP"
                } == true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun getApi(context: Context): ApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(context))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val baseUrl = getBaseUrl(context)

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(ApiService::class.java)
    }
}

