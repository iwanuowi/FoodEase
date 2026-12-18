package com.example.foodease.api

data class RegisterRequest(
    val username: String,
    val password: String
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class AuthResponse(
    val id: Int,
    val username: String,
    val role: String,
    val token: String
)

data class UserResponse(
    val id: Int?,
    val username: String?,
    val role: String?
)

data class Restaurant(
    val id: Int? = null,
    val name: String,
    val address: String,
    val rating: Double,
    val reviewCount: Int,
    val priceRange: String,
    val latitude: Double,
    val longitude: Double,
    val image: Image? = null
)

data class Food(
    val id: Int,
    val name: String,
    val description: String?,
    val price: Double,
    val category: String?,
    val available: Boolean,
    val imageId: Int? = null
)

data class Image(
    val id: Int,
    val name: String?,
    val type: String?
)


data class ImageResponse(
    val id: Int,
    val name: String?,
    val type: String?
)


data class OrderRequest(
    val restaurantId: Int,
    val orderType: String,
    val tableNumber: Int,
    val paymentMethod: String,
    val items: List<OrderItemRequest>
)

data class OrderItemRequest(
    val foodId: Int,
    val quantity: Int
)

data class OrderResponse(
    val id: Int,
    val restaurant: RestaurantResponse?,
    val orderType: String?,
    val tableNumber: Int,
    val status: String,
    val totalPrice: Double,
    val paymentMethod: String?,
    val paymentStatus: String?,
    val createdAt: String?,
    val orderItems: List<OrderItemResponse>?
)

data class RestaurantResponse(
    val id: Int,
    val name: String
)

data class OrderItemResponse(
    val food: FoodResponse?,
    val quantity: Int,
    val price: Double
)

data class FoodResponse(
    val id: Int,
    val name: String
)

data class RestaurantAdminResponse(
    val id: Int,
    val restaurantId: Int?,
    val restaurantName: String?,
    val adminId: Int?,
    val adminUsername: String?
)

data class AdminResponse(
    val id: Int,
    val username: String,
    val role: String
)
data class UpdateOrderStatusRequest(
    val status: String
)


