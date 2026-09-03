package com.example.foodease

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.OrderResponse

class AdminOrderAdapter(
    private val orders: List<OrderResponse>,
    private val listener: OnStatusChangeListener
) : RecyclerView.Adapter<AdminOrderAdapter.OrderViewHolder>() {

    interface OnStatusChangeListener {
        fun onStatusChange(
            orderId: Int,
            status: String
        )
    }

    class OrderViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        val tvOrderId: TextView =
            itemView.findViewById(R.id.tvOrderId)

        val tvTable: TextView =
            itemView.findViewById(R.id.tvTable)

        val tvPayment: TextView =
            itemView.findViewById(R.id.tvPayment)

        val tvItems: TextView =
            itemView.findViewById(R.id.tvItems)

        val tvTotal: TextView =
            itemView.findViewById(R.id.tvTotal)

        val tvStatus: TextView =
            itemView.findViewById(R.id.tvStatus)

        val btnPreparing: Button =
            itemView.findViewById(R.id.btnPreparing)

        val btnDone: Button =
            itemView.findViewById(R.id.btnDone)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): OrderViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_admin_order,
                parent,
                false
            )

        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: OrderViewHolder,
        position: Int
    ) {

        val order = orders[position]

        holder.tvOrderId.text =
            "Order #${order.id}"

        holder.tvTable.text =
            "Table: ${order.tableNumber}"

        holder.tvPayment.text =
            "Payment: ${order.paymentMethod ?: "Not specified"}"

        holder.tvTotal.text =
            "Total: RM %.2f".format(order.totalPrice)

        holder.tvStatus.text =
            order.status

        val itemsText = order.orderItems
            ?.joinToString("\n") { item ->

                val foodName =
                    item.food?.name ?: "Unknown food"

                "$foodName x${item.quantity}"
            }
            ?: "No items"

        holder.tvItems.text = itemsText

        // PENDING
        // Can move to PREPARING
        holder.btnPreparing.isEnabled =
            order.status == "PENDING"

        // PREPARING
        // Can move to DONE
        holder.btnDone.isEnabled =
            order.status == "PREPARING"

        holder.btnPreparing.setOnClickListener {

            if (order.status == "PENDING") {

                listener.onStatusChange(
                    order.id,
                    "PREPARING"
                )
            }
        }

        holder.btnDone.setOnClickListener {

            if (order.status == "PREPARING") {

                listener.onStatusChange(
                    order.id,
                    "DONE"
                )
            }
        }
    }

    override fun getItemCount(): Int =
        orders.size
}