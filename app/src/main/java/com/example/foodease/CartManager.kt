package com.example.foodease

import com.example.foodease.api.Food

data class CartItem(
    val food: Food,
    var quantity: Int = 1
)

object CartManager {

    private val cartItems = mutableListOf<CartItem>()

    // Restaurant that this cart belongs to
    private var restaurantId: Int? = null

    fun addToCart(
        food: Food,
        restaurantId: Int
    ) {

        // Remember the restaurant
        if (this.restaurantId == null) {
            this.restaurantId = restaurantId
        }

        val existingItem =
            cartItems.find {
                it.food.id == food.id
            }

        if (existingItem != null) {

            existingItem.quantity++

        } else {

            cartItems.add(
                CartItem(
                    food = food,
                    quantity = 1
                )
            )
        }
    }

    fun getItems(): List<CartItem> {
        return cartItems
    }

    fun getRestaurantId(): Int? {
        return restaurantId
    }

    fun increaseQuantity(foodId: Int) {

        val item =
            cartItems.find {
                it.food.id == foodId
            }

        item?.quantity = item?.quantity?.plus(1) ?: 0
    }

    fun decreaseQuantity(foodId: Int) {

        val item =
            cartItems.find {
                it.food.id == foodId
            }

        if (item != null) {

            item.quantity--

            if (item.quantity <= 0) {
                cartItems.remove(item)
            }
        }
    }

    fun removeItem(foodId: Int) {

        cartItems.removeAll {
            it.food.id == foodId
        }
    }

    fun getTotal(): Double {

        return cartItems.sumOf {
            it.food.price * it.quantity
        }
    }

    fun getItemCount(): Int {

        return cartItems.sumOf {
            it.quantity
        }
    }

    fun clearCart() {

        cartItems.clear()

        restaurantId = null
    }
}