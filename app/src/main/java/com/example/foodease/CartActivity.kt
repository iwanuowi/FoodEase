package com.example.foodease

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.ApiClient
import com.example.foodease.api.OrderItemRequest
import com.example.foodease.api.OrderRequest
import com.example.foodease.api.OrderResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CartActivity : AppCompatActivity() {

    private lateinit var recyclerCart: RecyclerView
    private lateinit var tvCartTotal: TextView
    private lateinit var btnPlaceOrder: Button
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_cart)

        // --------------------------------
        // Window Insets
        // --------------------------------

        val rootView =
            findViewById<View>(R.id.main)

        ViewCompat.setOnApplyWindowInsetsListener(
            rootView
        ) { view, insets ->

            val systemBars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                view.paddingBottom
            )

            insets
        }

        // --------------------------------
        // Initialize Views
        // --------------------------------

        recyclerCart =
            findViewById(R.id.recyclerCart)

        tvCartTotal =
            findViewById(R.id.tvCartTotal)

        btnPlaceOrder =
            findViewById(R.id.btnPlaceOrder)

        // --------------------------------
        // Cart Adapter
        // --------------------------------

        cartAdapter = CartAdapter(
            CartManager.getItems()
        ) {
            updateCart()
        }

        recyclerCart.layoutManager =
            LinearLayoutManager(this)

        recyclerCart.adapter =
            cartAdapter

        // --------------------------------
        // Initial Cart Update
        // --------------------------------

        updateCart()

        // --------------------------------
        // Place Order Button
        // --------------------------------

        btnPlaceOrder.setOnClickListener {
            placeOrder()
        }
    }

    // =========================================================
    // UPDATE CART
    // =========================================================

    private fun updateCart() {

        cartAdapter.updateItems(
            CartManager.getItems()
        )

        tvCartTotal.text =
            "Total: RM %.2f".format(
                CartManager.getTotal()
            )

        btnPlaceOrder.isEnabled =
            CartManager.getItems().isNotEmpty()
    }

    // =========================================================
    // PLACE ORDER
    // =========================================================

    private fun placeOrder() {

        // --------------------------------
        // Check Cart
        // --------------------------------

        if (CartManager.getItems().isEmpty()) {

            Toast.makeText(
                this,
                "Your cart is empty",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Get Restaurant ID
        // --------------------------------

        val restaurantId =
            CartManager.getRestaurantId()

        if (restaurantId == null) {

            Toast.makeText(
                this,
                "Restaurant information is missing",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Get Shared Preferences
        // --------------------------------

        val prefs =
            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )

        // --------------------------------
        // Get Order Type
        // --------------------------------

        val orderType =
            prefs.getString(
                "order_type",
                null
            )

        if (orderType == null) {

            Toast.makeText(
                this,
                "Order type is missing",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // --------------------------------
        // Get Table Number
        // --------------------------------

        val tableNumber =
            if (orderType == "DINE_IN") {

                val tableNumberString =
                    prefs.getString(
                        "table_number",
                        null
                    )

                if (tableNumberString == null) {

                    Toast.makeText(
                        this,
                        "Table number is missing",
                        Toast.LENGTH_SHORT
                    ).show()

                    return
                }

                tableNumberString.toIntOrNull()
                    ?: run {

                        Toast.makeText(
                            this,
                            "Invalid table number",
                            Toast.LENGTH_SHORT
                        ).show()

                        return
                    }

            } else {

                // TAKE_AWAY
                0
            }

        // --------------------------------
        // Show Payment UI
        // --------------------------------

        showPaymentMethodDialog(
            restaurantId = restaurantId,
            orderType = orderType,
            tableNumber = tableNumber
        )
    }

    // =========================================================
    // PAYMENT METHOD BOTTOM SHEET
    // =========================================================

    private fun showPaymentMethodDialog(
        restaurantId: Int,
        orderType: String,
        tableNumber: Int
    ) {

        // --------------------------------
        // Inflate Payment Layout
        // --------------------------------

        val dialogView =
            layoutInflater.inflate(
                R.layout.dialog_payment_method,
                null
            )

        // --------------------------------
        // Create Dialog
        // --------------------------------

        val dialog =
            Dialog(this)

        dialog.setContentView(dialogView)

        dialog.setCancelable(true)

        // --------------------------------
        // Dialog Window
        // --------------------------------

        dialog.window?.apply {

            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            setGravity(
                Gravity.BOTTOM
            )

            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            attributes =
                attributes.apply {
                    gravity = Gravity.BOTTOM
                }
        }

        // --------------------------------
        // Find Payment Views
        // --------------------------------

        val cashCard =
            dialogView.findViewById<View>(
                R.id.paymentCash
            )

        val cardCard =
            dialogView.findViewById<View>(
                R.id.paymentCard
            )

        val ewalletCard =
            dialogView.findViewById<View>(
                R.id.paymentEwallet
            )

        val cashRadio =
            dialogView.findViewById<ImageView>(
                R.id.radioCash
            )

        val cardRadio =
            dialogView.findViewById<ImageView>(
                R.id.radioCard
            )

        val ewalletRadio =
            dialogView.findViewById<ImageView>(
                R.id.radioEwallet
            )

        val btnConfirm =
            dialogView.findViewById<Button>(
                R.id.btnConfirmPayment
            )

        // --------------------------------
        // Default Payment
        // --------------------------------

        var selectedPaymentMethod =
            "CASH"

        // --------------------------------
        // Update Selection UI
        // --------------------------------

        fun updateSelection() {

            // Radio buttons

            cashRadio.setImageResource(
                if (selectedPaymentMethod == "CASH") {
                    R.drawable.ic_radio_selected
                } else {
                    R.drawable.ic_radio_unselected
                }
            )

            cardRadio.setImageResource(
                if (selectedPaymentMethod == "CARD") {
                    R.drawable.ic_radio_selected
                } else {
                    R.drawable.ic_radio_unselected
                }
            )

            ewalletRadio.setImageResource(
                if (selectedPaymentMethod == "EWALLET") {
                    R.drawable.ic_radio_selected
                } else {
                    R.drawable.ic_radio_unselected
                }
            )

            // Highlight selected card

            cashCard.isSelected =
                selectedPaymentMethod == "CASH"

            cardCard.isSelected =
                selectedPaymentMethod == "CARD"

            ewalletCard.isSelected =
                selectedPaymentMethod == "EWALLET"
        }

        // --------------------------------
        // Cash
        // --------------------------------

        cashCard.setOnClickListener {

            selectedPaymentMethod =
                "CASH"

            updateSelection()
        }

        // --------------------------------
        // Card
        // --------------------------------

        cardCard.setOnClickListener {

            selectedPaymentMethod =
                "CARD"

            updateSelection()
        }

        // --------------------------------
        // E-Wallet
        // --------------------------------

        ewalletCard.setOnClickListener {

            selectedPaymentMethod =
                "EWALLET"

            updateSelection()
        }

        // --------------------------------
        // Confirm Payment
        // --------------------------------

        btnConfirm.setOnClickListener {

            dialog.dismiss()

            createOrder(
                restaurantId = restaurantId,
                orderType = orderType,
                tableNumber = tableNumber,
                paymentMethod = selectedPaymentMethod
            )
        }

        // --------------------------------
        // Initial UI
        // --------------------------------

        updateSelection()

        // --------------------------------
        // Show Dialog
        // --------------------------------

        dialog.show()

        // --------------------------------
        // Set Full Width
        // --------------------------------

        dialog.window?.apply {

            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            setGravity(
                Gravity.BOTTOM
            )
        }
    }

    // =========================================================
    // CREATE ORDER
    // =========================================================

    private fun createOrder(
        restaurantId: Int,
        orderType: String,
        tableNumber: Int,
        paymentMethod: String
    ) {

        // --------------------------------
        // Create Order Items
        // --------------------------------

        val orderItems =
            CartManager.getItems().map {

                OrderItemRequest(
                    foodId = it.food.id,
                    quantity = it.quantity
                )
            }

        // --------------------------------
        // Create Request
        // --------------------------------

        val request =
            OrderRequest(
                restaurantId = restaurantId,
                orderType = orderType,
                tableNumber = tableNumber,
                paymentMethod = paymentMethod,
                items = orderItems
            )

        // --------------------------------
        // Disable Button
        // --------------------------------

        btnPlaceOrder.isEnabled = false

        // --------------------------------
        // Send Request
        // --------------------------------

        ApiClient.getApi(this)
            .createOrder(request)
            .enqueue(
                object : Callback<OrderResponse> {

                    // =========================================
                    // RESPONSE
                    // =========================================

                    override fun onResponse(
                        call: Call<OrderResponse>,
                        response: Response<OrderResponse>
                    ) {

                        if (response.isSuccessful) {

                            // --------------------------------
                            // Success
                            // --------------------------------

                            Toast.makeText(
                                this@CartActivity,
                                "Order placed successfully!",
                                Toast.LENGTH_LONG
                            ).show()

                            // --------------------------------
                            // Clear Cart
                            // --------------------------------

                            CartManager.clearCart()

                            // --------------------------------
                            // Clear Order Information
                            // --------------------------------

                            getSharedPreferences(
                                "FoodEasePrefs",
                                MODE_PRIVATE
                            )
                                .edit()
                                .remove("table_number")
                                .remove("order_type")
                                .apply()

                            // --------------------------------
                            // Return From Cart
                            // --------------------------------

                            finish()

                        } else {

                            // --------------------------------
                            // Server Error
                            // --------------------------------

                            Toast.makeText(
                                this@CartActivity,
                                "Failed to place order: ${response.code()}",
                                Toast.LENGTH_LONG
                            ).show()

                            btnPlaceOrder.isEnabled =
                                true
                        }
                    }

                    // =========================================
                    // NETWORK FAILURE
                    // =========================================

                    override fun onFailure(
                        call: Call<OrderResponse>,
                        t: Throwable
                    ) {

                        Toast.makeText(
                            this@CartActivity,
                            "Network error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()

                        btnPlaceOrder.isEnabled =
                            true
                    }
                }
            )
    }
}