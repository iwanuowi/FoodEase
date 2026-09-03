package com.example.foodease

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Food
import com.google.android.material.button.MaterialButton

class AdminFoodAdapter(
    private val foods: List<Food>,
    private val listener: OnFoodActionListener
) : RecyclerView.Adapter<AdminFoodAdapter.FoodViewHolder>() {



    interface OnFoodActionListener {

        fun onEdit(food: Food)

        fun onDelete(food: Food)
    }

    class FoodViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        val ivFoodImage: ImageView =
            itemView.findViewById(R.id.ivFoodImage)

        val tvFoodName: TextView =
            itemView.findViewById(R.id.tvFoodName)

        val tvFoodDescription: TextView =
            itemView.findViewById(R.id.tvFoodDescription)

        val tvFoodCategory =
            itemView.findViewById<TextView>(
                R.id.tvFoodCategory
            )

        val tvFoodPrice: TextView =
            itemView.findViewById(R.id.tvFoodPrice)

        val tvFoodAvailability: TextView =
            itemView.findViewById(R.id.tvFoodAvailability)

        val btnEditFood: MaterialButton =
            itemView.findViewById(R.id.btnEditFood)

        val btnDeleteFood: MaterialButton =
            itemView.findViewById(R.id.btnDeleteFood)


    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): FoodViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_admin_food,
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



        // =========================
        // FOOD INFORMATION
        // =========================

        holder.tvFoodName.text = food.name

        holder.tvFoodDescription.text =
            food.description ?: "No description"

        holder.tvFoodCategory.text =
            "Category: ${food.category ?: "Not specified"}"

        holder.tvFoodPrice.text =
            "RM %.2f".format(food.price)

        holder.tvFoodAvailability.text =
            if (food.available) {
                "Available"
            } else {
                "Unavailable"
            }




        // =========================
        // EDIT
        // =========================

        holder.btnEditFood.setOnClickListener {
            listener.onEdit(food)
        }

        // =========================
        // DELETE
        // =========================

        holder.btnDeleteFood.setOnClickListener {
            listener.onDelete(food)
        }
        holder.tvFoodCategory.text =
            "Category: ${food.category ?: "Not specified"}"
        holder.tvFoodCategory.text =
            "Category: ${food.category ?: "Not specified"}"

        // =========================
        // FOOD IMAGE
        // =========================

        if (food.imageId != null) {

            val imageUrl =
                "${ApiClient.BASE_URL}images/${food.imageId}/data"

            holder.ivFoodImage.load(imageUrl) {

                crossfade(true)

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
    }

    override fun getItemCount(): Int {
        return foods.size
    }
}