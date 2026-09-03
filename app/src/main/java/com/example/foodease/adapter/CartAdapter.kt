package com.example.foodease

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CartAdapter(
    private var items: List<CartItem>,
    private val onCartChanged: () -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val name: TextView =
            itemView.findViewById(R.id.tvCartFoodName)

        val price: TextView =
            itemView.findViewById(R.id.tvCartFoodPrice)

        val quantity: TextView =
            itemView.findViewById(R.id.tvCartQuantity)

        val btnMinus: Button =
            itemView.findViewById(R.id.btnMinus)

        val btnPlus: Button =
            itemView.findViewById(R.id.btnPlus)

        val btnRemove: Button =
            itemView.findViewById(R.id.btnRemove)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CartViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_cart,
                parent,
                false
            )

        return CartViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: CartViewHolder,
        position: Int
    ) {

        val item = items[position]
        val food = item.food

        holder.name.text = food.name

        holder.price.text =
            "RM %.2f".format(
                food.price * item.quantity
            )

        holder.quantity.text =
            item.quantity.toString()

        // Increase quantity

        holder.btnPlus.setOnClickListener {

            CartManager.increaseQuantity(food.id)

            onCartChanged()
        }

        // Decrease quantity

        holder.btnMinus.setOnClickListener {

            CartManager.decreaseQuantity(food.id)

            onCartChanged()
        }

        // Remove item

        holder.btnRemove.setOnClickListener {

            CartManager.removeItem(food.id)

            onCartChanged()
        }
    }

    override fun getItemCount(): Int {
        return items.size
    }

    fun updateItems(
        newItems: List<CartItem>
    ) {

        items = newItems

        notifyDataSetChanged()
    }
}