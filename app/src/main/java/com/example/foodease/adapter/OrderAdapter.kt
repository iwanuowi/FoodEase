package com.example.foodease

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.OrderResponse

class OrderAdapter(
    private var orders: List<OrderResponse>
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val orderId: TextView =
            itemView.findViewById(R.id.tvOrderId)

        val orderItems: TextView =
            itemView.findViewById(R.id.tvOrderItems)

        val restaurant: TextView =
            itemView.findViewById(R.id.tvRestaurant)

        val table: TextView =
            itemView.findViewById(R.id.tvTable)

        val total: TextView =
            itemView.findViewById(R.id.tvTotal)

        val status: TextView =
            itemView.findViewById(R.id.tvStatus)

        val btnReport: Button =
            itemView.findViewById(R.id.btnReport)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OrderViewHolder {

        val view =
            LayoutInflater.from(parent.context)
                .inflate(
                    R.layout.item_order,
                    parent,
                    false
                )

        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OrderViewHolder,
        position: Int
    ) {

        val order =
            orders[position]


        // =====================================================
        // ORDER ID
        // =====================================================

        holder.orderId.text =
            "Order #${order.id}"


        // =====================================================
        // RESTAURANT
        // =====================================================

        holder.restaurant.text =
            order.restaurant?.name
                ?: "Unknown Restaurant"


        // =====================================================
        // TABLE
        // =====================================================

        if (order.orderType == "TAKE_AWAY") {
            holder.table.text = "Take Away"
        } else {
            holder.table.text = "Dine In • Table ${order.tableNumber}"
        }


        // =====================================================
        // FOOD ITEMS
        // =====================================================

        val itemsText =
            order.orderItems?.joinToString("\n") { item ->

                val foodName =
                    item.food?.name
                        ?: "Unknown Food"

                "$foodName  ×  ${item.quantity}"

            } ?: "No items"

        holder.orderItems.text =
            itemsText


        // =====================================================
        // TOTAL
        // =====================================================

        holder.total.text =
            "RM %.2f".format(
                order.totalPrice
            )


        // =====================================================
        // STATUS
        // =====================================================

        val status =
            order.status
                ?.toString()
                ?.uppercase()
                ?: "PENDING"

        holder.status.text =
            status


        // =====================================================
        // STATUS COLOR
        // =====================================================

        when (status) {

            "PENDING" -> {

                holder.status.setTextColor(
                    android.graphics.Color.rgb(
                        217,
                        74,
                        50
                    )
                )
            }

            "PREPARING" -> {

                holder.status.setTextColor(
                    android.graphics.Color.rgb(
                        230,
                        150,
                        30
                    )
                )
            }

            "DONE",
            "COMPLETED" -> {

                holder.status.setTextColor(
                    android.graphics.Color.rgb(
                        40,
                        150,
                        90
                    )
                )
            }

            "CANCELLED" -> {

                holder.status.setTextColor(
                    android.graphics.Color.rgb(
                        120,
                        120,
                        120
                    )
                )
            }

            else -> {

                holder.status.setTextColor(
                    android.graphics.Color.rgb(
                        217,
                        74,
                        50
                    )
                )
            }
        }


        // =====================================================
        // REPORT / CONTACT
        // =====================================================

        holder.btnReport.setOnClickListener {

            val restaurantName =
                order.restaurant?.name
                    ?: "the restaurant"


            AlertDialog.Builder(
                holder.itemView.context
            )
                .setTitle("Need Help?")
                .setMessage(
                    "Is there a problem with your order from $restaurantName?"
                )
                .setNegativeButton(
                    "Cancel",
                    null
                )
                .setPositiveButton(
                    "Report Issue"
                ) { _, _ ->

                    AlertDialog.Builder(
                        holder.itemView.context
                    )
                        .setTitle("Report Submitted")
                        .setMessage(
                            "Your issue has been recorded. FoodEase will review your order."
                        )
                        .setPositiveButton(
                            "OK",
                            null
                        )
                        .show()
                }
                .show()
        }
    }


    // =========================================================
    // ITEM COUNT
    // =========================================================

    override fun getItemCount(): Int {
        return orders.size
    }


    // =========================================================
    // UPDATE ORDERS
    // =========================================================

    fun updateOrders(
        newOrders: List<OrderResponse>
    ) {

        orders =
            newOrders

        notifyDataSetChanged()
    }
}