package com.example.foodease

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.ApiClient
import com.example.foodease.api.OrderResponse
import com.example.foodease.api.UpdateOrderStatusRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminOrdersActivity : AppCompatActivity() {

    private lateinit var recyclerOrders: RecyclerView

    private var restaurantId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_admin_orders)

        recyclerOrders = findViewById(R.id.recyclerOrders)

        recyclerOrders.layoutManager =
            LinearLayoutManager(this)

        restaurantId = intent.getIntExtra(
            "restaurant_id",
            -1
        )

        if (restaurantId == -1) {
            Toast.makeText(
                this,
                "Restaurant not found",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        loadOrders()
    }

    private fun loadOrders() {

        ApiClient
            .getApi(this)
            .getRestaurantOrders(restaurantId)
            .enqueue(object : Callback<List<OrderResponse>> {

                override fun onResponse(
                    call: Call<List<OrderResponse>>,
                    response: Response<List<OrderResponse>>
                ) {

                    if (!response.isSuccessful) {

                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "Failed to load orders (${response.code()})",
                            Toast.LENGTH_LONG
                        ).show()

                        return
                    }

                    val orders = response.body()

                    if (orders == null) {
                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "No orders found",
                            Toast.LENGTH_SHORT
                        ).show()

                        return
                    }

                    recyclerOrders.adapter =
                        AdminOrderAdapter(
                            orders,
                            object : AdminOrderAdapter.OnStatusChangeListener {

                                override fun onStatusChange(
                                    orderId: Int,
                                    status: String
                                ) {
                                    updateOrderStatus(
                                        orderId,
                                        status
                                    )
                                }
                            }
                        )
                }

                override fun onFailure(
                    call: Call<List<OrderResponse>>,
                    t: Throwable
                ) {

                    Toast.makeText(
                        this@AdminOrdersActivity,
                        "Connection error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun updateOrderStatus(
        orderId: Int,
        status: String
    ) {

        val request =
            UpdateOrderStatusRequest(status)

        ApiClient
            .getApi(this)
            .updateOrderStatus(
                orderId,
                request
            )
            .enqueue(object : Callback<OrderResponse> {

                override fun onResponse(
                    call: Call<OrderResponse>,
                    response: Response<OrderResponse>
                ) {

                    if (response.isSuccessful) {

                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "Order status updated",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadOrders()

                    } else {

                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "Failed to update status (${response.code()})",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(
                    call: Call<OrderResponse>,
                    t: Throwable
                ) {

                    Toast.makeText(
                        this@AdminOrdersActivity,
                        "Connection error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }
}