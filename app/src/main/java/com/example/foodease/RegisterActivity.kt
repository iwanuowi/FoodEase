package com.example.foodease

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.foodease.api.ApiClient
import com.example.foodease.api.RegisterRequest
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_register)


        val foodFloat =
            AnimationUtils.loadAnimation(this, R.anim.food_float_register)

        findViewById<TextView>(R.id.tvFood1).startAnimation(foodFloat)

        findViewById<TextView>(R.id.tvFood2).startAnimation(foodFloat)

        findViewById<TextView>(R.id.tvFood3).startAnimation(foodFloat)

        findViewById<TextView>(R.id.tvFood4).startAnimation(foodFloat)

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)

        btnRegister.setOnClickListener {
            register()
        }

        tvLogin.setOnClickListener {

            val intent = Intent(
                this,
                LoginActivity::class.java
            )

            startActivity(intent)
            finish()
        }
    }

    private fun register() {

        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()
        println("REGISTER USERNAME = $username")
        println("REGISTER PASSWORD = $password")

        val request = RegisterRequest(
            username = username,
            password = password
        )

        println("REGISTER REQUEST = $request")        // Validate username
        if (username.isEmpty()) {
            etUsername.error = "Enter username"
            etUsername.requestFocus()
            return
        }

        // Validate password
        if (password.isEmpty()) {
            etPassword.error = "Enter password"
            etPassword.requestFocus()
            return
        }

        // Validate confirm password
        if (confirmPassword.isEmpty()) {
            etConfirmPassword.error = "Confirm your password"
            etConfirmPassword.requestFocus()
            return
        }

        // Check passwords match
        if (password != confirmPassword) {
            etConfirmPassword.error = "Passwords do not match"
            etConfirmPassword.requestFocus()
            return
        }

        btnRegister.isEnabled = false

        lifecycleScope.launch {

            try {

                // THIS is the important part
                val request = RegisterRequest(
                    username = username,
                    password = password
                )

                val response = ApiClient
                    .getApi(this@RegisterActivity)
                    .register(request)

                if (response.isSuccessful) {

                    Toast.makeText(
                        this@RegisterActivity,
                        "Account created successfully!",
                        Toast.LENGTH_LONG
                    ).show()

                    // Go back to LoginActivity
                    finish()

                } else {

                    Toast.makeText(
                        this@RegisterActivity,
                        "Registration failed (${response.code()})",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@RegisterActivity,
                    "Connection error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                btnRegister.isEnabled = true
            }
        }
    }
}