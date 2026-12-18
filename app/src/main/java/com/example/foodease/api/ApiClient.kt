package com.example.foodease.api

import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    // Android physical device
//    const val BASE_URL = "http://10.102.206.219:8080/"
//     const val BASE_URL = "http://192.168.0.131:8080/"
    const val BASE_URL = "http://127.0.0.1:8080/"

    // OSRM routing server
    private const val ROUTING_BASE_URL =
        "https://router.project-osrm.org/"

    // =========================================================
    // FOOD EASE API
    // =========================================================

    private fun createApi(context: Context): ApiService {

        val client = OkHttpClient.Builder()

            // Authentication
            .addInterceptor(
                AuthInterceptor(context.applicationContext)
            )

            // Connection timeout
            .connectTimeout(
                30,
                TimeUnit.SECONDS
            )

            // Read timeout
            .readTimeout(
                60,
                TimeUnit.SECONDS
            )

            // Upload timeout
            .writeTimeout(
                60,
                TimeUnit.SECONDS
            )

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
        return createApi(context)
    }


    // =========================================================
    // ROUTING API
    // =========================================================

    private fun createRoutingApi(): RoutingApiService {

        return Retrofit.Builder()
            .baseUrl(ROUTING_BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(RoutingApiService::class.java)
    }

    fun getRoutingApi(): RoutingApiService {
        return createRoutingApi()
    }
}