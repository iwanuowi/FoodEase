package com.example.foodease.api

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface RoutingApiService {

    @GET("route/v1/foot/{coordinates}?overview=full&geometries=geojson")
    fun getWalkingRoute(
        @Path("coordinates", encoded = true) coordinates: String
    ): Call<OsrmRouteResponse>
}