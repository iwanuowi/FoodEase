package com.example.foodease.api

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.foodease.LoginActivity
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val context: Context
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {

        val token = TokenManager.getToken(context)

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

        val response = chain.proceed(request)

        // Token was sent but the server rejected it: the session
        // has expired (or the token is invalid). Log the user out
        // and send them to the login screen.
        if (
            response.code == 401 &&
            !token.isNullOrEmpty() &&
            !request.url.encodedPath.endsWith("auth/login")
        ) {
            handleSessionExpired(token)
        }

        return response
    }

    private fun handleSessionExpired(rejectedToken: String) {

        // Several requests can fail at once; only react once.
        // After the first one clears the token, the rest see a mismatch.
        synchronized(AuthInterceptor::class.java) {
            if (TokenManager.getToken(context) != rejectedToken) return
            TokenManager.clearSession(context)
        }

        Handler(Looper.getMainLooper()).post {

            Toast.makeText(
                context,
                "Your session has expired. Please log in again.",
                Toast.LENGTH_LONG
            ).show()

            val intent = Intent(context, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            context.startActivity(intent)
        }
    }
}
