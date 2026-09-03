package com.example.foodease

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.ApiClient
import com.example.foodease.api.OrderItemRequest
import com.example.foodease.api.OrderRequest
import com.example.foodease.api.OrderResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CartActivity : AppCompatActivity() {

    private lateinit var recyclerCart: RecyclerView
    private lateinit var tvCartTotal: TextView
    private lateinit var btnPlaceOrder: Button
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_cart)

        recyclerCart = findViewById(R.id.recyclerCart)
        tvCartTotal = findViewById(R.id.tvCartTotal)
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder)

        cartAdapter = CartAdapter(
            CartManager.getItems()
        ) {
            updateCart()
        }

        recyclerCart.layoutManager =
            LinearLayoutManager(this)

        recyclerCart.adapter =
            cartAdapter

        updateCart()

        btnPlaceOrder.setOnClickListener {

            placeOrder()
        }
    }

    private fun updateCart() {

        cartAdapter.updateItems(
            CartManager.getItems()
        )

        tvCartTotal.text =
            "Total: RM %.2f".format(
                CartManager.getTotal()
            )

        btnPlaceOrder.isEnabled =
            CartManager.getItems().isNotEmpty()
    }

    private fun placeOrder() {

        // --------------------------------
        // Check cart
        // --------------------------------

        if (CartManager.getItems().isEmpty()) {

            Toast.makeText(
                this,
                "Your cart is empty",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Get restaurant ID
        // --------------------------------

        val restaurantId =
            CartManager.getRestaurantId()

        if (restaurantId == null) {

            Toast.makeText(
                this,
                "Restaurant information is missing",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Get table number
        // --------------------------------

        val tableNumberString =
            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )
                .getString(
                    "table_number",
                    null
                )

        if (tableNumberString == null) {

            Toast.makeText(
                this,
                "Table number is missing",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val tableNumber =
            tableNumberString.toIntOrNull()

        if (tableNumber == null) {

            Toast.makeText(
                this,
                "Invalid table number",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Create order items
        // --------------------------------

        val orderItems =
            CartManager.getItems().map {

                OrderItemRequest(
                    foodId = it.food.id,
                    quantity = it.quantity
                )
            }

        // --------------------------------
        // Create request
        // --------------------------------

        val request =
            OrderRequest(
                restaurantId = restaurantId,
                tableNumber = tableNumber,
                paymentMethod = "CASH",
                items = orderItems
            )

        // --------------------------------
        // Disable button
        // --------------------------------

        btnPlaceOrder.isEnabled = false

        // --------------------------------
        // Send to backend
        // --------------------------------

        ApiClient.getApi(this)
            .createOrder(request)
            .enqueue(
                object : Callback<OrderResponse> {

                    override fun onResponse(
                        call: Call<OrderResponse>,
                        response: Response<OrderResponse>
                    ) {

                        if (response.isSuccessful) {

                            val order =
                                response.body()

                            Toast.makeText(
                                this@CartActivity,
                                "Order placed successfully!",
                                Toast.LENGTH_LONG
                            ).show()

                            // Clear cart
                            CartManager.clearCart()

                            // Return from cart
                            finish()

                        } else {

                            Toast.makeText(
                                this@CartActivity,
                                "Failed to place order: ${response.code()}",
                                Toast.LENGTH_LONG
                            ).show()

                            btnPlaceOrder.isEnabled = true
                        }
                    }

                    override fun onFailure(
                        call: Call<OrderResponse>,
                        t: Throwable
                    ) {

                        Toast.makeText(
                            this@CartActivity,
                            "Network error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()

                        btnPlaceOrder.isEnabled = true
                    }
                }
            )
    }
}