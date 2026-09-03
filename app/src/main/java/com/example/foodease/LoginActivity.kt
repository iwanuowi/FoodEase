package com.example.foodease

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.foodease.api.ApiClient
import com.example.foodease.api.LoginRequest
import com.example.foodease.api.TokenManager
import kotlinx.coroutines.launch
import android.view.animation.AnimationUtils

class LoginActivity : AppCompatActivity() {

    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegister: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_login)

        // ================================
// FoodEase Map Animations
// ================================

        val locationCircle = findViewById<View>(R.id.locationCircle)

        val foodMarker1 = findViewById<TextView>(R.id.tvFoodMarker1)
        val foodMarker2 = findViewById<TextView>(R.id.tvFoodMarker2)
        val foodMarker3 = findViewById<TextView>(R.id.tvFoodMarker3)

        val mapRoad1 = findViewById<View>(R.id.mapRoad1)
        val mapRoad2 = findViewById<View>(R.id.mapRoad2)

// Location pulse
        val pulseAnimation =
            AnimationUtils.loadAnimation(this, R.anim.location_pulse)

        locationCircle.startAnimation(pulseAnimation)

// Food marker animations
        val floatAnimation =
            AnimationUtils.loadAnimation(this, R.anim.food_float)

        val slowFloatAnimation =
            AnimationUtils.loadAnimation(this, R.anim.food_float_slow)

        foodMarker1.startAnimation(floatAnimation)
        foodMarker2.startAnimation(slowFloatAnimation)
        foodMarker3.startAnimation(floatAnimation)

// Slight map movement
        val mapAnimation =
            AnimationUtils.loadAnimation(this, R.anim.map_move)

        mapRoad1.startAnimation(mapAnimation)
        mapRoad2.startAnimation(mapAnimation)

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)

        btnLogin.setOnClickListener {
            login()
        }

        tvRegister.setOnClickListener {

            val intent = Intent(
                this,
                RegisterActivity::class.java
            )

            startActivity(intent)
        }
    }

    private fun login() {

        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString()

        if (username.isEmpty()) {
            etUsername.error = "Enter username"
            etUsername.requestFocus()
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Enter password"
            etPassword.requestFocus()
            return
        }

        btnLogin.isEnabled = false

        lifecycleScope.launch {

            try {

                val request = LoginRequest(
                    username = username,
                    password = password
                )

                val response = ApiClient
                    .getApi(this@LoginActivity)
                    .login(request)

                if (response.isSuccessful) {

                    val data = response.body()

                    if (data != null) {

                        // =========================
                        // SAVE JWT
                        // =========================

                        TokenManager.saveToken(
                            this@LoginActivity,
                            data.token
                        )

                        // =========================
                        // SAVE USER INFORMATION
                        // =========================

                        getSharedPreferences(
                            "FoodEasePrefs",
                            MODE_PRIVATE
                        )
                            .edit()
                            .putInt(
                                "user_id",
                                data.id
                            )
                            .putString(
                                "username",
                                data.username
                            )
                            .putString(
                                "role",
                                data.role
                            )
                            .apply()

                        Toast.makeText(
                            this@LoginActivity,
                            "Welcome ${data.username}!",
                            Toast.LENGTH_SHORT
                        ).show()

                        // =========================
                        // ROLE-BASED NAVIGATION
                        // =========================

                        when (data.role.uppercase()) {

                            "ADMIN" -> {

                                val intent = Intent(
                                    this@LoginActivity,
                                    AdminActivity::class.java
                                )

                                startActivity(intent)
                                finish()
                            }

                            "CUSTOMER" -> {

                                val intent = Intent(
                                    this@LoginActivity,
                                    MainActivity::class.java
                                )

                                startActivity(intent)
                                finish()
                            }

                            "SUPERADMIN" -> {

                                val intent = Intent(
                                    this@LoginActivity,
                                    SuperAdminActivity::class.java
                                )

                                startActivity(intent)
                                finish()
                            }
                            else -> {

                                Toast.makeText(
                                    this@LoginActivity,
                                    "Unknown user role: ${data.role}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }

                    } else {

                        Toast.makeText(
                            this@LoginActivity,
                            "Server returned an empty response",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                } else {

                    Toast.makeText(
                        this@LoginActivity,
                        "Login failed (${response.code()})",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@LoginActivity,
                    "Connection error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                btnLogin.isEnabled = true
            }
        }
    }
}