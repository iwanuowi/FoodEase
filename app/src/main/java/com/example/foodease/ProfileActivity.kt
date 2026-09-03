package com.example.foodease

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.foodease.api.TokenManager
import com.google.android.material.button.MaterialButton

class ProfileActivity : AppCompatActivity() {

    private lateinit var etProximityRadius: EditText
    private lateinit var btnApplyProximity: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_profile)

        val btnBack =
            findViewById<ImageButton>(R.id.btnBack)

        val btnLogout =
            findViewById<MaterialButton>(R.id.btnLogout)

        val tvProfileUsername =
            findViewById<TextView>(R.id.tvProfileUsername)



        etProximityRadius =
            findViewById(R.id.etProximityRadius)

        btnApplyProximity =
            findViewById(R.id.btnApplyProximity)


        // --------------------------------
        // SharedPreferences
        // --------------------------------

        val sharedPreferences =
            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )


        // --------------------------------
        // Username
        // --------------------------------

        val username =
            sharedPreferences.getString(
                "username",
                "User"
            )

        tvProfileUsername.text =
            username


        // --------------------------------
        // Load saved proximity radius
        // --------------------------------

        val savedRadius =
            sharedPreferences.getFloat(
                "proximity_radius_km",
                10f
            )

        etProximityRadius.setText(
            savedRadius.toString()
        )


        // --------------------------------
        // Apply proximity radius
        // --------------------------------

        btnApplyProximity.setOnClickListener {

            val input =
                etProximityRadius.text
                    .toString()
                    .trim()

            if (input.isEmpty()) {

                etProximityRadius.error =
                    "Enter a distance"

                return@setOnClickListener
            }


            val radiusKm =
                input.toFloatOrNull()

            if (
                radiusKm == null ||
                radiusKm <= 0
            ) {

                etProximityRadius.error =
                    "Enter a valid distance"

                return@setOnClickListener
            }


            // Save distance

            sharedPreferences
                .edit()
                .putFloat(
                    "proximity_radius_km",
                    radiusKm
                )
                .apply()


            Toast.makeText(
                this,
                "Nearby radius set to ${radiusKm} km",
                Toast.LENGTH_SHORT
            ).show()
        }


        // --------------------------------
        // Back
        // --------------------------------

        btnBack.setOnClickListener {

            finish()
        }


        // --------------------------------
        // Logout
        // --------------------------------

        btnLogout.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage(
                    "Are you sure you want to log out?"
                )
                .setNegativeButton(
                    "Cancel",
                    null
                )
                .setPositiveButton(
                    "Log Out"
                ) { _, _ ->

                    // Clear JWT token

                    TokenManager.clearToken(
                        this
                    )


                    // Clear saved user information

                    sharedPreferences
                        .edit()
                        .remove("user_id")
                        .remove("username")
                        .remove("role")
                        .apply()


                    // Return to MainActivity

                    val intent =
                        Intent(
                            this,
                            MainActivity::class.java
                        )

                    intent.flags =
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK

                    startActivity(intent)

                    finish()
                }
                .show()
        }
    }
}