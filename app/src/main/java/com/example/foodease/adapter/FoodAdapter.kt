package com.example.foodease

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Food

class FoodAdapter(
    private var foods: List<Food>,
    private val restaurantId: Int,
    private var orderingEnabled: Boolean = false,
    private val onCartChanged: () -> Unit
) : RecyclerView.Adapter<FoodAdapter.FoodViewHolder>() {

    class FoodViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val ivFoodImage: ImageView =
            itemView.findViewById(R.id.ivFoodImage)

        val name: TextView =
            itemView.findViewById(R.id.tvFoodName)

        val description: TextView =
            itemView.findViewById(R.id.tvFoodDescription)

        val price: TextView =
            itemView.findViewById(R.id.tvFoodPrice)

        val category: TextView =
            itemView.findViewById(R.id.tvFoodCategory)

        val availability: TextView =
            itemView.findViewById(R.id.tvFoodAvailability)

        val btnAddToCart: Button =
            itemView.findViewById(R.id.btnAddToCart)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): FoodViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_food,
                parent,
                false
            )

        return FoodViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: FoodViewHolder,
        position: Int
    ) {

        val food = foods[position]

        holder.name.text = food.name

        holder.description.text =
            food.description ?: "No description"

        holder.price.text =
            "RM %.2f".format(food.price)

        holder.category.text =
            "Category: ${formatCategory(food.category)}"

        // ========================================
        // FOOD IMAGE
        // ========================================

        val imageId = food.imageId

        if (imageId != null) {

            val imageUrl =
                "${ApiClient.BASE_URL}images/$imageId/data"

            Log.d(
                "FoodImage",
                "Loading: ${food.name} -> $imageId"
            )

            holder.ivFoodImage.load(imageUrl) {

                // Coil caching
                memoryCacheKey("food_image_$imageId")
                diskCacheKey("food_image_$imageId")

                crossfade(200)

                placeholder(
                    R.drawable.ic_launcher_background
                )

                error(
                    R.drawable.ic_launcher_background
                )
            }

        } else {

            holder.ivFoodImage.setImageResource(
                R.drawable.ic_launcher_background
            )
        }

        // ========================================
        // ORDERING MODE
        // ========================================

        if (orderingEnabled) {

            holder.btnAddToCart.visibility =
                View.VISIBLE

        } else {

            holder.btnAddToCart.visibility =
                View.GONE

            holder.btnAddToCart.setOnClickListener(null)

            return
        }

        // ========================================
        // AVAILABILITY
        // ========================================

        if (food.available) {

            holder.availability.text =
                "Available"

            holder.btnAddToCart.isEnabled =
                true

            holder.btnAddToCart.setOnClickListener {

                val context = holder.itemView.context

                val result = CartManager.addToCart(
                    food,
                    restaurantId
                )

                when (result) {

                    AddToCartResult.ADDED -> {
                        onCartChanged()
                        showAddedToast(context, food)
                    }

                    // Cart belongs to another restaurant: ask first
                    // instead of silently mixing orders.
                    AddToCartResult.DIFFERENT_RESTAURANT -> {
                        AlertDialog.Builder(context)
                            .setTitle("Start a new cart?")
                            .setMessage(
                                "Your cart has items from another restaurant. " +
                                        "Clear it and add ${food.name} instead?"
                            )
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Start new cart") { _, _ ->
                                CartManager.startNewCartWith(food, restaurantId)
                                onCartChanged()
                                showAddedToast(context, food)
                            }
                            .show()
                    }
                }
            }

        } else {

            holder.availability.text =
                "Currently unavailable"

            holder.btnAddToCart.isEnabled =
                false

            holder.btnAddToCart.setOnClickListener(null)
        }
    }

    // ========================================
    // CHANGE ORDERING MODE
    // ========================================

    fun setOrderingEnabled(
        enabled: Boolean
    ) {

        if (orderingEnabled == enabled) {
            return
        }

        orderingEnabled = enabled

        notifyItemRangeChanged(
            0,
            foods.size
        )
    }

    // ========================================
    // UPDATE FOOD LIST
    // ========================================

    fun updateFoods(
        newFoods: List<Food>
    ) {

        if (foods == newFoods) {
            return
        }

        foods = newFoods

        notifyDataSetChanged()
    }

    override fun getItemCount(): Int =
        foods.size

    private fun showAddedToast(context: Context, food: Food) {
        Toast.makeText(
            context,
            "${food.name} added to cart",
            Toast.LENGTH_SHORT
        ).show()
    }

    // ========================================
    // CATEGORY FORMATTER
    // ========================================

    private fun formatCategory(
        category: String?
    ): String {

        return category
            ?.lowercase()
            ?.split("_")
            ?.joinToString(" ") { word ->
                word.replaceFirstChar {
                    it.uppercase()
                }
            }
            ?: "Not specified"
    }
}