package com.example.foodease

import android.location.Location
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Restaurant

class RestaurantAdapter(
    private var restaurants: List<Restaurant>,
    private val onRestaurantClick: (Restaurant) -> Unit
) : RecyclerView.Adapter<RestaurantAdapter.RestaurantViewHolder>() {

    private var userLatitude: Double? = null
    private var userLongitude: Double? = null

    fun updateUserLocation(
        latitude: Double,
        longitude: Double
    ) {
        userLatitude = latitude
        userLongitude = longitude
        notifyDataSetChanged()
    }

    class RestaurantViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val distance: TextView =
            itemView.findViewById(R.id.tvRestaurantDistance)

        val image: ImageView =
            itemView.findViewById(R.id.ivRestaurantImage)

        val name: TextView =
            itemView.findViewById(R.id.tvRestaurantName)

        val address: TextView =
            itemView.findViewById(R.id.tvRestaurantAddress)

        val rating: TextView =
            itemView.findViewById(R.id.tvRestaurantRating)

        val price: TextView =
            itemView.findViewById(R.id.tvRestaurantPrice)



        val viewMenuButton: com.google.android.material.button.MaterialButton =
            itemView.findViewById(R.id.btnViewMenu)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RestaurantViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_restaurant,
                parent,
                false
            )

        return RestaurantViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: RestaurantViewHolder,
        position: Int
    ) {

        val restaurant = restaurants[position]

        // ========================================
        // DISTANCE
        // ========================================

        val latitude = userLatitude
        val longitude = userLongitude

        if (latitude != null && longitude != null) {

            val distance = FloatArray(1)

            Location.distanceBetween(
                latitude,
                longitude,
                restaurant.latitude,
                restaurant.longitude,
                distance
            )

            val distanceKm = distance[0] / 1000.0

            holder.distance.text =
                if (distanceKm < 1.0) {
                    "📍 ${distance[0].toInt()} m away"
                } else {
                    "📍 %.1f km away".format(distanceKm)
                }

            holder.distance.visibility =
                View.VISIBLE

        } else {

            holder.distance.visibility =
                View.GONE
        }

        // ========================================
        // RESTAURANT IMAGE
        // ========================================

        val imageId = restaurant.image?.id

        if (imageId != null) {

            val imageUrl =
                "${ApiClient.BASE_URL}images/$imageId/data"

            holder.image.load(imageUrl) {

                // Cache image using its database ID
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

            // Clear any previous recycled image
            holder.image.load(null)

            holder.image.setImageResource(
                R.drawable.ic_launcher_background
            )
        }

        // ========================================
        // RESTAURANT INFORMATION
        // ========================================

        holder.name.text =
            restaurant.name

        holder.address.text =
            restaurant.address

        // ========================================
        // RATING
        // ========================================

        holder.rating.text =
            "⭐ ${restaurant.rating}"


        // ========================================
        // PRICE
        // ========================================

        holder.price.text =
            restaurant.priceRange

        // ========================================
        // CARD CLICK
        // ========================================

        holder.itemView.setOnClickListener {
            onRestaurantClick(restaurant)
        }

        // ========================================
        // VIEW MENU
        // ========================================

        holder.viewMenuButton.setOnClickListener {
            onRestaurantClick(restaurant)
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

    fun getRestaurants(): List<Restaurant> {
        return restaurants
    }
}