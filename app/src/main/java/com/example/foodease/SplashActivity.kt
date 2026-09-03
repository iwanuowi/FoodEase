package com.example.foodease

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen()

        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(
            "FoodEasePrefs",
            MODE_PRIVATE
        )

        val token = prefs.getString(
            "jwt_token",
            null
        )

        val nextActivity =
            if (!token.isNullOrEmpty()) {
                MainActivity::class.java
            } else {
                LoginActivity::class.java
            }

        startActivity(
            Intent(this, nextActivity)
        )

        finish()
    }
}