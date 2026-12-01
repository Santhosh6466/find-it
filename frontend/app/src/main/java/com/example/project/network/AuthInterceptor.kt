package com.example.project.network

import android.content.Context
import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val context: Context) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = TokenManager.getToken(context)
        val request = chain.request().newBuilder()
        
        if (token != null) {
            request.addHeader("Authorization", "Bearer $token")
            Log.d("APP_DEBUG", "AuthInterceptor: Attaching Token to ${chain.request().url}")
        } else {
            Log.d("APP_DEBUG", "AuthInterceptor: No Token found for ${chain.request().url}")
        }
        
        return chain.proceed(request.build())
    }
}
