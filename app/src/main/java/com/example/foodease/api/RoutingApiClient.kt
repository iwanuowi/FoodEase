package com.example.foodease.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RoutingApiClient {

    private const val BASE_URL =
        "https://router.project-osrm.org/"

    val api: RoutingApiService by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(RoutingApiService::class.java)
    }
}