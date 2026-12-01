package com.example.project.network

import com.example.project.auth.*
import com.example.project.chat.*
import com.example.project.claims.*
import com.example.project.notifications.Notification
import com.example.project.profile.*
import com.example.project.reports.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ==========================================
    // AUTHENTICATION & OTP
    // ==========================================
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ResponseBody>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: SendOtpRequest): Response<ResponseBody>

    @POST("auth/verify-reset-otp")
    suspend fun verifyResetOtp(@Body request: VerifyOtpRequest): Response<ResponseBody>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ResponseBody>

    @POST("otp/send")
    suspend fun sendOtp(@Body request: SendOtpRequest): Response<ResponseBody>

    @POST("otp/verify")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<ResponseBody>

    // ==========================================
    // REPORTS
    // ==========================================
    @POST("reports")
    suspend fun createReport(@Body request: CreateReportRequest): Response<ResponseBody>

    @GET("reports/nearby")
    suspend fun getNearbyReports(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("radiusKm") radiusKm: Double = 5.0,
        @Query("type") type: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50
    ): Response<List<NearbyReportResponse>>

    @GET("reports")
    suspend fun getReports(): Response<List<Report>>

    @GET("reports/{id}")
    suspend fun getReportById(@Path("id") id: String): Response<Report>

    // ==========================================
    // PROFILE
    // ==========================================
    @GET("profile/{userId}")
    suspend fun getProfile(@Path("userId") userId: String): Response<User>

    @PUT("profile/{userId}")
    suspend fun updateProfile(@Path("userId") userId: String, @Body request: UpdateProfileRequest): Response<ResponseBody>

    @PUT("profile/change-password")
    suspend fun changePassword(@Body request: com.example.project.auth.ChangePasswordRequest): Response<ResponseBody>

    // ==========================================
    // DIRECT USER-TO-USER CHAT & CONVERSATIONS
    // ==========================================
    @POST("chat/conversations")
    suspend fun createOrGetConversation(@Body request: CreateConversationRequest): Response<ConversationResponse>

    @GET("chat/conversations")
    suspend fun getUserConversations(): Response<List<ConversationResponse>>

    @GET("chat/conversations/{conversationId}")
    suspend fun getConversationById(@Path("conversationId") conversationId: String): Response<ConversationResponse>

    @GET("chat/conversations/{conversationId}/messages")
    suspend fun getConversationMessages(@Path("conversationId") conversationId: String): Response<List<ChatMessageDto>>

    @POST("chat/conversations/{conversationId}/messages")
    suspend fun sendMessageRest(
        @Path("conversationId") conversationId: String,
        @Body payload: SendChatMessagePayload
    ): Response<ChatMessageDto>

    @PUT("chat/conversations/{conversationId}/read")
    suspend fun markConversationAsRead(@Path("conversationId") conversationId: String): Response<ResponseBody>

    // ==========================================
    // PEER-TO-PEER CLAIMS & HANDOVER VERIFICATION
    // ==========================================
    @POST("claims/peer")
    suspend fun initiatePeerClaim(
        @Query("reportId") reportId: String,
        @Query("conversationId") conversationId: String? = null
    ): Response<Claim>

    @GET("claims/my")
    suspend fun getUserClaims(): Response<List<Claim>>

    @GET("claims/{id}/handover")
    suspend fun getHandoverStatus(@Path("id") id: String): Response<HandoverStatusResponse>

    @POST("claims/{id}/handover/initiate")
    suspend fun initiateHandover(@Path("id") id: String): Response<HandoverStatusResponse>

    @POST("claims/{id}/handover/verify")
    suspend fun verifyHandoverCode(
        @Path("id") id: String,
        @Body request: VerifyHandoverRequest
    ): Response<HandoverStatusResponse>

    @POST("claims/{id}/handover/confirm")
    suspend fun confirmHandover(@Path("id") id: String): Response<HandoverStatusResponse>

    @POST("claims/{id}/handover/cancel")
    suspend fun cancelHandover(@Path("id") id: String): Response<HandoverStatusResponse>

    // LEGACY CLAIMS
    @POST("claims")
    suspend fun createClaim(@Body request: CreateClaimRequest): Response<ResponseBody>

    @GET("claims/report/{reportId}")
    suspend fun getClaimsByReport(@Path("reportId") reportId: String): Response<List<Claim>>

    @PUT("claims/{id}/handover")
    suspend fun markAsReturned(@Path("id") id: String): Response<ResponseBody>

    // ==========================================
    // NOTIFICATIONS
    // ==========================================
    @GET("notifications/{userId}")
    suspend fun getNotifications(@Path("userId") userId: String): Response<List<Notification>>

    @PUT("notifications/{userId}/read")
    suspend fun markNotificationsAsRead(@Path("userId") userId: String): Response<ResponseBody>

    // ==========================================
    // ADMIN (LEGACY DESK)
    // ==========================================
    @GET("admin/claims")
    suspend fun getAdminClaims(): Response<List<Claim>>

    @PUT("admin/claims/{id}/approve")
    suspend fun approveClaim(@Path("id") id: String): Response<ResponseBody>

    @PUT("admin/claims/{id}/reject")
    suspend fun rejectClaim(@Path("id") id: String): Response<ResponseBody>
}
