package com.example.foodease

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.ApiClient
import com.example.foodease.api.OrderResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MyOrdersActivity : AppCompatActivity() {

    private lateinit var recyclerOrders: RecyclerView
    private lateinit var orderAdapter: OrderAdapter
    private lateinit var listState: ListStateView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // IMPORTANT:
        // Do NOT draw the activity underneath the
        // camera / notification / battery status bar.
        WindowCompat.setDecorFitsSystemWindows(
            window,
            true
        )

        setContentView(R.layout.activity_my_orders)

        val content =
            findViewById<View>(R.id.myOrdersContent)

        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->

            val systemBars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            view.setPadding(
                0,
                systemBars.top,
                0,
                systemBars.bottom
            )

            insets
        }

        // =====================================================
        // BACK BUTTON
        // =====================================================

        val btnBack =
            findViewById<View>(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        // =====================================================
        // RECYCLER VIEW
        // =====================================================

        recyclerOrders =
            findViewById(R.id.recyclerOrders)

        orderAdapter =
            OrderAdapter(emptyList())

        recyclerOrders.layoutManager =
            LinearLayoutManager(this)

        recyclerOrders.adapter =
            orderAdapter

        listState = ListStateView(
            activity = this,
            list = recyclerOrders,
            swipeRefresh = findViewById(R.id.swipeRefreshOrders),
            emptyIcon = "🧾",
            emptyTitle = "No orders yet",
            emptyMessage = "Orders you place will show up here.",
            onRetry = { getMyOrders() }
        )

        // =====================================================
        // LOAD ORDERS
        // =====================================================

        getMyOrders()
    }

    // =========================================================
    // GET MY ORDERS
    // =========================================================

    private fun getMyOrders() {

        listState.showLoading()

        ApiClient.getApi(this)
            .getMyOrders()
            .enqueue(
                object : Callback<List<OrderResponse>> {

                    override fun onResponse(
                        call: Call<List<OrderResponse>>,
                        response: Response<List<OrderResponse>>
                    ) {

                        if (response.isSuccessful) {

                            android.util.Log.d(
                                "FoodEase",
                                "My Orders response: ${response.body()}"
                            )

                            val orders =
                                response.body()
                                    ?: emptyList()

                            orderAdapter.updateOrders(
                                orders
                            )

                            listState.showContent(
                                isEmpty = orders.isEmpty()
                            )

                        } else {

                            listState.showError(
                                ListStateView.httpErrorMessage(response.code())
                            )
                        }
                    }

                    override fun onFailure(
                        call: Call<List<OrderResponse>>,
                        t: Throwable
                    ) {

                        listState.showError(
                            ListStateView.connectionErrorMessage(t)
                        )
                    }
                }
            )
    }
}