package com.example.foodease

import android.content.Context
import android.content.SharedPreferences
import com.example.foodease.api.Food
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class CartItem(
    val food: Food,
    var quantity: Int = 1
)

enum class AddToCartResult {
    ADDED,

    // Cart already holds food from another restaurant; nothing was added.
    // Caller should ask the user, then call startNewCartWith().
    DIFFERENT_RESTAURANT
}

object CartManager {

    private const val PREFS_NAME = "FoodEaseCart"
    private const val KEY_ITEMS = "items"
    private const val KEY_RESTAURANT_ID = "restaurant_id"

    private val cartItems = mutableListOf<CartItem>()

    // Restaurant that this cart belongs to
    private var restaurantId: Int? = null

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    // =========================
    // PERSISTENCE
    // =========================

    // Call once from FoodEaseApplication so the cart survives
    // the app being closed or killed in the background.
    fun init(context: Context) {

        prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        load()
    }

    private fun load() {

        val p = prefs ?: return
        val json = p.getString(KEY_ITEMS, null) ?: return

        val saved: List<CartItem> = try {
            gson.fromJson(
                json,
                object : TypeToken<List<CartItem>>() {}.type
            ) ?: emptyList()
        } catch (e: Exception) {
            // Corrupt or outdated data: start with an empty cart.
            emptyList()
        }

        cartItems.clear()
        cartItems.addAll(saved.filter { it.quantity > 0 })

        restaurantId =
            if (cartItems.isEmpty() || !p.contains(KEY_RESTAURANT_ID)) null
            else p.getInt(KEY_RESTAURANT_ID, 0)
    }

    private fun save() {

        val editor = prefs?.edit() ?: return

        editor.putString(KEY_ITEMS, gson.toJson(cartItems))

        val id = restaurantId
        if (id != null) {
            editor.putInt(KEY_RESTAURANT_ID, id)
        } else {
            editor.remove(KEY_RESTAURANT_ID)
        }

        editor.apply()
    }

    // =========================
    // CART ACTIONS
    // =========================

    fun addToCart(
        food: Food,
        restaurantId: Int
    ): AddToCartResult {

        val current = this.restaurantId

        if (current != null && current != restaurantId && cartItems.isNotEmpty()) {
            return AddToCartResult.DIFFERENT_RESTAURANT
        }

        this.restaurantId = restaurantId

        val existingItem =
            cartItems.find {
                it.food.id == food.id
            }

        if (existingItem != null) {
            existingItem.quantity++
        } else {
            cartItems.add(CartItem(food = food, quantity = 1))
        }

        save()

        return AddToCartResult.ADDED
    }

    // Empties the cart and adds this food as its first item.
    fun startNewCartWith(
        food: Food,
        restaurantId: Int
    ) {
        cartItems.clear()
        this.restaurantId = null
        addToCart(food, restaurantId)
    }

    fun getItems(): List<CartItem> {
        return cartItems
    }

    fun getRestaurantId(): Int? {
        return restaurantId
    }

    fun increaseQuantity(foodId: Int) {

        val item = cartItems.find { it.food.id == foodId } ?: return

        item.quantity++

        save()
    }

    fun decreaseQuantity(foodId: Int) {

        val item = cartItems.find { it.food.id == foodId } ?: return

        item.quantity--

        if (item.quantity <= 0) {
            cartItems.remove(item)
        }

        resetRestaurantIfEmpty()
        save()
    }

    fun removeItem(foodId: Int) {

        cartItems.removeAll { it.food.id == foodId }

        resetRestaurantIfEmpty()
        save()
    }

    fun getTotal(): Double {
        return cartItems.sumOf { it.food.price * it.quantity }
    }

    fun getItemCount(): Int {
        return cartItems.sumOf { it.quantity }
    }

    fun clearCart() {

        cartItems.clear()

        restaurantId = null

        save()
    }

    // An empty cart shouldn't stay tied to the last restaurant.
    private fun resetRestaurantIfEmpty() {
        if (cartItems.isEmpty()) {
            restaurantId = null
        }
    }
}
