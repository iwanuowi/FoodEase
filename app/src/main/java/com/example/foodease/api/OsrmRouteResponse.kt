package com.example.foodease.api

data class OsrmRouteResponse(
    val code: String,
    val routes: List<OsrmRoute>
)

data class OsrmRoute(
    val geometry: OsrmGeometry
)

data class OsrmGeometry(
    val coordinates: List<List<Double>>
)