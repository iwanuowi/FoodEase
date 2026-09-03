package com.example.foodease

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Food

class FoodAdapter(
    private var foods: List<Food>,
    private var restaurantId: Int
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

        Log.d(
            "FoodImage",
            "BINDING FOOD: ${food.name}, image=${food.imageId}"
        )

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

        if (food.imageId != null) {

            val imageId = food.imageId

            val imageUrl =
                "${ApiClient.BASE_URL}images/$imageId/data"
//
//            val imageUrl =
//                "http://127.0.0.1:8080/images/$imageId/data"

            Log.d(
                "FoodImage",
                "Loading image for ${food.name}: $imageUrl"
            )

            holder.ivFoodImage.load(imageUrl) {

                crossfade(true)

                placeholder(
                    R.drawable.ic_launcher_background
                )

                error(
                    R.drawable.ic_launcher_background
                )

                listener(
                    onStart = {
                        Log.d(
                            "FoodImage",
                            "Image loading started: $imageUrl"
                        )
                    },

                    onSuccess = { _, _ ->
                        Log.d(
                            "FoodImage",
                            "Image loaded successfully: $imageUrl"
                        )
                    },

                    onError = { _, result ->
                        Log.e(
                            "FoodImage",
                            "Image failed: $imageUrl",
                            result.throwable
                        )
                    }
                )
            }

        } else {

            Log.d(
                "FoodImage",
                "No image for food: ${food.name}"
            )

            holder.ivFoodImage.setImageResource(
                R.drawable.ic_launcher_background
            )
        }

        // ========================================
        // AVAILABILITY
        // ========================================

        if (food.available) {

            holder.availability.text = "Available"

            holder.btnAddToCart.isEnabled = true

            holder.btnAddToCart.setOnClickListener {

                CartManager.addToCart(
                    food,
                    restaurantId
                )

                Toast.makeText(
                    holder.itemView.context,
                    "${food.name} added to cart",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } else {

            holder.availability.text =
                "Currently unavailable"

            holder.btnAddToCart.isEnabled = false

            holder.btnAddToCart.setOnClickListener(null)
        }
    }

    override fun getItemCount(): Int {
        return foods.size
    }

    fun updateFoods(newFoods: List<Food>) {

        foods = newFoods

        notifyDataSetChanged()
    }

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