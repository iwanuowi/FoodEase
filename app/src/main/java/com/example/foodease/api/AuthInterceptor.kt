package com.example.foodease.api

import android.content.Context
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val context: Context
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {

        val token = TokenManager.getToken(context)

        android.util.Log.d(
            "AUTH",
            "Token exists: ${!token.isNullOrEmpty()}"
        )

        val request = chain.request()
            .newBuilder()
            .apply {
                if (!token.isNullOrEmpty()) {
                    addHeader(
                        "Authorization",
                        "Bearer $token"
                    )
                }
            }
            .build()

        android.util.Log.d(
            "AUTH",
            "Request: ${request.method} ${request.url}"
        )

        return chain.proceed(request)
    } 
}