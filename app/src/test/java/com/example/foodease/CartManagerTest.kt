package com.example.foodease

import com.example.foodease.api.Food
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// CartManager is not given a Context here, so it runs purely in memory
// (saving to SharedPreferences is skipped).
class CartManagerTest {

    private val nasiLemak = food(id = 1, price = 8.50)
    private val teh = food(id = 2, price = 2.00)
    private val pizza = food(id = 3, price = 25.00)

    private val restaurantA = 10
    private val restaurantB = 20

    @Before
    fun setUp() {
        CartManager.clearCart()
    }

    @Test
    fun addToCart_newItem_isAddedWithQuantityOne() {
        val result = CartManager.addToCart(nasiLemak, restaurantA)

        assertEquals(AddToCartResult.ADDED, result)
        assertEquals(1, CartManager.getItems().size)
        assertEquals(1, CartManager.getItems()[0].quantity)
        assertEquals(restaurantA, CartManager.getRestaurantId())
    }

    @Test
    fun addToCart_sameItemTwice_increasesQuantity() {
        CartManager.addToCart(nasiLemak, restaurantA)
        CartManager.addToCart(nasiLemak, restaurantA)

        assertEquals(1, CartManager.getItems().size)
        assertEquals(2, CartManager.getItems()[0].quantity)
    }

    @Test
    fun addToCart_otherRestaurant_isRejectedAndCartUnchanged() {
        CartManager.addToCart(nasiLemak, restaurantA)

        val result = CartManager.addToCart(pizza, restaurantB)

        assertEquals(AddToCartResult.DIFFERENT_RESTAURANT, result)
        assertEquals(1, CartManager.getItems().size)
        assertEquals(nasiLemak, CartManager.getItems()[0].food)
        assertEquals(restaurantA, CartManager.getRestaurantId())
    }

    @Test
    fun startNewCartWith_replacesCartWithNewRestaurant() {
        CartManager.addToCart(nasiLemak, restaurantA)
        CartManager.addToCart(teh, restaurantA)

        CartManager.startNewCartWith(pizza, restaurantB)

        assertEquals(1, CartManager.getItems().size)
        assertEquals(pizza, CartManager.getItems()[0].food)
        assertEquals(restaurantB, CartManager.getRestaurantId())
    }

    @Test
    fun emptyingCart_allowsOtherRestaurantWithoutPrompt() {
        CartManager.addToCart(nasiLemak, restaurantA)
        CartManager.removeItem(nasiLemak.id)

        assertNull(CartManager.getRestaurantId())
        assertEquals(
            AddToCartResult.ADDED,
            CartManager.addToCart(pizza, restaurantB)
        )
    }

    @Test
    fun decreaseQuantity_toZero_removesItemAndResetsRestaurant() {
        CartManager.addToCart(nasiLemak, restaurantA)

        CartManager.decreaseQuantity(nasiLemak.id)

        assertTrue(CartManager.getItems().isEmpty())
        assertNull(CartManager.getRestaurantId())
    }

    @Test
    fun increaseQuantity_unknownItem_doesNothing() {
        CartManager.addToCart(nasiLemak, restaurantA)

        CartManager.increaseQuantity(999)

        assertEquals(1, CartManager.getItemCount())
    }

    @Test
    fun totalAndCount_reflectQuantities() {
        CartManager.addToCart(nasiLemak, restaurantA) // 8.50
        CartManager.addToCart(nasiLemak, restaurantA) // 8.50
        CartManager.addToCart(teh, restaurantA)       // 2.00
        CartManager.increaseQuantity(teh.id)          // 2.00

        assertEquals(4, CartManager.getItemCount())
        assertEquals(21.00, CartManager.getTotal(), 0.001)
    }

    @Test
    fun clearCart_emptiesEverything() {
        CartManager.addToCart(nasiLemak, restaurantA)

        CartManager.clearCart()

        assertTrue(CartManager.getItems().isEmpty())
        assertEquals(0.0, CartManager.getTotal(), 0.0)
        assertNull(CartManager.getRestaurantId())
    }

    private fun food(id: Int, price: Double) = Food(
        id = id,
        name = "Food $id",
        description = null,
        price = price,
        category = null,
        available = true
    )
}
