package com.example.foodease

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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

    // ========================================
    // CATEGORY FILTER
    // ========================================

    private var allFoods = listOf<Food>()

    private var selectedCategory = "ALL"


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_food)

        // ========================================
        // GET RESTAURANT ID
        // ========================================

        restaurantId = intent.getIntExtra(
            "restaurant_id",
            -1
        )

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
            return
        }

        // ========================================
        // RECYCLERVIEW
        // ========================================

        recyclerFoods = findViewById(
            R.id.recyclerFoods
        )

        val btnCart = findViewById<Button>(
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

        foodAdapter = FoodAdapter(
            emptyList(),
            restaurantId
        )

        recyclerFoods.layoutManager =
            LinearLayoutManager(this)

        recyclerFoods.adapter =
            foodAdapter


        // ========================================
        // CATEGORY BUTTONS
        // ========================================

        setupCategoryButtons()


        // ========================================
        // SHOW TABLE NUMBER DIALOG
        // ========================================

        showTableNumberDialog()
    }


    // ========================================
    // CATEGORY BUTTON SETUP
    // ========================================

    private fun setupCategoryButtons() {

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


        // All selected when screen opens

        updateCategoryButtons("ALL")
    }


    // ========================================
    // FILTER FOODS
    // ========================================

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


        updateCategoryButtons(
            category
        )
    }


    // ========================================
    // UPDATE CATEGORY DESIGN
    // ========================================

    private fun updateCategoryButtons(selected: String) {

        val buttons = mapOf(
            "ALL" to findViewById<TextView>(R.id.btnCategoryAll),
            "MAIN_COURSE" to findViewById<TextView>(R.id.btnCategoryMainCourse),
            "APPETIZER" to findViewById<TextView>(R.id.btnCategoryAppetizer),
            "SNACK" to findViewById<TextView>(R.id.btnCategorySnack),
            "DESSERT" to findViewById<TextView>(R.id.btnCategoryDessert),
            "DRINK" to findViewById<TextView>(R.id.btnCategoryDrink)
        )

        buttons.forEach { (category, button) ->

            if (category == selected) {

                button.setBackgroundResource(
                    R.drawable.category_selected
                )

                button.setTextColor(
                    android.graphics.Color.WHITE
                )

                button.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )

            } else {

                button.setBackgroundResource(
                    R.drawable.category_unselected
                )

                button.setTextColor(
                    android.graphics.Color.rgb(
                        51,
                        51,
                        51
                    )
                )

                button.setTypeface(
                    null,
                    android.graphics.Typeface.NORMAL
                )
            }
        }
    }


    // ========================================
    // TABLE NUMBER DIALOG
    // ========================================

    private fun showTableNumberDialog() {

        val dialogView = LayoutInflater.from(this)
            .inflate(
                R.layout.dialog_table_number,
                null
            )

        val etTableNumber =
            dialogView.findViewById<EditText>(
                R.id.etTableNumber
            )

        val btnContinue =
            dialogView.findViewById<Button>(
                R.id.btnContinue
            )

        val btnCancel =
            dialogView.findViewById<Button>(
                R.id.btnCancelTable
            )

        val dialog =
            AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )


        // ========================================
        // CANCEL
        // ========================================

        btnCancel.setOnClickListener {

            dialog.dismiss()

            finish()
        }


        // ========================================
        // CONTINUE
        // ========================================

        btnContinue.setOnClickListener {

            val tableNumber =
                etTableNumber.text
                    .toString()
                    .trim()


            if (tableNumber.isEmpty()) {

                etTableNumber.error =
                    "Enter table number"

                etTableNumber.requestFocus()

                return@setOnClickListener
            }


            // ====================================
            // SAVE TABLE NUMBER
            // ====================================

            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )
                .edit()
                .putString(
                    "table_number",
                    tableNumber
                )
                .apply()


            Toast.makeText(
                this,
                "Table $tableNumber selected",
                Toast.LENGTH_SHORT
            ).show()


            // ====================================
            // CLOSE DIALOG
            // ====================================

            dialog.dismiss()


            // ====================================
            // LOAD FOOD
            // ====================================

            getFoods()
        }


        dialog.show()


        // ========================================
        // DIALOG WIDTH
        // ========================================

        dialog.window?.setLayout(
            (
                    resources.displayMetrics.widthPixels * 0.85
                    ).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }


    // ========================================
    // GET FOODS
    // ========================================

    private fun getFoods() {

        Log.d(
            "FoodEase",
            "Loading foods for restaurant: $restaurantId"
        )


        ApiClient
            .getApi(this)
            .getFoodsByRestaurant(restaurantId)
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


                            // ====================================
                            // SAVE COMPLETE FOOD LIST
                            // ====================================

                            allFoods = foods


                            // ====================================
                            // DISPLAY FOODS
                            // ====================================

                            filterFoods(
                                selectedCategory
                            )

                        } else {

                            Log.e(
                                "FoodEase",
                                "Food request failed: ${response.code()}"
                            )


                            Toast.makeText(
                                this@FoodActivity,
                                "Failed to load food (${response.code()})",
                                Toast.LENGTH_LONG
                            ).show()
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


                        Toast.makeText(
                            this@FoodActivity,
                            "Connection error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }
}