package com.example.foodease

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Restaurant

class SuperAdminRestaurantAdapter(
    private var restaurants: List<Restaurant>,
    private val onDeleteClick: (Restaurant) -> Unit
) : RecyclerView.Adapter<SuperAdminRestaurantAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val image: ImageView =
            itemView.findViewById(R.id.ivAdminRestaurantImage)

        val name: TextView =
            itemView.findViewById(R.id.tvAdminRestaurantName)

        val address: TextView =
            itemView.findViewById(R.id.tvAdminRestaurantAddress)

        val price: TextView =
            itemView.findViewById(R.id.tvAdminRestaurantPrice)

        val rating: TextView =
            itemView.findViewById(R.id.tvAdminRestaurantRating)

        val location: TextView =
            itemView.findViewById(R.id.tvAdminRestaurantLocation)

        val deleteButton: Button =
            itemView.findViewById(R.id.btnDeleteRestaurant)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.admin_restarant,
                parent,
                false
            )

        return ViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {

        val restaurant = restaurants[position]

        holder.name.text =
            restaurant.name

        holder.address.text =
            restaurant.address

        holder.price.text =
            "Price: ${restaurant.priceRange}"

        holder.rating.text =
            "⭐ ${restaurant.rating} · ${restaurant.reviewCount} reviews"

        holder.location.text =
            "📍 ${restaurant.latitude}, ${restaurant.longitude}"

        holder.deleteButton.setOnClickListener {
            onDeleteClick(restaurant)
        }

        // ========================================
        // RESTAURANT IMAGE
        // ========================================

        val imageId = restaurant.image?.id

        if (imageId != null) {

            val imageUrl =
                "${ApiClient.BASE_URL}images/$imageId/data"

            holder.image.load(imageUrl) {

                memoryCacheKey(
                    "restaurant_image_$imageId"
                )

                diskCacheKey(
                    "restaurant_image_$imageId"
                )

                crossfade(200)

                placeholder(
                    R.drawable.ic_launcher_background
                )

                error(
                    R.drawable.ic_launcher_background
                )
            }

        } else {

            holder.image.load(null)

            holder.image.setImageResource(
                R.drawable.ic_launcher_background
            )
        }
    }

    override fun getItemCount(): Int =
        restaurants.size

    fun updateRestaurants(
        newRestaurants: List<Restaurant>
    ) {

        if (restaurants == newRestaurants) {
            return
        }

        restaurants = newRestaurants
        notifyDataSetChanged()
    }
}