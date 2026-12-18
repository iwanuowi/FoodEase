package com.example.foodease

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Food
import com.example.foodease.api.ImageResponse
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.ByteArrayOutputStream
import java.io.File

class AdminFoodActivity : AppCompatActivity() {

    private val categories = listOf(
        "MAIN_COURSE",
        "DRINK",
        "DESSERT",
        "SNACK",
        "APPETIZER"
    )

    private lateinit var recyclerFoods: RecyclerView
    private lateinit var btnAddFood: Button
    private lateinit var listState: ListStateView



    private var restaurantId: Int = -1

    // Selected image for the food currently being added
    private var selectedImageUri: Uri? = null

    // ImageView inside the Add Food dialog
    private var foodImageView: ImageView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_admin_food)

        recyclerFoods = findViewById(R.id.recyclerFoods)
        btnAddFood = findViewById(R.id.btnAddFood)

        restaurantId = intent.getIntExtra(
            "restaurant_id",
            -1
        )

        if (restaurantId == -1) {

            Toast.makeText(
                this,
                "Restaurant not found",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        recyclerFoods.layoutManager =
            LinearLayoutManager(this)

        listState = ListStateView(
            activity = this,
            list = recyclerFoods,
            swipeRefresh = findViewById(R.id.swipeRefreshFoods),
            emptyIcon = "🍲",
            emptyTitle = "No dishes yet",
            emptyMessage = "Tap \"Add Food\" to create your first menu item.",
            onRetry = { loadFoods() }
        )

        loadFoods()

        btnAddFood.setOnClickListener {
            showAddFoodDialog()
        }
    }

    // ========================================
    // IMAGE PICKER RESULT
    // ========================================

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode == 100 && resultCode == RESULT_OK) {

            selectedImageUri = data?.data

            if (selectedImageUri != null) {

                // Show selected image in the dialog
                foodImageView?.setImageURI(
                    selectedImageUri
                )

                Toast.makeText(
                    this,
                    "Image selected",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ========================================
    // LOAD FOODS
    // ========================================

    private fun loadFoods() {

        listState.showLoading()

        ApiClient
            .getApi(this)
            .getFoodsByRestaurant(restaurantId)
            .enqueue(object : Callback<List<Food>> {

                override fun onResponse(
                    call: Call<List<Food>>,
                    response: Response<List<Food>>
                ) {

                    if (!response.isSuccessful) {

                        listState.showError(
                            ListStateView.httpErrorMessage(response.code())
                        )

                        return
                    }

                    val foods =
                        response.body()
                            ?: emptyList()

                    recyclerFoods.adapter =
                        AdminFoodAdapter(
                            foods,
                            object :
                                AdminFoodAdapter.OnFoodActionListener {

                                override fun onEdit(
                                    food: Food
                                ) {
                                    showEditFoodDialog(food)
                                }

                                override fun onDelete(
                                    food: Food
                                ) {
                                    deleteFood(food)
                                }
                            }
                        )

                    listState.showContent(
                        isEmpty = foods.isEmpty()
                    )
                }

                override fun onFailure(
                    call: Call<List<Food>>,
                    t: Throwable
                ) {

                    listState.showError(
                        ListStateView.connectionErrorMessage(t)
                    )
                }
            })
    }

    // ========================================
    // UPLOAD FOOD IMAGE
    // ========================================

    private fun uploadFoodImage(
        foodId: Int,
        imageUri: Uri
    ) {

        try {

            Log.d("FOOD_DEBUG", "Starting image processing")
            Log.d("FOOD_DEBUG", "Image URI: $imageUri")

            val inputStream = contentResolver.openInputStream(imageUri)

            if (inputStream == null) {
                Toast.makeText(
                    this,
                    "Unable to read image",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            // Decode image
            val originalBitmap = BitmapFactory.decodeStream(inputStream)

            inputStream.close()

            if (originalBitmap == null) {
                Toast.makeText(
                    this,
                    "Unable to decode image",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            Log.d(
                "FOOD_DEBUG",
                "Original image size: ${originalBitmap.width}x${originalBitmap.height}"
            )

            // ----------------------------------------
            // RESIZE IMAGE
            // ----------------------------------------

            val maxSize = 800

            val resizedBitmap: Bitmap

            if (
                originalBitmap.width > maxSize ||
                originalBitmap.height > maxSize
            ) {

                val ratio = minOf(
                    maxSize.toFloat() / originalBitmap.width,
                    maxSize.toFloat() / originalBitmap.height
                )

                val newWidth =
                    (originalBitmap.width * ratio).toInt()

                val newHeight =
                    (originalBitmap.height * ratio).toInt()

                resizedBitmap = Bitmap.createScaledBitmap(
                    originalBitmap,
                    newWidth,
                    newHeight,
                    true
                )

            } else {

                resizedBitmap = originalBitmap
            }

            Log.d(
                "FOOD_DEBUG",
                "Compressed image size: ${resizedBitmap.width}x${resizedBitmap.height}"
            )

// ----------------------------------------
// COMPRESS TO JPEG
// ----------------------------------------

            val outputStream = ByteArrayOutputStream()

            resizedBitmap.compress(
                Bitmap.CompressFormat.JPEG, 70,
                outputStream
            )

            val imageBytes = outputStream.toByteArray()

            outputStream.close()

// ----------------------------------------
// CHECK IMAGE SIZE
// ----------------------------------------

            val maxUploadSize = 8 * 1024 * 1024 // 8 MB

            if (imageBytes.size > maxUploadSize) {

                Log.e(
                    "FOOD_DEBUG",
                    "Image too large: ${imageBytes.size / 1024} KB"
                )

                Toast.makeText(
                    this,
                    "Image is too large. Please choose another image.",
                    Toast.LENGTH_LONG
                ).show()

                // Recycle bitmaps
                if (resizedBitmap != originalBitmap) {
                    resizedBitmap.recycle()
                }

                originalBitmap.recycle()

                return
            }

// ----------------------------------------
// IMAGE IS READY FOR UPLOAD
// ----------------------------------------

            Log.d(
                "FOOD_DEBUG",
                "Final image size: ${imageBytes.size / 1024} KB"
            )

// Recycle bitmaps
            if (resizedBitmap != originalBitmap) {
                resizedBitmap.recycle()
            }

            originalBitmap.recycle()

// ----------------------------------------
// NOW UPLOAD imageBytes
// ----------------------------------------

            // ----------------------------------------
            // CREATE REQUEST BODY
            // ----------------------------------------

            val requestBody =
                imageBytes.toRequestBody(
                    "image/jpeg".toMediaTypeOrNull()
                )

            val body =
                MultipartBody.Part.createFormData(
                    "file",
                    "food_${foodId}.jpg",
                    requestBody
                )

            Toast.makeText(
                this,
                "Uploading image...",
                Toast.LENGTH_SHORT
            ).show()

            // ----------------------------------------
            // UPLOAD
            // ----------------------------------------

            ApiClient
                .getApi(this)
                .uploadImage(body)
                .enqueue(
                    object : Callback<ImageResponse> {

                        override fun onResponse(
                            call: Call<ImageResponse>,
                            response: Response<ImageResponse>
                        ) {

                            Log.d(
                                "FOOD_DEBUG",
                                "IMAGE RESPONSE CODE: ${response.code()}"
                            )

                            if (!response.isSuccessful) {

                                val errorBody =
                                    response.errorBody()?.string()

                                Log.e(
                                    "FOOD_DEBUG",
                                    "IMAGE UPLOAD FAILED: $errorBody"
                                )

                                Toast.makeText(
                                    this@AdminFoodActivity,
                                    "Image upload failed (${response.code()})",
                                    Toast.LENGTH_LONG
                                ).show()

                                return
                            }

                            val image =
                                response.body()

                            if (image == null) {

                                Log.e(
                                    "FOOD_DEBUG",
                                    "Image response body is null"
                                )

                                Toast.makeText(
                                    this@AdminFoodActivity,
                                    "Image upload returned no data",
                                    Toast.LENGTH_LONG
                                ).show()

                                return
                            }

                            Log.d(
                                "FOOD_DEBUG",
                                "IMAGE CREATED: ${image.id}"
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Image uploaded. Assigning...",
                                Toast.LENGTH_SHORT
                            ).show()

                            // ----------------------------------------
                            // ASSIGN IMAGE TO FOOD
                            // ----------------------------------------

                            assignFoodImage(
                                foodId,
                                image.id
                            )
                        }

                        override fun onFailure(
                            call: Call<ImageResponse>,
                            t: Throwable
                        ) {

                            Log.e(
                                "FOOD_DEBUG",
                                "IMAGE UPLOAD ERROR",
                                t
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Image upload error: ${t.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )

        } catch (e: Exception) {

            Log.e(
                "FOOD_DEBUG",
                "IMAGE PROCESSING ERROR",
                e
            )

            Toast.makeText(
                this,
                "Image processing failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ========================================
    // ASSIGN IMAGE TO FOOD
    // ========================================

    private fun assignFoodImage(
        foodId: Int,
        imageId: Int
    ) {

        ApiClient
            .getApi(this)
            .assignFoodImage(
                foodId,
                imageId
            )
            .enqueue(
                object : Callback<Food> {

                    override fun onResponse(
                        call: Call<Food>,
                        response: Response<Food>
                    ) {

                        if (response.isSuccessful) {

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Food and image added successfully",
                                Toast.LENGTH_SHORT
                            ).show()

                            selectedImageUri = null

                            foodImageView = null

                            loadFoods()

                        } else {

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Image uploaded but assignment failed (${response.code()})",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<Food>,
                        t: Throwable
                    ) {

                        Toast.makeText(
                            this@AdminFoodActivity,
                            "Image assignment error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    // ========================================
    // ADD FOOD DIALOG
    // ========================================

    private fun showAddFoodDialog() {

        // Reset previous image
        selectedImageUri = null
        foodImageView = null

        val dialogView =
            layoutInflater.inflate(
                R.layout.dialog_admin_food,
                null
            )

        // ========================================
        // FOOD FIELDS
        // ========================================

        val etName =
            dialogView.findViewById<EditText>(
                R.id.etFoodName
            )

        val etDescription =
            dialogView.findViewById<EditText>(
                R.id.etFoodDescription
            )

        val etPrice =
            dialogView.findViewById<EditText>(
                R.id.etFoodPrice
            )

        // ========================================
        // CATEGORY
        // ========================================

        val spinnerCategory =
            dialogView.findViewById<Spinner>(
                R.id.spinnerFoodCategory
            )

        val categoryAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerCategory.adapter = categoryAdapter

        // ========================================
        // FOOD IMAGE PREVIEW
        // ========================================

        val ivFoodImage =
            dialogView.findViewById<ImageView>(
                R.id.ivFoodImage
            )

        foodImageView = ivFoodImage

        // ========================================
        // CHOOSE IMAGE
        // ========================================

        val btnChooseImage =
            dialogView.findViewById<Button>(
                R.id.btnChooseImage
            )

        btnChooseImage.setOnClickListener {
            chooseImage()
        }

        // ========================================
        // DIALOG
        // ========================================

        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Add Food")
                .setView(dialogView)
                .setNegativeButton(
                    "Cancel",
                    null
                )
                .setPositiveButton(
                    "Add",
                    null
                )
                .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val name =
                    etName.text
                        .toString()
                        .trim()

                val description =
                    etDescription.text
                        .toString()
                        .trim()

                val price =
                    etPrice.text
                        .toString()
                        .toDoubleOrNull()

                // -----------------------------
                // Validate name
                // -----------------------------

                if (name.isEmpty()) {

                    etName.error =
                        "Enter food name"

                    etName.requestFocus()

                    return@setOnClickListener
                }

                // -----------------------------
                // Validate price
                // -----------------------------

                if (price == null || price < 0) {

                    etPrice.error =
                        "Enter a valid price"

                    etPrice.requestFocus()

                    return@setOnClickListener
                }

                // -----------------------------
                // Get selected category
                // -----------------------------

                val selectedCategory =
                    spinnerCategory.selectedItem.toString()

                // -----------------------------
                // Create Food object
                // -----------------------------

                val food = Food(
                    id = 0,
                    name = name,
                    description =
                        if (description.isEmpty())
                            null
                        else
                            description,
                    price = price,
                    category = selectedCategory,
                    available = true
                )

                // -----------------------------
                // Send food to backend
                // -----------------------------

                createFood(
                    food,
                    dialog
                )
            }
        }

        dialog.show()
    }

    // ========================================
    // CREATE FOOD
    // ========================================

    private fun createFood(
        food: Food,
        dialog: AlertDialog
    ) {

        Log.d("FOOD_DEBUG", "================================")
        Log.d("FOOD_DEBUG", "CREATE FOOD START")
        Log.d("FOOD_DEBUG", "Restaurant ID: $restaurantId")
        Log.d("FOOD_DEBUG", "Food name: ${food.name}")
        Log.d("FOOD_DEBUG", "Food price: ${food.price}")
        Log.d("FOOD_DEBUG", "================================")

        ApiClient
            .getApi(this)
            .createFood(
                restaurantId,
                food
            )
            .enqueue(
                object : Callback<Food> {

                    override fun onResponse(
                        call: Call<Food>,
                        response: Response<Food>
                    ) {

                        Log.d(
                            "FOOD_DEBUG",
                            "CREATE FOOD HTTP CODE: ${response.code()}"
                        )

                        if (!response.isSuccessful) {

                            val errorBody =
                                response.errorBody()?.string()

                            Log.e(
                                "FOOD_DEBUG",
                                "CREATE FOOD FAILED"
                            )

                            Log.e(
                                "FOOD_DEBUG",
                                "ERROR BODY: $errorBody"
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Failed to add food (${response.code()})",
                                Toast.LENGTH_LONG
                            ).show()

                            return
                        }

                        val createdFood =
                            response.body()

                        if (createdFood == null) {

                            Log.e(
                                "FOOD_DEBUG",
                                "CREATE FOOD RESPONSE IS NULL"
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Food created but response was empty",
                                Toast.LENGTH_LONG
                            ).show()

                            return
                        }

                        Log.d(
                            "FOOD_DEBUG",
                            "CREATE FOOD SUCCESS"
                        )

                        Log.d(
                            "FOOD_DEBUG",
                            "Created Food ID: ${createdFood.id}"
                        )

                        dialog.dismiss()

                        val imageUri =
                            selectedImageUri

                        if (imageUri != null) {

                            Log.d(
                                "FOOD_DEBUG",
                                "IMAGE SELECTED"
                            )

                            Log.d(
                                "FOOD_DEBUG",
                                "IMAGE URI: $imageUri"
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Food created. Uploading image...",
                                Toast.LENGTH_SHORT
                            ).show()

                            uploadFoodImage(
                                createdFood.id,
                                imageUri
                            )

                        } else {

                            Log.d(
                                "FOOD_DEBUG",
                                "NO IMAGE SELECTED"
                            )

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Food added successfully",
                                Toast.LENGTH_SHORT
                            ).show()

                            loadFoods()
                        }
                    }

                    override fun onFailure(
                        call: Call<Food>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FOOD_DEBUG",
                            "================================"
                        )

                        Log.e(
                            "FOOD_DEBUG",
                            "CREATE FOOD CONNECTION ERROR"
                        )

                        Log.e(
                            "FOOD_DEBUG",
                            "ERROR TYPE: ${t.javaClass.name}"
                        )

                        Log.e(
                            "FOOD_DEBUG",
                            "ERROR MESSAGE: ${t.message}"
                        )

                        Log.e(
                            "FOOD_DEBUG",
                            "FULL ERROR:",
                            t
                        )

                        Log.e(
                            "FOOD_DEBUG",
                            "================================"
                        )

                        Toast.makeText(
                            this@AdminFoodActivity,
                            "Create food error: ${t.javaClass.simpleName}: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    // ========================================
    // EDIT FOOD
    // ========================================

    private fun showEditFoodDialog(
        food: Food
    ) {

        val dialogView =
            layoutInflater.inflate(
                R.layout.dialog_admin_food,
                null
            )

        // ========================================
        // FOOD FIELDS
        // ========================================

        val etName =
            dialogView.findViewById<EditText>(
                R.id.etFoodName
            )

        val etDescription =
            dialogView.findViewById<EditText>(
                R.id.etFoodDescription
            )

        val etPrice =
            dialogView.findViewById<EditText>(
                R.id.etFoodPrice
            )

        // ========================================
        // CATEGORY
        // ========================================

        val spinnerCategory =
            dialogView.findViewById<Spinner>(
                R.id.spinnerFoodCategory
            )

        val categoryAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinnerCategory.adapter = categoryAdapter

        // ========================================
        // PUT EXISTING FOOD DATA
        // ========================================

        etName.setText(
            food.name
        )

        etDescription.setText(
            food.description ?: ""
        )

        etPrice.setText(
            food.price.toString()
        )

        // ========================================
        // SELECT EXISTING CATEGORY
        // ========================================

        val selectedCategoryIndex =
            categories.indexOf(food.category)

        if (selectedCategoryIndex >= 0) {
            spinnerCategory.setSelection(
                selectedCategoryIndex
            )
        }

        // ========================================
        // DIALOG
        // ========================================

        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Edit Food")
                .setView(dialogView)
                .setNegativeButton(
                    "Cancel",
                    null
                )
                .setPositiveButton(
                    "Save",
                    null
                )
                .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val name =
                    etName.text
                        .toString()
                        .trim()

                val description =
                    etDescription.text
                        .toString()
                        .trim()

                val price =
                    etPrice.text
                        .toString()
                        .toDoubleOrNull()

                // -----------------------------
                // Validate name
                // -----------------------------

                if (name.isEmpty()) {

                    etName.error =
                        "Enter food name"

                    etName.requestFocus()

                    return@setOnClickListener
                }

                // -----------------------------
                // Validate price
                // -----------------------------

                if (price == null || price < 0) {

                    etPrice.error =
                        "Enter a valid price"

                    etPrice.requestFocus()

                    return@setOnClickListener
                }

                // -----------------------------
                // Get selected category
                // -----------------------------

                val selectedCategory =
                    spinnerCategory.selectedItem.toString()

                // -----------------------------
                // Create updated Food
                // -----------------------------

                val updatedFood = Food(
                    id = food.id,
                    name = name,
                    description =
                        if (description.isEmpty())
                            null
                        else
                            description,
                    price = price,
                    category = selectedCategory,
                    available = food.available
                )

                // -----------------------------
                // Update backend
                // -----------------------------

                updateFood(
                    updatedFood,
                    dialog
                )
            }
        }

        dialog.show()
    }

    // ========================================
    // UPDATE FOOD
    // ========================================

    private fun updateFood(
        food: Food,
        dialog: AlertDialog
    ) {

        ApiClient
            .getApi(this)
            .updateFood(
                food.id,
                food
            )
            .enqueue(
                object : Callback<Food> {

                    override fun onResponse(
                        call: Call<Food>,
                        response: Response<Food>
                    ) {

                        if (response.isSuccessful) {

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Food updated",
                                Toast.LENGTH_SHORT
                            ).show()

                            dialog.dismiss()

                            loadFoods()

                        } else {

                            Toast.makeText(
                                this@AdminFoodActivity,
                                "Failed to update food (${response.code()})",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<Food>,
                        t: Throwable
                    ) {

                        Toast.makeText(
                            this@AdminFoodActivity,
                            "Connection error: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    // ========================================
    // DELETE FOOD
    // ========================================

    private fun deleteFood(
        food: Food
    ) {

        AlertDialog.Builder(this)
            .setTitle("Delete Food")
            .setMessage(
                "Are you sure you want to delete ${food.name}?"
            )
            .setNegativeButton(
                "Cancel",
                null
            )
            .setPositiveButton(
                "Delete"
            ) { _, _ ->

                ApiClient
                    .getApi(this)
                    .deleteFood(food.id)
                    .enqueue(
                        object : Callback<Void> {

                            override fun onResponse(
                                call: Call<Void>,
                                response: Response<Void>
                            ) {

                                if (response.isSuccessful) {

                                    Toast.makeText(
                                        this@AdminFoodActivity,
                                        "Food deleted",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    loadFoods()

                                } else {

                                    Toast.makeText(
                                        this@AdminFoodActivity,
                                        "Failed to delete food (${response.code()})",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }

                            override fun onFailure(
                                call: Call<Void>,
                                t: Throwable
                            ) {

                                Toast.makeText(
                                    this@AdminFoodActivity,
                                    "Connection error: ${t.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
            }
            .show()
    }

    // ========================================
    // CHOOSE IMAGE
    // ========================================

    private fun chooseImage() {

        val intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {

                type = "image/*"

                addCategory(
                    Intent.CATEGORY_OPENABLE
                )
            }

        startActivityForResult(
            intent,
            100
        )
    }
}