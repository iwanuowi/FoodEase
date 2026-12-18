package com.example.foodease.api

import android.content.Context
import com.example.foodease.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    // Backend address comes from API_BASE_URL in local.properties
    // (default in local.defaults.properties). No code change needed
    // to switch between emulator, phone and server.
    val BASE_URL: String = BuildConfig.API_BASE_URL




    // Built once and reused: creating OkHttp/Retrofit per request
    // wastes memory and throws away the connection pool.
    @Volatile
    private var api: ApiService? = null

    private fun createApi(context: Context): ApiService {

        val client = OkHttpClient.Builder()

            // Authentication + session-expiry handling
            .addInterceptor(
                AuthInterceptor(context.applicationContext)
            )

            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)

            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(ApiService::class.java)
    }

    fun getApi(context: Context): ApiService {
        return api ?: synchronized(this) {
            api ?: createApi(context).also { api = it }
        }
    }

    // Routing (OSRM) lives in RoutingApiClient.
}
