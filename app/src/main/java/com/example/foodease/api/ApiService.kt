package com.example.foodease.api

import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("users")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<UserResponse>

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>


    // =========================
    // RESTAURANTS
    // =========================

    @GET("restaurants")
    fun getRestaurants(): Call<List<Restaurant>>


    // =========================
    // FOOD
    // =========================

    @GET("foods/restaurant/{restaurantId}")
    fun getFoodsByRestaurant(
        @Path("restaurantId") restaurantId: Int
    ): Call<List<Food>>

    @POST("foods")
    fun createFood(
        @Query("restaurantId") restaurantId: Int,
        @Body food: Food
    ): Call<Food>

    @PUT("foods/{id}")
    fun updateFood(
        @Path("id") id: Int,
        @Body food: Food
    ): Call<Food>

    @DELETE("foods/{id}")
    fun deleteFood(
        @Path("id") id: Int
    ): Call<Void>


    @DELETE("restaurants/{id}")
    fun deleteRestaurant(
        @Path("id") id: Int
    ): Call<Void>


    // =========================
    // CUSTOMER ORDERS
    // =========================

    @POST("orders")
    fun createOrder(
        @Body request: OrderRequest
    ): Call<OrderResponse>

    @GET("orders/my-orders")
    fun getMyOrders(): Call<List<OrderResponse>>


    // =========================
    // ADMIN ORDERS
    // =========================

    @GET("orders/restaurant/{restaurantId}")
    fun getRestaurantOrders(
        @Path("restaurantId") restaurantId: Int
    ): Call<List<OrderResponse>>

    @PUT("orders/{id}/status")
    fun updateOrderStatus(
        @Path("id") id: Int,
        @Body request: UpdateOrderStatusRequest
    ): Call<OrderResponse>

    @GET("restaurant-admins")
    fun getRestaurantAdmins(): Call<List<RestaurantAdminResponse>>

    @GET("restaurant-admins/admin/{adminId}")
    fun getRestaurantAdminByAdmin(
        @Path("adminId") adminId: Int
    ): Call<RestaurantAdminResponse>


    @Multipart
    @POST("images")
    fun uploadImage(
        @Part file: MultipartBody.Part
    ): Call<ImageResponse>

    @PUT("foods/{foodId}/image")
    fun assignFoodImage(
        @Path("foodId") foodId: Int,
        @Query("imageId") imageId: Int
    ): Call<Food>

    @POST("restaurants")
    fun createRestaurant(
        @Body restaurant: Restaurant
    ): Call<Restaurant>

    @POST("restaurant-admins")
    fun assignRestaurantAdmin(
        @Query("restaurantId") restaurantId: Int,
        @Query("adminId") adminId: Int
    ): Call<RestaurantAdminResponse>

    @GET("restaurants/{restaurantId}/tables")
    fun getOccupiedTables(
        @Path("restaurantId") restaurantId: Int
    ): Call<List<Int>>

    @GET("users/admins")
    fun getAdmins(): Call<List<AdminResponse>>

    @GET("orders/restaurant/{restaurantId}/unpaid-dine-in")
    fun getUnpaidDineInOrders(
        @Path("restaurantId") restaurantId: Int
    ): Call<List<OrderResponse>>

    @PUT("orders/{id}/payment")
    fun markOrderAsPaid(
        @Path("id") orderId: Int
    ): Call<OrderResponse>



}