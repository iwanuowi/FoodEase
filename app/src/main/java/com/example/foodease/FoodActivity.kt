package com.example.foodease

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast

import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.example.foodease.api.ApiClient
import com.example.foodease.api.Food

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FoodActivity : AppCompatActivity() {

    private lateinit var recyclerFoods: RecyclerView
    private lateinit var foodAdapter: FoodAdapter

    private var restaurantId: Int = -1

    // ============================================================
    // ORDERING
    // ============================================================

    private var orderingEnabled = false
    private var orderType: String? = null
    private var selectedTableNumber: Int? = null

    // ============================================================
    // FOOD / CATEGORY
    // ============================================================

    private var allFoods = listOf<Food>()
    private var selectedCategory = "ALL"

    // Loading / empty / error view over the food list
    private lateinit var listState: ListStateView
    private var foodsLoaded = false

    // ============================================================
    // ACTIVITY CREATED
    // ============================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_food)

        setupWindowInsets()
        setupRestaurantInformation()
        setupBackButton()
        setupFoodRecyclerView()
        setupCart()
        setupOrdering()
        setupCategories()

        getFoods()
    }

    // ============================================================
    // WINDOW INSETS
    // ============================================================

    private fun setupWindowInsets() {

        val rootView = findViewById<View>(R.id.main)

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
    }

    // ============================================================
    // RESTAURANT INFORMATION
    // ============================================================

    private fun setupRestaurantInformation() {

        restaurantId =
            intent.getIntExtra(
                "restaurant_id",
                -1
            )

        val restaurantName =
            intent.getStringExtra(
                "restaurant_name"
            ) ?: "Restaurant"

        val restaurantNameText =
            findViewById<TextView>(
                R.id.tvRestaurantName
            )

        restaurantNameText.text =
            restaurantName

        if (restaurantId == -1) {

            Log.e(
                "FoodEase",
                "No restaurant ID was provided"
            )

            Toast.makeText(
                this,
                "Restaurant not found",
                Toast.LENGTH_LONG
            ).show()

            finish()
        }
    }

    // ============================================================
    // BACK BUTTON
    // ============================================================

    private fun setupBackButton() {

        val btnBack =
            findViewById<CardView>(
                R.id.btnBack
            )

        btnBack.setOnClickListener {
            finish()
        }
    }

    // ============================================================
    // FOOD RECYCLERVIEW
    // ============================================================

    private fun setupFoodRecyclerView() {

        recyclerFoods =
            findViewById(
                R.id.recyclerFoods
            )

        recyclerFoods.layoutManager =
            LinearLayoutManager(this)

        foodAdapter =
            FoodAdapter(
                foods = emptyList(),
                restaurantId = restaurantId,
                orderingEnabled = false
            ) {

                updateCartBadge()
            }

        recyclerFoods.adapter =
            foodAdapter

        listState = ListStateView(
            activity = this,
            list = recyclerFoods,
            swipeRefresh = findViewById(R.id.swipeRefreshFoods),
            emptyIcon = "🍽️",
            emptyTitle = "No dishes yet",
            emptyMessage = "This restaurant hasn't added any food to its menu.",
            onRetry = { getFoods() }
        )
    }

    // ============================================================
    // CART
    // ============================================================

    private fun setupCart() {

        val btnCart =
            findViewById<CardView>(
                R.id.btnCart
            )

        btnCart.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    CartActivity::class.java
                )
            )
        }

        updateCartBadge()
    }

    // ============================================================
    // ORDERING
    // ============================================================

    private fun setupOrdering() {

        val btnStartOrdering =
            findViewById<CardView>(
                R.id.btnStartOrdering
            )

        btnStartOrdering.setOnClickListener {

            showOrderTypeDialog(
                btnStartOrdering
            )
        }
    }

    // ============================================================
    // RESUME
    // ============================================================

    override fun onResume() {
        super.onResume()

        updateCartBadge()
    }

    // ============================================================
    // ORDER TYPE DIALOG
    // ============================================================

    private fun showOrderTypeDialog(
        btnStartOrdering: CardView
    ) {

        val dialogView =
            LayoutInflater.from(this)
                .inflate(
                    R.layout.dialog_order_type,
                    null
                )

        val cardDineIn =
            dialogView.findViewById<CardView>(
                R.id.cardDineIn
            )

        val cardTakeAway =
            dialogView.findViewById<CardView>(
                R.id.cardTakeAway
            )

        val btnCancel =
            dialogView.findViewById<TextView>(
                R.id.btnCancelOrderType
            )

        val dialog =
            AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        // ========================================================
        // DINE IN
        // ========================================================

        cardDineIn.setOnClickListener {

            orderType = "DINE_IN"

            saveOrderType(
                "DINE_IN"
            )

            dialog.dismiss()

            showTableNumberDialog(
                btnStartOrdering
            )
        }

        // ========================================================
        // TAKE AWAY
        // ========================================================

        cardTakeAway.setOnClickListener {

            orderType = "TAKE_AWAY"

            selectedTableNumber = null

            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )
                .edit()
                .putString(
                    "order_type",
                    "TAKE_AWAY"
                )
                .remove(
                    "table_number"
                )
                .apply()

            dialog.dismiss()

            enableOrdering(
                btnStartOrdering,
                "● Ordering • Take Away"
            )

            Toast.makeText(
                this,
                "Take Away ordering enabled",
                Toast.LENGTH_SHORT
            ).show()
        }

        // ========================================================
        // CANCEL
        // ========================================================

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        // ========================================================
        // SHOW
        // ========================================================

        dialog.show()

        dialog.window?.setLayout(
            (
                    resources.displayMetrics.widthPixels * 0.92
                    ).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    // ============================================================
    // SAVE ORDER TYPE
    // ============================================================

    private fun saveOrderType(
        type: String
    ) {

        getSharedPreferences(
            "FoodEasePrefs",
            MODE_PRIVATE
        )
            .edit()
            .putString(
                "order_type",
                type
            )
            .apply()
    }

    // ============================================================
    // ENABLE ORDERING
    // ============================================================

    private fun enableOrdering(
        btnStartOrdering: CardView,
        statusText: String
    ) {

        orderingEnabled = true

        // Hide start ordering button
        btnStartOrdering.visibility =
            View.GONE

        // Show status card
        val orderingStatusCard =
            findViewById<CardView>(
                R.id.orderingStatusCard
            )

        orderingStatusCard.visibility =
            View.VISIBLE

        val orderingStatus =
            findViewById<TextView>(
                R.id.tvOrderingStatus
            )

        orderingStatus.text =
            statusText

        // Enable food ordering
        foodAdapter.setOrderingEnabled(
            true
        )

        // Refresh current category
        filterFoods(
            selectedCategory
        )
    }

    // ============================================================
    // CATEGORY BUTTONS
    // ============================================================

    private fun setupCategories() {

        val btnAll =
            findViewById<TextView>(
                R.id.btnCategoryAll
            )

        val btnMainCourse =
            findViewById<TextView>(
                R.id.btnCategoryMainCourse
            )

        val btnAppetizer =
            findViewById<TextView>(
                R.id.btnCategoryAppetizer
            )

        val btnSnack =
            findViewById<TextView>(
                R.id.btnCategorySnack
            )

        val btnDessert =
            findViewById<TextView>(
                R.id.btnCategoryDessert
            )

        val btnDrink =
            findViewById<TextView>(
                R.id.btnCategoryDrink
            )

        btnAll.setOnClickListener {
            filterFoods("ALL")
        }

        btnMainCourse.setOnClickListener {
            filterFoods("MAIN_COURSE")
        }

        btnAppetizer.setOnClickListener {
            filterFoods("APPETIZER")
        }

        btnSnack.setOnClickListener {
            filterFoods("SNACK")
        }

        btnDessert.setOnClickListener {
            filterFoods("DESSERT")
        }

        btnDrink.setOnClickListener {
            filterFoods("DRINK")
        }

        updateCategoryButtons(
            "ALL"
        )
    }

    // ============================================================
    // FILTER FOODS
    // ============================================================

    private fun filterFoods(
        category: String
    ) {

        selectedCategory = category

        val filteredFoods =
            if (category == "ALL") {

                allFoods

            } else {

                allFoods.filter { food ->

                    food.category?.equals(
                        category,
                        ignoreCase = true
                    ) == true
                }
            }

        Log.d(
            "FoodEase",
            "Category: $category"
        )

        Log.d(
            "FoodEase",
            "Foods displayed: ${filteredFoods.size}"
        )

        foodAdapter.updateFoods(
            filteredFoods
        )

        // Only once data has arrived, so switching category
        // during the first load doesn't hide the spinner.
        if (foodsLoaded) {
            if (allFoods.isNotEmpty() && filteredFoods.isEmpty()) {
                listState.showContent(
                    isEmpty = true,
                    emptyTitleOverride = "Nothing in this category",
                    emptyMessageOverride = "Try another category or tap All."
                )
            } else {
                listState.showContent(isEmpty = filteredFoods.isEmpty())
            }
        }

        updateCategoryButtons(
            category
        )
    }

    // ============================================================
    // CATEGORY BUTTON DESIGN
    // ============================================================

    private fun updateCategoryButtons(
        selected: String
    ) {

        val buttons =
            mapOf(

                "ALL" to
                        findViewById<TextView>(
                            R.id.btnCategoryAll
                        ),

                "MAIN_COURSE" to
                        findViewById<TextView>(
                            R.id.btnCategoryMainCourse
                        ),

                "APPETIZER" to
                        findViewById<TextView>(
                            R.id.btnCategoryAppetizer
                        ),

                "SNACK" to
                        findViewById<TextView>(
                            R.id.btnCategorySnack
                        ),

                "DESSERT" to
                        findViewById<TextView>(
                            R.id.btnCategoryDessert
                        ),

                "DRINK" to
                        findViewById<TextView>(
                            R.id.btnCategoryDrink
                        )
            )

        buttons.forEach { (category, button) ->

            if (category == selected) {

                button.setBackgroundResource(
                    R.drawable.category_selected
                )

                button.setTextColor(
                    Color.WHITE
                )

                button.setTypeface(
                    null,
                    Typeface.BOLD
                )

            } else {

                button.setBackgroundResource(
                    R.drawable.category_unselected
                )

                button.setTextColor(
                    Color.rgb(
                        51,
                        51,
                        51
                    )
                )

                button.setTypeface(
                    null,
                    Typeface.NORMAL
                )
            }
        }
    }

    // ============================================================
    // TABLE SELECTION
    // ============================================================

    private fun showTableNumberDialog(
        btnStartOrdering: CardView
    ) {

        val dialogView =
            LayoutInflater.from(this)
                .inflate(
                    R.layout.dialog_table_selection,
                    null
                )

        val dialog =
            AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        // ========================================================
        // TABLE LIST
        // ========================================================

        val tableCards =
            listOf(

                R.id.table1 to 1,
                R.id.table2 to 2,
                R.id.table3 to 3,
                R.id.table4 to 4,
                R.id.table5 to 5,
                R.id.table6 to 6,
                R.id.table7 to 7,
                R.id.table8 to 8,
                R.id.table9 to 9,
                R.id.table10 to 10
            )

        // ========================================================
        // DISABLE WHILE LOADING
        // ========================================================

        tableCards.forEach { (viewId, _) ->

            val tableCard =
                dialogView.findViewById<CardView>(
                    viewId
                )

            tableCard.isEnabled = false
            tableCard.alpha = 0.45f
        }

        // ========================================================
        // SHOW DIALOG
        // ========================================================

        dialog.show()

        dialog.window?.setLayout(
            (
                    resources.displayMetrics.widthPixels * 0.92
                    ).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        // ========================================================
        // CANCEL
        // ========================================================

        val btnCancel =
            dialogView.findViewById<TextView>(
                R.id.btnCancelTable
            )

        btnCancel.setOnClickListener {

            dialog.dismiss()

            orderType = null
        }

        // ========================================================
        // LOAD OCCUPIED TABLES
        // ========================================================

        loadOccupiedTables(
            dialog,
            dialogView,
            tableCards,
            btnStartOrdering
        )
    }

    // ============================================================
    // LOAD OCCUPIED TABLES
    // ============================================================

    private fun loadOccupiedTables(
        dialog: AlertDialog,
        dialogView: View,
        tableCards: List<Pair<Int, Int>>,
        btnStartOrdering: CardView
    ) {

        Log.d(
            "FoodEase",
            "Checking occupied tables for restaurant: $restaurantId"
        )

        ApiClient
            .getApi(this)
            .getOccupiedTables(
                restaurantId
            )
            .enqueue(
                object : Callback<List<Int>> {

                    override fun onResponse(
                        call: Call<List<Int>>,
                        response: Response<List<Int>>
                    ) {

                        Log.d(
                            "FoodEase",
                            "Table API response: ${response.code()}"
                        )

                        if (!response.isSuccessful) {

                            Log.e(
                                "FoodEase",
                                "Table request failed: ${response.code()}"
                            )

                            Toast.makeText(
                                this@FoodActivity,
                                "Failed to load tables (${response.code()})",
                                Toast.LENGTH_LONG
                            ).show()

                            dialog.dismiss()

                            return
                        }

                        val occupiedTables =
                            response.body()
                                ?: emptyList()

                        Log.d(
                            "FoodEase",
                            "Occupied tables: $occupiedTables"
                        )

                        setupTableCards(
                            dialog,
                            dialogView,
                            tableCards,
                            occupiedTables,
                            btnStartOrdering
                        )
                    }

                    override fun onFailure(
                        call: Call<List<Int>>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FoodEase",
                            "Table request error",
                            t
                        )

                        Toast.makeText(
                            this@FoodActivity,
                            "Connection error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()

                        dialog.dismiss()
                    }
                }
            )
    }

    // ============================================================
    // SETUP TABLE CARDS
    // ============================================================

    private fun setupTableCards(
        dialog: AlertDialog,
        dialogView: View,
        tableCards: List<Pair<Int, Int>>,
        occupiedTables: List<Int>,
        btnStartOrdering: CardView
    ) {

        tableCards.forEach { (viewId, tableNumber) ->

            val tableCard =
                dialogView.findViewById<CardView>(
                    viewId
                )

            if (
                occupiedTables.contains(
                    tableNumber
                )
            ) {

                // ==================================================
                // OCCUPIED
                // ==================================================

                tableCard.isEnabled =
                    false

                tableCard.alpha =
                    0.35f

            } else {

                // ==================================================
                // AVAILABLE
                // ==================================================

                tableCard.isEnabled =
                    true

                tableCard.alpha =
                    1.0f

                tableCard.setOnClickListener {

                    selectTable(
                        dialog,
                        tableNumber,
                        btnStartOrdering
                    )
                }
            }
        }
    }

    // ============================================================
    // SELECT TABLE
    // ============================================================

    private fun selectTable(
        dialog: AlertDialog,
        tableNumber: Int,
        btnStartOrdering: CardView
    ) {

        selectedTableNumber =
            tableNumber

        orderType =
            "DINE_IN"

        // ========================================================
        // SAVE ORDER INFORMATION
        // ========================================================

        getSharedPreferences(
            "FoodEasePrefs",
            MODE_PRIVATE
        )
            .edit()
            .putString(
                "order_type",
                "DINE_IN"
            )
            .putString(
                "table_number",
                tableNumber.toString()
            )
            .apply()

        // ========================================================
        // CLOSE DIALOG
        // ========================================================

        dialog.dismiss()

        // ========================================================
        // ENABLE ORDERING
        // ========================================================

        enableOrdering(
            btnStartOrdering,
            "● Ordering • Table $tableNumber"
        )

        Toast.makeText(
            this,
            "Table $tableNumber selected",
            Toast.LENGTH_SHORT
        ).show()
    }

    // ============================================================
    // CART BADGE
    // ============================================================

    private fun updateCartBadge() {

        val badge =
            findViewById<TextView>(
                R.id.tvCartBadge
            )

        val cartCount =
            CartManager
                .getItems()
                .sumOf {
                    it.quantity
                }

        if (cartCount > 0) {

            badge.text =
                if (cartCount > 99) {
                    "99+"
                } else {
                    cartCount.toString()
                }

            badge.visibility =
                View.VISIBLE

        } else {

            badge.visibility =
                View.GONE
        }
    }

    // ============================================================
    // GET FOODS
    // ============================================================

    private fun getFoods() {

        listState.showLoading()

        Log.d(
            "FoodEase",
            "Loading foods for restaurant: $restaurantId"
        )

        ApiClient
            .getApi(this)
            .getFoodsByRestaurant(
                restaurantId
            )
            .enqueue(
                object : Callback<List<Food>> {

                    override fun onResponse(
                        call: Call<List<Food>>,
                        response: Response<List<Food>>
                    ) {

                        Log.d(
                            "FoodEase",
                            "Food API response: ${response.code()}"
                        )

                        if (response.isSuccessful) {

                            val foods =
                                response.body()
                                    ?: emptyList()

                            Log.d(
                                "FoodEase",
                                "Foods received: ${foods.size}"
                            )

                            // Save complete list
                            allFoods =
                                foods

                            foodsLoaded = true

                            // Display selected category
                            filterFoods(
                                selectedCategory
                            )

                        } else {

                            Log.e(
                                "FoodEase",
                                "Food request failed: ${response.code()}"
                            )

                            listState.showError(
                                ListStateView.httpErrorMessage(response.code())
                            )
                        }
                    }

                    override fun onFailure(
                        call: Call<List<Food>>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FoodEase",
                            "Food request error",
                            t
                        )

                        listState.showError(
                            ListStateView.connectionErrorMessage(t)
                        )
                    }
                }
            )
    }
}