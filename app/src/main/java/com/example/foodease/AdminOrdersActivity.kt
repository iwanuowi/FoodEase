package com.example.foodease

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.foodease.api.ApiClient
import com.example.foodease.api.OrderResponse
import com.example.foodease.api.UpdateOrderStatusRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminOrdersActivity : AppCompatActivity() {

    private lateinit var recyclerOrders: RecyclerView
    private lateinit var tvOrderTitle: TextView
    private var restaurantId: Int = -1
    private var orderType: String = "DINE_IN"
    private lateinit var swipeRefreshOrders: SwipeRefreshLayout
    private lateinit var listState: ListStateView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_admin_orders)
        tvOrderTitle = findViewById(R.id.tvOrderTitle)

        recyclerOrders = findViewById(R.id.recyclerOrders)

        swipeRefreshOrders =
            findViewById(R.id.swipeRefreshOrders)

        recyclerOrders.layoutManager =
            LinearLayoutManager(this)

        orderType = intent.getStringExtra(
            "order_type"
        ) ?: "DINE_IN"

        restaurantId = intent.getIntExtra(
            "restaurant_id",
            -1
        )

        tvOrderTitle.text =
            if (orderType == "DINE_IN") {
                "🍽️ Dine In Orders"
            } else {
                "🥡 Take Away Orders"
            }

        if (restaurantId == -1) {
            Toast.makeText(
                this,
                "Restaurant not found",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        listState = ListStateView(
            activity = this,
            list = recyclerOrders,
            swipeRefresh = swipeRefreshOrders,
            emptyIcon = if (orderType == "DINE_IN") "🍽️" else "🥡",
            emptyTitle = "No orders right now",
            emptyMessage = "New orders will appear here. Pull down to refresh.",
            onRetry = { loadOrders() }
        )

        // Orders are loaded in onResume (runs right after onCreate),
        // so they also refresh when returning to this screen.
    }

    override fun onResume() {
        super.onResume()

        if (restaurantId != -1) {
            loadOrders()
        }
    }

    private fun loadOrders() {

        listState.showLoading()

        ApiClient
            .getApi(this)
            .getRestaurantOrders(restaurantId)
            .enqueue(object : Callback<List<OrderResponse>> {

                override fun onResponse(
                    call: Call<List<OrderResponse>>,
                    response: Response<List<OrderResponse>>
                ) {
                    if (!response.isSuccessful) {

                        listState.showError(
                            ListStateView.httpErrorMessage(response.code())
                        )

                        return
                    }

                    val allOrders = response.body() ?: emptyList()

                    // Show only the selected order type
                    val filteredOrders =
                        allOrders
                            .filter {
                                it.orderType == orderType
                            }
                            .sortedWith(
                                compareByDescending<OrderResponse> {
                                    it.paymentStatus == "UNPAID"
                                }.thenBy {
                                    it.id
                                }
                            )

                    recyclerOrders.adapter =
                        AdminOrderAdapter(
                            filteredOrders,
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

                                override fun onPaymentChange(
                                    orderId: Int
                                ) {

                                    androidx.appcompat.app.AlertDialog.Builder(
                                        this@AdminOrdersActivity
                                    )
                                        .setTitle("Confirm Payment")
                                        .setMessage(
                                            "Are you sure Order #$orderId has been paid?"
                                        )
                                        .setNegativeButton(
                                            "Cancel",
                                            null
                                        )
                                        .setPositiveButton(
                                            "Confirm Payment"
                                        ) { _, _ ->

                                            markOrderAsPaid(orderId)
                                        }
                                        .show()
                                }
                            }
                        )

                    listState.showContent(
                        isEmpty = filteredOrders.isEmpty()
                    )
                }

                override fun onFailure(
                    call: Call<List<OrderResponse>>,
                    t: Throwable
                ) {

                    listState.showError(
                        ListStateView.connectionErrorMessage(t)
                    )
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
                    swipeRefreshOrders.isRefreshing = false
                    Toast.makeText(
                        this@AdminOrdersActivity,
                        "Connection error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun markOrderAsPaid(orderId: Int) {

        ApiClient
            .getApi(this)
            .markOrderAsPaid(orderId)
            .enqueue(object : Callback<OrderResponse> {

                override fun onResponse(
                    call: Call<OrderResponse>,
                    response: Response<OrderResponse>
                ) {

                    if (response.isSuccessful) {

                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "Payment confirmed",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadOrders()

                    } else {

                        Toast.makeText(
                            this@AdminOrdersActivity,
                            "Failed to mark as paid (${response.code()})",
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