package com.example.foodease

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.foodease.api.AdminResponse
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Image
import com.example.foodease.api.ImageResponse
import com.example.foodease.api.Restaurant
import com.example.foodease.api.RestaurantAdminResponse
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodease.api.TokenManager

class SuperAdminActivity : AppCompatActivity() {

    private var selectedImageUri: Uri? = null

    private lateinit var adminRestaurantAdapter:
            SuperAdminRestaurantAdapter
    private var restaurantImageView: ImageView? = null

    private var admins: List<AdminResponse> = emptyList()

    private lateinit var listState: ListStateView

    private fun loadRestaurants() {

        listState.showLoading()

        ApiClient.getApi(this)
            .getRestaurants()
            .enqueue(
                object : Callback<List<Restaurant>> {

                    override fun onResponse(
                        call: Call<List<Restaurant>>,
                        response: Response<List<Restaurant>>
                    ) {

                        if (response.isSuccessful) {

                            val restaurants =
                                response.body()
                                    ?: emptyList()

                            adminRestaurantAdapter
                                .updateRestaurants(
                                    restaurants
                                )

                            listState.showContent(
                                isEmpty = restaurants.isEmpty()
                            )

                        } else {

                            listState.showError(
                                ListStateView.httpErrorMessage(response.code())
                            )
                        }
                    }

                    override fun onFailure(
                        call: Call<List<Restaurant>>,
                        t: Throwable
                    ) {

                        listState.showError(
                            ListStateView.connectionErrorMessage(t)
                        )
                    }
                }
            )
    }

    private val imagePickerLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val uri = result.data?.data

                if (uri != null) {

                    selectedImageUri = uri

                    restaurantImageView?.setImageURI(uri)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_super_admin)

        // ========================================
        // SUPER ADMIN PROFILE
        // ========================================

        val tvSuperAdmin =
            findViewById<TextView>(R.id.tvSuperAdmin)

        tvSuperAdmin.setOnClickListener {
            showProfileDialog()
        }

        // ========================================
        // RESTAURANT LIST
        // ========================================

        val rvAdminRestaurants =
            findViewById<RecyclerView>(
                R.id.rvAdminRestaurants
            )

        adminRestaurantAdapter =
            SuperAdminRestaurantAdapter(emptyList()) { restaurant ->
                deleteRestaurant(restaurant)
            }

        rvAdminRestaurants.layoutManager =
            LinearLayoutManager(this)

        rvAdminRestaurants.adapter =
            adminRestaurantAdapter

        listState = ListStateView(
            activity = this,
            list = rvAdminRestaurants,
            swipeRefresh = findViewById(R.id.swipeRefreshRestaurants),
            emptyIcon = "🏪",
            emptyTitle = "No restaurants yet",
            emptyMessage = "Restaurants you add will be listed here.",
            onRetry = { loadRestaurants() }
        )

        loadRestaurants()

        // ========================================
        // WINDOW INSETS
        // ========================================

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // ========================================
        // ADD RESTAURANT
        // ========================================

        val btnAddRestaurant =
            findViewById<Button>(
                R.id.btnAddRestaurant
            )

        btnAddRestaurant.setOnClickListener {
            showAddRestaurantDialog()
        }
    }


// ============================================
// SUPER ADMIN PROFILE
// ============================================

    private fun showProfileDialog() {

        val dialogView =
            LayoutInflater.from(this)
                .inflate(
                    R.layout.dialog_super_admin_profile,
                    null
                )

        val dialog =
            AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create()

        val btnLogout =
            dialogView.findViewById<Button>(
                R.id.btnLogout
            )

        val btnClose =
            dialogView.findViewById<Button>(
                R.id.btnCloseProfile
            )

        // ========================================
        // LOG OUT
        // ========================================

        btnLogout.setOnClickListener {

            // Clear authentication token
            TokenManager.clearToken(this)

            // Clear saved user information
            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )
                .edit()
                .clear()
                .apply()

            dialog.dismiss()

            // Go back to MainActivity
            val intent =
                Intent(
                    this,
                    MainActivity::class.java
                )

            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)

            finish()
        }

        // ========================================
        // CLOSE PROFILE
        // ========================================

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        // ========================================
        // SHOW DIALOG
        // ========================================

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showAddRestaurantDialog() {

        // Reset selected image for a new restaurant
        selectedImageUri = null
        restaurantImageView = null
        loadRestaurants()

        val dialogView = LayoutInflater.from(this)
            .inflate(
                R.layout.dialog_add_restaurant,
                null
            )

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        val ivRestaurantImage =
            dialogView.findViewById<ImageView>(
                R.id.ivRestaurantImage
            )

        restaurantImageView = ivRestaurantImage

        val btnChooseImage =
            dialogView.findViewById<Button>(
                R.id.btnChooseImage
            )

        val btnCancel =
            dialogView.findViewById<Button>(
                R.id.btnCancel
            )

        val btnCreateRestaurant =
            dialogView.findViewById<Button>(
                R.id.btnCreateRestaurant
            )

        val etRestaurantName =
            dialogView.findViewById<EditText>(
                R.id.etRestaurantName
            )

        val etRestaurantAddress =
            dialogView.findViewById<EditText>(
                R.id.etRestaurantAddress
            )

        val etLatitude =
            dialogView.findViewById<EditText>(
                R.id.etLatitude
            )

        val etLongitude =
            dialogView.findViewById<EditText>(
                R.id.etLongitude
            )

        val etPriceRange =
            dialogView.findViewById<EditText>(
                R.id.etPriceRange
            )

        val spinnerAdmins =
            dialogView.findViewById<Spinner>(
                R.id.spinnerAdmins
            )

        // ========================================
        // LOAD ADMINS
        // ========================================

        loadAdmins(spinnerAdmins)

        // ========================================
        // CHOOSE IMAGE
        // ========================================

        btnChooseImage.setOnClickListener {

            val intent =
                Intent(Intent.ACTION_OPEN_DOCUMENT).apply {

                    type = "image/*"

                    addCategory(
                        Intent.CATEGORY_OPENABLE
                    )
                }

            imagePickerLauncher.launch(intent)
        }

        // ========================================
        // CANCEL
        // ========================================

        btnCancel.setOnClickListener {

            selectedImageUri = null
            restaurantImageView = null

            dialog.dismiss()
        }

        // ========================================
        // CREATE RESTAURANT
        // ========================================

        btnCreateRestaurant.setOnClickListener {

            val name =
                etRestaurantName.text
                    .toString()
                    .trim()

            val address =
                etRestaurantAddress.text
                    .toString()
                    .trim()

            val latitudeText =
                etLatitude.text
                    .toString()
                    .trim()

            val longitudeText =
                etLongitude.text
                    .toString()
                    .trim()

            val priceRange =
                etPriceRange.text
                    .toString()
                    .trim()

            // ========================================
            // VALIDATION
            // ========================================

            if (name.isEmpty()) {

                etRestaurantName.error =
                    "Enter restaurant name"

                return@setOnClickListener
            }

            if (address.isEmpty()) {

                etRestaurantAddress.error =
                    "Enter address"

                return@setOnClickListener
            }

            if (latitudeText.isEmpty()) {

                etLatitude.error =
                    "Enter latitude"

                return@setOnClickListener
            }

            if (longitudeText.isEmpty()) {

                etLongitude.error =
                    "Enter longitude"

                return@setOnClickListener
            }

            if (priceRange.isEmpty()) {

                etPriceRange.error =
                    "Enter price range"

                return@setOnClickListener
            }

            val latitude =
                latitudeText.toDoubleOrNull()

            val longitude =
                longitudeText.toDoubleOrNull()

            if (latitude == null) {

                etLatitude.error =
                    "Invalid latitude"

                return@setOnClickListener
            }

            if (longitude == null) {

                etLongitude.error =
                    "Invalid longitude"

                return@setOnClickListener
            }

            if (admins.isEmpty()) {

                Toast.makeText(
                    this,
                    "No administrators available",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val selectedAdminPosition =
                spinnerAdmins.selectedItemPosition

            if (
                selectedAdminPosition < 0 ||
                selectedAdminPosition >= admins.size
            ) {

                Toast.makeText(
                    this,
                    "Please select an administrator",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val selectedAdmin =
                admins[selectedAdminPosition]

            // ========================================
            // DISABLE BUTTON
            // ========================================

            btnCreateRestaurant.isEnabled = false

            btnCreateRestaurant.text =
                "Creating..."

            // ========================================
            // UPLOAD IMAGE FIRST
            // ========================================

            val imageUri = selectedImageUri

            if (imageUri != null) {

                uploadRestaurantImage(
                    imageUri = imageUri,
                    name = name,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    priceRange = priceRange,
                    adminId = selectedAdmin.id,
                    dialog = dialog,
                    button = btnCreateRestaurant
                )

            } else {

                // No image selected
                createRestaurant(
                    name = name,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    priceRange = priceRange,
                    imageId = null,
                    adminId = selectedAdmin.id,
                    dialog = dialog,
                    button = btnCreateRestaurant
                )
            }
        }

        // ========================================
        // SHOW DIALOG
        // ========================================

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    // ============================================
    // LOAD ADMIN USERS
    // ============================================

    private fun loadAdmins(
        spinner: Spinner
    ) {

        ApiClient.getApi(this)
            .getAdmins()
            .enqueue(
                object : Callback<List<AdminResponse>> {

                    override fun onResponse(
                        call: Call<List<AdminResponse>>,
                        response: Response<List<AdminResponse>>
                    ) {

                        if (response.isSuccessful) {

                            admins =
                                response.body()
                                    ?: emptyList()

                            val usernames =
                                admins.map {
                                    it.username
                                }

                            val adapter =
                                ArrayAdapter(
                                    this@SuperAdminActivity,
                                    android.R.layout.simple_spinner_item,
                                    usernames
                                )

                            adapter.setDropDownViewResource(
                                android.R.layout.simple_spinner_dropdown_item
                            )

                            spinner.adapter = adapter

                        } else {

                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Failed to load administrators: ${response.code()}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<List<AdminResponse>>,
                        t: Throwable
                    ) {

                        Toast.makeText(
                            this@SuperAdminActivity,
                            "Failed to connect to server",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
    }

    // ============================================
    // UPLOAD RESTAURANT IMAGE
    // ============================================

    private fun uploadRestaurantImage(
        imageUri: Uri,
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
        priceRange: String,
        adminId: Int,
        dialog: AlertDialog,
        button: Button
    ) {

        try {

            val inputStream =
                contentResolver.openInputStream(imageUri)

            if (inputStream == null) {

                button.isEnabled = true
                button.text = "Create Restaurant"

                Toast.makeText(
                    this,
                    "Unable to read selected image",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            val tempFile =
                File.createTempFile(
                    "restaurant_image_",
                    ".jpg",
                    cacheDir
                )

            inputStream.use { input ->

                tempFile.outputStream().use { output ->

                    input.copyTo(output)
                }
            }

            val mimeType =
                contentResolver.getType(imageUri)
                    ?: "image/jpeg"

            val requestFile =
                tempFile.asRequestBody(
                    mimeType.toMediaTypeOrNull()
                )

            val body =
                MultipartBody.Part.createFormData(
                    "file",
                    tempFile.name,
                    requestFile
                )

            ApiClient.getApi(this)
                .uploadImage(body)
                .enqueue(
                    object : Callback<ImageResponse> {

                        override fun onResponse(
                            call: Call<ImageResponse>,
                            response: Response<ImageResponse>
                        ) {

                            if (response.isSuccessful) {

                                val image =
                                    response.body()

                                if (image != null) {

                                    createRestaurant(
                                        name = name,
                                        address = address,
                                        latitude = latitude,
                                        longitude = longitude,
                                        priceRange = priceRange,
                                        imageId = image.id,
                                        adminId = adminId,
                                        dialog = dialog,
                                        button = button
                                    )

                                } else {

                                    button.isEnabled = true
                                    button.text = "Create Restaurant"

                                    Toast.makeText(
                                        this@SuperAdminActivity,
                                        "Image upload returned no data",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }

                            } else {

                                button.isEnabled = true
                                button.text = "Create Restaurant"

                                Toast.makeText(
                                    this@SuperAdminActivity,
                                    "Image upload failed: ${response.code()}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        override fun onFailure(
                            call: Call<ImageResponse>,
                            t: Throwable
                        ) {

                            button.isEnabled = true
                            button.text = "Create Restaurant"

                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Image upload failed: ${t.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )

        } catch (e: Exception) {

            button.isEnabled = true
            button.text = "Create Restaurant"

            Toast.makeText(
                this,
                "Image error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ============================================
    // CREATE RESTAURANT
    // ============================================

    private fun createRestaurant(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
        priceRange: String,
        imageId: Int?,
        adminId: Int,
        dialog: AlertDialog,
        button: Button
    ) {

        /*
         * IMPORTANT:
         *
         * Your Restaurant model currently has no constructor
         * field for Image unless you already added:
         *
         * val image: Image? = null
         *
         * We use that field here.
         */

        val restaurant = Restaurant(
            id = null,
            name = name,
            address = address,
            rating = 0.0,
            reviewCount = 0,
            priceRange = priceRange,
            latitude = latitude,
            longitude = longitude,
            image = imageId?.let {
                Image(
                    id = it,
                    name = null,
                    type = null
                )
            }
        )

        ApiClient.getApi(this)
            .createRestaurant(restaurant)
            .enqueue(
                object : Callback<Restaurant> {

                    override fun onResponse(
                        call: Call<Restaurant>,
                        response: Response<Restaurant>
                    ) {

                        if (response.isSuccessful) {

                            val createdRestaurant =
                                response.body()

                            if (createdRestaurant == null) {

                                button.isEnabled = true
                                button.text = "Create Restaurant"

                                Toast.makeText(
                                    this@SuperAdminActivity,
                                    "Restaurant created but no response received",
                                    Toast.LENGTH_SHORT
                                ).show()

                                return
                            }

                            assignAdmin(
                                restaurantId = createdRestaurant.id!!,
                                adminId = adminId,
                                dialog = dialog,
                                button = button
                            )

                        } else {

                            button.isEnabled = true
                            button.text = "Create Restaurant"

                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Restaurant creation failed: ${response.code()}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<Restaurant>,
                        t: Throwable
                    ) {

                        button.isEnabled = true
                        button.text = "Create Restaurant"

                        Toast.makeText(
                            this@SuperAdminActivity,
                            "Restaurant creation failed: ${t.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    // ============================================
    // ASSIGN ADMIN
    // ============================================

    private fun assignAdmin(
        restaurantId: Int,
        adminId: Int,
        dialog: AlertDialog,
        button: Button
    ) {

        ApiClient.getApi(this)
            .assignRestaurantAdmin(
                restaurantId = restaurantId,
                adminId = adminId
            )
            .enqueue(
                object : Callback<RestaurantAdminResponse> {

                    override fun onResponse(
                        call: Call<RestaurantAdminResponse>,
                        response: Response<RestaurantAdminResponse>
                    ) {

                        button.isEnabled = true
                        button.text = "Create Restaurant"

                        if (response.isSuccessful) {

                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Restaurant created successfully",
                                Toast.LENGTH_LONG
                            ).show()

                            selectedImageUri = null
                            restaurantImageView = null

                            dialog.dismiss()

                        } else {

                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Restaurant created, but admin assignment failed: ${response.code()}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onFailure(
                        call: Call<RestaurantAdminResponse>,
                        t: Throwable
                    ) {

                        button.isEnabled = true
                        button.text = "Create Restaurant"

                        Toast.makeText(
                            this@SuperAdminActivity,
                            "Restaurant created, but admin assignment failed",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
    }

    private fun deleteRestaurant(restaurant: Restaurant) {

        AlertDialog.Builder(this)
            .setTitle("Delete Restaurant")
            .setMessage("Are you sure you want to delete ${restaurant.name}?")
            .setPositiveButton("Delete") { _, _ ->

                ApiClient.getApi(this)
                    .deleteRestaurant(restaurant.id!!)
                    .enqueue(object : Callback<Void> {

                        override fun onResponse(
                            call: Call<Void>,
                            response: Response<Void>
                        ) {
                            if (response.isSuccessful) {

                                Toast.makeText(
                                    this@SuperAdminActivity,
                                    "Restaurant deleted",
                                    Toast.LENGTH_SHORT
                                ).show()

                                loadRestaurants()

                            } else {

                                Toast.makeText(
                                    this@SuperAdminActivity,
                                    "Failed to delete restaurant",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        override fun onFailure(
                            call: Call<Void>,
                            t: Throwable
                        ) {
                            Toast.makeText(
                                this@SuperAdminActivity,
                                "Error: ${t.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}