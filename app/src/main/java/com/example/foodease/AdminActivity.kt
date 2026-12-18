package com.example.foodease

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.foodease.api.ApiClient
import com.example.foodease.api.TokenManager
import com.example.foodease.api.RestaurantAdminResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminActivity : AppCompatActivity() {

    private lateinit var tvAdminName: TextView
    private lateinit var tvRestaurantName: TextView
    private lateinit var btnManageFood: Button

    private lateinit var btnDineInOrders: Button
    private lateinit var btnTakeAwayOrders: Button
    private lateinit var btnLogout: Button

    private var restaurantId: Int? = null

    private var dineInOrderCount = 0
    private var takeAwayOrderCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_admin)

        tvAdminName = findViewById(R.id.tvAdminName)
        tvRestaurantName = findViewById(R.id.tvRestaurantName)

        btnManageFood = findViewById(R.id.btnManageFood)

        btnDineInOrders = findViewById(R.id.btnDineInOrders)
        btnTakeAwayOrders = findViewById(R.id.btnTakeAwayOrders)

        btnLogout = findViewById(R.id.btnLogout)

        val prefs = getSharedPreferences(
            "FoodEasePrefs",
            MODE_PRIVATE
        )

        val username = prefs.getString(
            "username",
            "Admin"
        )

        val userId = prefs.getInt(
            "user_id",
            -1
        )

        tvAdminName.text = "Welcome, $username"

        if (userId == -1) {

            Toast.makeText(
                this,
                "User information not found",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        loadAssignedRestaurant(userId)

        // ==========================================
        // MANAGE FOOD
        // ==========================================

        btnManageFood.setOnClickListener {

            val id = restaurantId

            if (id == null) {

                Toast.makeText(
                    this,
                    "Restaurant information is not loaded yet",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val intent = Intent(
                this,
                AdminFoodActivity::class.java
            )

            intent.putExtra(
                "restaurant_id",
                id
            )

            startActivity(intent)
        }

        // ==========================================
        // DINE IN ORDERS
        // ==========================================

        btnDineInOrders.setOnClickListener {

            val id = restaurantId

            if (id == null) {

                Toast.makeText(
                    this,
                    "Restaurant information is not loaded yet",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val intent = Intent(
                this,
                AdminOrdersActivity::class.java
            )

            intent.putExtra(
                "restaurant_id",
                id
            )

            intent.putExtra(
                "order_type",
                "DINE_IN"
            )

            startActivity(intent)
        }

        // ==========================================
        // TAKE AWAY ORDERS
        // ==========================================

        btnTakeAwayOrders.setOnClickListener {

            val id = restaurantId

            if (id == null) {

                Toast.makeText(
                    this,
                    "Restaurant information is not loaded yet",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val intent = Intent(
                this,
                AdminOrdersActivity::class.java
            )

            intent.putExtra(
                "restaurant_id",
                id
            )

            intent.putExtra(
                "order_type",
                "TAKE_AWAY"
            )

            startActivity(intent)
        }

        // ==========================================
        // LOGOUT
        // ==========================================

        btnLogout.setOnClickListener {
            logout()
        }
    }

    // ==========================================
    // LOAD ASSIGNED RESTAURANT
    // ==========================================

    private fun loadAssignedRestaurant(userId: Int) {

        ApiClient
            .getApi(this)
            .getRestaurantAdminByAdmin(userId)
            .enqueue(object : Callback<RestaurantAdminResponse> {

                override fun onResponse(
                    call: Call<RestaurantAdminResponse>,
                    response: Response<RestaurantAdminResponse>
                ) {

                    Toast.makeText(
                        this@AdminActivity,
                        "API response: ${response.code()}",
                        Toast.LENGTH_SHORT
                    ).show()

                    if (!response.isSuccessful) {

                        Toast.makeText(
                            this@AdminActivity,
                            "Failed to load restaurant (${response.code()})",
                            Toast.LENGTH_LONG
                        ).show()

                        return
                    }

                    val assignment = response.body()

                    if (assignment == null) {

                        Toast.makeText(
                            this@AdminActivity,
                            "No restaurant assignment found",
                            Toast.LENGTH_LONG
                        ).show()

                        return
                    }

                    // ==========================================
                    // RESTAURANT ID
                    // ==========================================

                    if (assignment.restaurantId == null) {

                        Toast.makeText(
                            this@AdminActivity,
                            "Assignment has no restaurant",
                            Toast.LENGTH_LONG
                        ).show()

                        return
                    }

                    restaurantId = assignment.restaurantId

                    // ==========================================
                    // RESTAURANT NAME
                    // ==========================================

                    val restaurantName =
                        assignment.restaurantName
                            ?: "Unknown Restaurant"

                    tvRestaurantName.text = restaurantName

                    // Dashboard restaurant name
                    findViewById<TextView>(
                        R.id.tvDashboardRestaurantName
                    ).text = restaurantName

                    // Load active order counts
                    loadOrderCounts()

                    Toast.makeText(
                        this@AdminActivity,
                        "Restaurant loaded: $restaurantName (ID ${assignment.restaurantId})",
                        Toast.LENGTH_LONG
                    ).show()
                }

                override fun onFailure(
                    call: Call<RestaurantAdminResponse>,
                    t: Throwable
                ) {

                    Toast.makeText(
                        this@AdminActivity,
                        "Connection error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    // ==========================================
    // LOGOUT
    // ==========================================

    private fun logout() {

        TokenManager.clearToken(this)

        getSharedPreferences(
            "FoodEasePrefs",
            MODE_PRIVATE
        )
            .edit()
            .clear()
            .apply()

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
    }

    // ==========================================
    // LOAD ORDER COUNTS
    // ==========================================

    private fun loadOrderCounts() {

        val id = restaurantId ?: return

        ApiClient
            .getApi(this)
            .getRestaurantOrders(id)
            .enqueue(
                object :
                    Callback<List<com.example.foodease.api.OrderResponse>> {

                    override fun onResponse(
                        call: Call<List<com.example.foodease.api.OrderResponse>>,
                        response: Response<List<com.example.foodease.api.OrderResponse>>
                    ) {

                        if (!response.isSuccessful) {
                            return
                        }

                        val orders =
                            response.body() ?: emptyList()

                        dineInOrderCount =
                            orders.count {
                                it.orderType == "DINE_IN" &&
                                        (
                                                it.status == "PENDING" ||
                                                        it.status == "PREPARING"
                                                )
                            }

                        takeAwayOrderCount =
                            orders.count {
                                it.orderType == "TAKE_AWAY" &&
                                        (
                                                it.status == "PENDING" ||
                                                        it.status == "PREPARING"
                                                )
                            }

                        btnDineInOrders.text =
                            "🍽️  Dine In Orders ($dineInOrderCount)"

                        btnTakeAwayOrders.text =
                            "🥡  Take Away Orders ($takeAwayOrderCount)"
                    }

                    override fun onFailure(
                        call: Call<List<com.example.foodease.api.OrderResponse>>,
                        t: Throwable
                    ) {
                        // Keep dashboard working
                        // even if order count fails
                    }
                }
            )
    }

    // ==========================================
    // REFRESH WHEN RETURNING TO DASHBOARD
    // ==========================================

    override fun onResume() {

        super.onResume()

        if (restaurantId != null) {
            loadOrderCounts()
        }
    }
}