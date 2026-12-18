package com.example.foodease

import android.app.Application
import com.example.foodease.api.TokenManager
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer

class FoodEaseApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Existing token setup
        TokenManager.getToken(this)

        // Restore the saved cart
        CartManager.init(this)

        // Initialize MapLibre before MapView is created
        MapLibre.getInstance(
            this,
            "",
            WellKnownTileServer.MapLibre
        )
    }
}