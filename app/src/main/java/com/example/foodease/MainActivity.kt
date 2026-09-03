package com.example.foodease

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.foodease.api.ApiClient
import com.example.foodease.api.Restaurant
import com.example.foodease.api.TokenManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import android.graphics.Color
import com.example.foodease.api.OsrmRouteResponse
import com.example.foodease.api.RoutingApiClient
import com.google.android.material.button.MaterialButton
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.sources.GeoJsonSource



class MainActivity : AppCompatActivity() {

    // =========================================================
    // USER LOCATION
    // =========================================================

    private lateinit var userLocationPulse: View
    private lateinit var userLocationRing: View
    private lateinit var locationManager: LocationManager

    private var userLatitude: Double? = null
    private var userLongitude: Double? = null

    private val LOCATION_PERMISSION_REQUEST = 1001

    // =========================================================
    // RESTAURANT LIST
    // =========================================================

    private lateinit var recyclerRestaurants: RecyclerView
    private lateinit var restaurantAdapter: RestaurantAdapter

    // =========================================================
    // MAP
    // =========================================================

    private lateinit var mapView: MapView
    private var mapLibreMap: MapLibreMap? = null
    private var walkingRouteSource: GeoJsonSource? = null
    private var walkingRouteLayer: LineLayer? = null

    // =========================================================
    // RESTAURANT PROXIMITY
    // =========================================================

    private val nearbyRestaurantIndicators =
        HashMap<Restaurant, View>()

    private val markerRestaurants =
        HashMap<Marker, Restaurant>()

    // 100 KM
    private fun getRestaurantProximityMeters(): Float {

        val sharedPreferences =
            getSharedPreferences(
                "FoodEasePrefs",
                MODE_PRIVATE
            )

        val radiusKm =
            sharedPreferences.getFloat(
                "proximity_radius_km",
                10f
            )

        return radiusKm * 1000f
    }

    // =========================================================
    // SELECTED RESTAURANT
    // =========================================================

    private var selectedRestaurant: Restaurant? = null

    // =========================================================
    // PREVIEW CARD
    // =========================================================

    private lateinit var restaurantPreviewCard: View
    private lateinit var ivPreviewRestaurantImage: ImageView
    private lateinit var tvPreviewRestaurantName: TextView
    private lateinit var tvPreviewRestaurantAddress: TextView
    private lateinit var tvPreviewRestaurantRating: TextView
    private lateinit var btnWalkThere: Button

    // =========================================================
    // USER LOCATION CAMERA
    // =========================================================

    private var hasCenteredOnUser = false

    // =========================================================
    // USER DOT ANIMATION
    // =========================================================

    private var userPulseAnimationStarted = false


    // =========================================================
    // ON CREATE
    // =========================================================

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContentView(R.layout.activity_main)


        // =====================================================
        // USER LOCATION VIEWS
        // =====================================================

        userLocationPulse =
            findViewById(R.id.userLocationPulse)

        userLocationRing =
            findViewById(R.id.userLocationRing)

        userLocationPulse.visibility = View.VISIBLE
        userLocationRing.visibility = View.VISIBLE


        locationManager =
            getSystemService(
                LOCATION_SERVICE
            ) as LocationManager


        requestUserLocation()


        // =====================================================
        // BOTTOM SHEET
        // =====================================================

        val restaurantBottomSheet =
            findViewById<View>(
                R.id.restaurantBottomSheet
            )

        val bottomSheetBehavior =
            BottomSheetBehavior.from(
                restaurantBottomSheet
            )

        bottomSheetBehavior.peekHeight = 260

        bottomSheetBehavior.state =
            BottomSheetBehavior.STATE_COLLAPSED

        bottomSheetBehavior.isHideable = false


        // =====================================================
        // RESTAURANT PREVIEW CARD
        // =====================================================

        restaurantPreviewCard =
            findViewById(
                R.id.restaurantPreviewCard
            )

        ivPreviewRestaurantImage =
            findViewById(
                R.id.ivPreviewRestaurantImage
            )

        tvPreviewRestaurantName =
            findViewById(
                R.id.tvPreviewRestaurantName
            )

        tvPreviewRestaurantAddress =
            findViewById(
                R.id.tvPreviewRestaurantAddress
            )

        tvPreviewRestaurantRating =
            findViewById(
                R.id.tvPreviewRestaurantRating
            )

        btnWalkThere =
            findViewById(
                R.id.btnWalkThere
            )

        btnWalkThere.setOnClickListener {

            val restaurant =
                selectedRestaurant

            if (restaurant != null) {

                drawWalkingRoute(
                    restaurant
                )
            }
        }


        restaurantPreviewCard.visibility =
            View.GONE


        // =====================================================
        // PREVIEW CARD CLICK
        // =====================================================

        restaurantPreviewCard.setOnClickListener {

            val restaurant =
                selectedRestaurant

            if (restaurant != null) {

                openRestaurant(
                    restaurant
                )
            }
        }


        // =====================================================
        // NAVIGATION BAR
        // =====================================================

        val tvLogin =
            findViewById<TextView>(
                R.id.tvLogin
            )

        val btnSignup =
            findViewById<Button>(
                R.id.btnSignup
            )

        val userProfile =
            findViewById<LinearLayout>(
                R.id.userProfile
            )


        userProfile.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )
        }


        val btnMyOrders =
            findViewById<Button>(
                R.id.btnMyOrders
            )


        btnMyOrders.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    MyOrdersActivity::class.java
                )
            )
        }


        tvLogin.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    LoginActivity::class.java
                )
            )
        }


        btnSignup.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    RegisterActivity::class.java
                )
            )
        }


        updateNavbar()


        // =====================================================
        // SYSTEM INSETS
        // =====================================================

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars =
                insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }


        // =====================================================
        // RESTAURANT RECYCLER VIEW
        // =====================================================

        recyclerRestaurants =
            findViewById(
                R.id.recyclerRestaurants
            )


        restaurantAdapter =
            RestaurantAdapter(
                emptyList()
            ) { restaurant ->

                openRestaurant(
                    restaurant
                )
            }


        recyclerRestaurants.layoutManager =
            LinearLayoutManager(this)

        recyclerRestaurants.adapter =
            restaurantAdapter


        // =====================================================
        // MAPLIBRE
        // =====================================================

        mapView =
            findViewById(
                R.id.mapView
            )


        mapView.onCreate(
            savedInstanceState
        )


        mapView.getMapAsync { map ->

            mapLibreMap = map


            // =================================================
            // CAMERA MOVING
            // =================================================

            map.addOnCameraMoveListener {

                updateUserLocationMarkerFromCurrentLocation()

                updateRestaurantProximityPositions()

                updatePreviewPosition()
            }


            // =================================================
            // CAMERA IDLE
            // =================================================

            map.addOnCameraIdleListener {

                updateUserLocationMarkerFromCurrentLocation()

                updateRestaurantProximityPositions()

                updatePreviewPosition()
            }


            // =================================================
            // MAP STYLE
            // =================================================

            map.setStyle(
                Style.Builder()
                    .fromUri(
                        "https://tiles.openfreemap.org/styles/liberty"
                    )
            ) {

                val penang =
                    LatLng(
                        5.4141,
                        100.3288
                    )


                map.cameraPosition =
                    CameraPosition.Builder()
                        .target(penang)
                        .zoom(12.0)
                        .build()


                Log.d(
                    "FoodEaseMap",
                    "MAPLIBRE READY"
                )


                // =================================================
                // MARKER CLICK
                // =================================================

                map.setOnMarkerClickListener { marker ->

                    val restaurant =
                        markerRestaurants[marker]


                    if (restaurant != null) {

                        showRestaurantPreview(
                            restaurant
                        )
                    }


                    true
                }


                // =================================================
                // MAP CLICK
                // =================================================

                map.addOnMapClickListener {

                    selectedRestaurant = null

                    restaurantPreviewCard.visibility =
                        View.GONE

                    false
                }


                // =================================================
                // LOAD RESTAURANTS
                // =================================================

                getRestaurants()
            }
        }
    }


    // =========================================================
    // LOCATION PERMISSION
    // =========================================================

    private fun requestUserLocation() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION_REQUEST
            )

            return
        }


        startUserLocationTracking()
    }


    // =========================================================
    // START LOCATION TRACKING
    // =========================================================

    private fun startUserLocationTracking() {

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }


        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            2000L,
            5f,
            userLocationListener
        )


        locationManager.requestLocationUpdates(
            LocationManager.NETWORK_PROVIDER,
            2000L,
            5f,
            userLocationListener
        )
    }


    // =========================================================
    // LOCATION LISTENER
    // =========================================================

    private val userLocationListener =
        object : LocationListener {

            override fun onLocationChanged(
                location: Location
            ) {

                userLatitude =
                    location.latitude

                userLongitude =
                    location.longitude


                Log.d(
                    "FoodEaseLocation",
                    "User location: " +
                            "${location.latitude}, " +
                            "${location.longitude}"
                )


                updateUserLocationMarker(
                    location.latitude,
                    location.longitude
                )


                checkNearbyRestaurants(
                    location.latitude,
                    location.longitude
                )
            }


            override fun onProviderEnabled(
                provider: String
            ) {
            }


            override fun onProviderDisabled(
                provider: String
            ) {
            }
        }


    // =========================================================
    // UPDATE USER LOCATION
    // =========================================================

    private fun updateUserLocationMarker(
        latitude: Double,
        longitude: Double
    ) {

        val map = mapLibreMap ?: return

        val userPosition =
            LatLng(
                latitude,
                longitude
            )

        val screenPoint =
            map.projection.toScreenLocation(
                userPosition
            )

        userLocationPulse.post {

            // Get MapView position on screen
            val mapLocation =
                IntArray(2)

            mapView.getLocationOnScreen(
                mapLocation
            )

            // Get main layout position on screen
            val mainLocation =
                IntArray(2)

            findViewById<View>(R.id.main)
                .getLocationOnScreen(
                    mainLocation
                )

            // Convert MapLibre screen coordinates
            // into coordinates relative to main
            val x =
                mapLocation[0] +
                        screenPoint.x -
                        mainLocation[0] -
                        userLocationPulse.width / 2f

            val y =
                mapLocation[1] +
                        screenPoint.y -
                        mainLocation[1] -
                        userLocationPulse.height / 2f

            userLocationPulse.x = x
            userLocationPulse.y = y

            // Make sure it is visible
            userLocationPulse.visibility =
                View.VISIBLE

            userLocationRing.visibility =
                View.VISIBLE
        }

        // Center on user ONLY once
        if (!hasCenteredOnUser) {

            hasCenteredOnUser = true

            map.cameraPosition =
                CameraPosition.Builder()
                    .target(userPosition)
                    .zoom(14.0)
                    .build()
        }
    }


    // =========================================================
    // UPDATE USER DOT DURING MAP MOVEMENT
    // =========================================================

    private fun updateUserLocationMarkerFromCurrentLocation() {

        val latitude =
            userLatitude
                ?: return

        val longitude =
            userLongitude
                ?: return


        updateUserLocationMarkerPositionOnly(
            latitude,
            longitude
        )
    }


    // =========================================================
    // MOVE USER DOT WITHOUT RECENTERING MAP
    // =========================================================

    private fun updateUserLocationMarkerPositionOnly(
        latitude: Double,
        longitude: Double
    ) {

        val map =
            mapLibreMap
                ?: return


        val screenPoint =
            map.projection.toScreenLocation(
                LatLng(
                    latitude,
                    longitude
                )
            )


        userLocationPulse.post {

            val mapLocation =
                IntArray(2)

            mapView.getLocationOnScreen(
                mapLocation
            )


            val mainLocation =
                IntArray(2)

            findViewById<View>(
                R.id.main
            ).getLocationOnScreen(
                mainLocation
            )


            val x =
                mapLocation[0] +
                        screenPoint.x -
                        mainLocation[0] -
                        userLocationPulse.width / 2f


            val y =
                mapLocation[1] +
                        screenPoint.y -
                        mainLocation[1] -
                        userLocationPulse.height / 2f


            userLocationPulse.x =
                x

            userLocationPulse.y =
                y
        }
    }


    // =========================================================
    // CHECK NEARBY RESTAURANTS
    // =========================================================

    private fun checkNearbyRestaurants(
        userLat: Double,
        userLon: Double
    ) {

        for (
        restaurant
        in restaurantAdapter.getRestaurants()
        ) {

            val distance =
                FloatArray(1)


            Location.distanceBetween(
                userLat,
                userLon,
                restaurant.latitude,
                restaurant.longitude,
                distance
            )


            val distanceMeters =
                distance[0]


            Log.d(
                "FoodEaseProximity",
                "${restaurant.name}: " +
                        "${distanceMeters.toInt()}m"
            )


            if (distanceMeters <= getRestaurantProximityMeters()) {

                Log.d(
                    "FoodEaseProximity",
                    "${restaurant.name} is nearby"
                )


                showRestaurantProximity(
                    restaurant
                )

            } else {

                Log.d(
                    "FoodEaseProximity",
                    "${restaurant.name} is not nearby"
                )


                hideRestaurantProximity(
                    restaurant
                )
            }
        }
    }


// =========================================================
// RESTAURANT PROXIMITY GLOW
// =========================================================

    private fun showRestaurantProximity(
        restaurant: Restaurant
    ) {

        val map = mapLibreMap ?: return

        // ---------------------------------------------------------
        // DON'T CREATE IT TWICE
        // ---------------------------------------------------------

        if (nearbyRestaurantIndicators.containsKey(restaurant)) {
            return
        }

        // ---------------------------------------------------------
        // FIND RESTAURANT MARKER
        // ---------------------------------------------------------

        val marker =
            markerRestaurants.entries
                .firstOrNull {
                    it.value == restaurant
                }
                ?.key

        if (marker == null) {

            Log.e(
                "FoodEaseProximity",
                "Marker not found for ${restaurant.name}"
            )

            return
        }

        // ---------------------------------------------------------
        // CREATE GLOW VIEW
        // ---------------------------------------------------------

        val indicator = View(this)

        // Small, clean halo
        val size = 64

        indicator.layoutParams =
            ViewGroup.LayoutParams(
                size,
                size
            )

        indicator.background =
            createRestaurantGlow()

        // ---------------------------------------------------------
        // ADD TO MAP VIEW
        // ---------------------------------------------------------

        mapView.addView(
            indicator,
            indicator.layoutParams
        )

        nearbyRestaurantIndicators[
            restaurant
        ] = indicator

        // ---------------------------------------------------------
        // INITIAL POSITION
        // ---------------------------------------------------------

        indicator.post {

            updateSingleRestaurantProximityPosition(
                restaurant,
                indicator
            )

            indicator.visibility = View.VISIBLE

            // Start from normal size
            indicator.scaleX = 0.75f
            indicator.scaleY = 0.75f
            indicator.alpha = 0.9f

            // -----------------------------------------------------
            // START CLEAN PULSE
            // -----------------------------------------------------

            startRestaurantGlowAnimation(
                restaurant,
                indicator
            )
        }
    }


// =========================================================
// RESTAURANT GLOW ANIMATION
// =========================================================

    private fun startRestaurantGlowAnimation(
        restaurant: Restaurant,
        indicator: View
    ) {

        if (
            !nearbyRestaurantIndicators.containsKey(
                restaurant
            )
        ) {
            return
        }

        indicator.animate()
            .scaleX(1.15f)
            .scaleY(1.15f)
            .alpha(0.25f)
            .setDuration(850)
            .withEndAction {

                if (
                    !nearbyRestaurantIndicators.containsKey(
                        restaurant
                    )
                ) {
                    return@withEndAction
                }

                indicator.animate()
                    .scaleX(0.75f)
                    .scaleY(0.75f)
                    .alpha(0.9f)
                    .setDuration(850)
                    .withEndAction {

                        startRestaurantGlowAnimation(
                            restaurant,
                            indicator
                        )
                    }
                    .start()
            }
            .start()
    }


// =========================================================
// CREATE RESTAURANT GLOW
// =========================================================

    private fun createRestaurantGlow(): GradientDrawable {

        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,

            intArrayOf(

                // Completely transparent center
                Color.argb(
                    0,
                    255,
                    0,
                    0
                ),

                // Soft red glow
                Color.argb(
                    35,
                    255,
                    0,
                    0
                )
            )
        ).apply {

            shape =
                GradientDrawable.OVAL

            // Thin red outer ring
            setStroke(
                3,
                Color.argb(
                    150,
                    255,
                    0,
                    0
                )
            )
        }
    }


// =========================================================
// POSITION ONE RESTAURANT GLOW
// =========================================================

    private fun updateSingleRestaurantProximityPosition(
        restaurant: Restaurant,
        indicator: View
    ) {

        val map =
            mapLibreMap
                ?: return

        val screenPoint =
            map.projection.toScreenLocation(
                LatLng(
                    restaurant.latitude,
                    restaurant.longitude
                )
            )

        // ---------------------------------------------------------
        // MAP POSITION ON DEVICE SCREEN
        // ---------------------------------------------------------

        val mapLocation =
            IntArray(2)

        mapView.getLocationOnScreen(
            mapLocation
        )

        // ---------------------------------------------------------
        // MAIN LAYOUT POSITION ON DEVICE SCREEN
        // ---------------------------------------------------------

        val mainLocation =
            IntArray(2)

        findViewById<View>(
            R.id.main
        ).getLocationOnScreen(
            mainLocation
        )

        // ---------------------------------------------------------
        // CONVERT MAPLIBRE COORDINATES TO MAIN COORDINATES
        // ---------------------------------------------------------

        indicator.post {

            val x =
                mapLocation[0] +
                        screenPoint.x -
                        mainLocation[0] -
                        indicator.width / 2f

            val y =
                mapLocation[1] +
                        screenPoint.y -
                        mainLocation[1] -
                        indicator.height / 2f

            indicator.x = x
            indicator.y = y
        }
    }


// =========================================================
// UPDATE ALL RESTAURANT GLOWS
// =========================================================

    private fun updateRestaurantProximityPositions() {

        val map =
            mapLibreMap
                ?: return

        if (
            nearbyRestaurantIndicators.isEmpty()
        ) {
            return
        }

        // ---------------------------------------------------------
        // MAP POSITION
        // ---------------------------------------------------------

        val mapLocation =
            IntArray(2)

        mapView.getLocationOnScreen(
            mapLocation
        )

        // ---------------------------------------------------------
        // MAIN POSITION
        // ---------------------------------------------------------

        val mainLocation =
            IntArray(2)

        findViewById<View>(
            R.id.main
        ).getLocationOnScreen(
            mainLocation
        )

        // ---------------------------------------------------------
        // MOVE EVERY GLOW
        // ---------------------------------------------------------

        for (
        (restaurant, indicator)
        in nearbyRestaurantIndicators
        ) {

            val screenPoint =
                map.projection.toScreenLocation(
                    LatLng(
                        restaurant.latitude,
                        restaurant.longitude
                    )
                )

            indicator.post {

                val x =
                    mapLocation[0] +
                            screenPoint.x -
                            mainLocation[0] -
                            indicator.width / 2f

                val y =
                    mapLocation[1] +
                            screenPoint.y -
                            mainLocation[1] -
                            indicator.height / 2f

                indicator.x = x
                indicator.y = y
            }
        }
    }


// =========================================================
// HIDE RESTAURANT GLOW
// =========================================================

    private fun hideRestaurantProximity(
        restaurant: Restaurant
    ) {

        val indicator =
            nearbyRestaurantIndicators.remove(
                restaurant
            )

        if (indicator == null) {
            return
        }

        // Stop animation
        indicator.animate().cancel()

        // Fade out smoothly
        indicator.animate()
            .alpha(0f)
            .scaleX(0.6f)
            .scaleY(0.6f)
            .setDuration(180)
            .withEndAction {

                (indicator.parent as? ViewGroup)
                    ?.removeView(
                        indicator
                    )
            }
            .start()
    }

    // =========================================================
    // PERMISSION RESULT
    // =========================================================

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )


        if (
            requestCode ==
            LOCATION_PERMISSION_REQUEST
        ) {

            if (
                grantResults.isNotEmpty() &&
                grantResults[0] ==
                PackageManager.PERMISSION_GRANTED
            ) {

                startUserLocationTracking()

            } else {

                Log.d(
                    "FoodEaseLocation",
                    "Location permission denied"
                )
            }
        }
    }


    // =========================================================
    // OPEN RESTAURANT
    // =========================================================

    private fun openRestaurant(
        restaurant: Restaurant
    ) {

        val intent =
            Intent(
                this,
                FoodActivity::class.java
            )


        intent.putExtra(
            "restaurant_id",
            restaurant.id
        )


        intent.putExtra(
            "restaurant_name",
            restaurant.name
        )


        startActivity(intent)
    }


    // =========================================================
    // GET RESTAURANTS
    // =========================================================

    private fun getRestaurants() {

        Log.d(
            "FoodEase",
            "Loading restaurants..."
        )


        ApiClient.getApi(this)
            .getRestaurants()
            .enqueue(
                object :
                    Callback<List<Restaurant>> {

                    override fun onResponse(
                        call: Call<List<Restaurant>>,
                        response: Response<List<Restaurant>>
                    ) {

                        Log.d(
                            "FoodEase",
                            "HTTP ${response.code()}"
                        )


                        if (!response.isSuccessful) {

                            Log.e(
                                "FoodEase",
                                "Restaurant request failed: " +
                                        response.code()
                            )

                            return
                        }


                        val restaurants =
                            response.body()
                                ?: emptyList()


                        Log.d(
                            "FoodEase",
                            "Restaurants received: " +
                                    restaurants.size
                        )


                        restaurantAdapter
                            .updateRestaurants(
                                restaurants
                            )


                        addRestaurantMarkers(
                            restaurants
                        )


                        // -------------------------------------------------
                        // IMPORTANT
                        // We already have user location?
                        // Check proximity immediately.
                        // -------------------------------------------------

                        val latitude =
                            userLatitude

                        val longitude =
                            userLongitude


                        if (
                            latitude != null &&
                            longitude != null
                        ) {

                            checkNearbyRestaurants(
                                latitude,
                                longitude
                            )
                        }
                    }


                    override fun onFailure(
                        call: Call<List<Restaurant>>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FoodEase",
                            "Restaurant request failed",
                            t
                        )
                    }
                }
            )
    }


    // =========================================================
    // ADD RESTAURANT MARKERS
    // =========================================================

    private fun addRestaurantMarkers(
        restaurants: List<Restaurant>
    ) {

        val map =
            mapLibreMap


        if (map == null) {

            Log.e(
                "FoodEaseMap",
                "Map is null!"
            )

            return
        }


        Log.d(
            "FoodEaseMap",
            "Adding ${restaurants.size} markers"
        )


        // -----------------------------------------------------
        // REMOVE OLD GLOW VIEWS
        // -----------------------------------------------------

        for (
        indicator
        in nearbyRestaurantIndicators.values
        ) {

            (indicator.parent as? ViewGroup)
                ?.removeView(
                    indicator
                )
        }


        nearbyRestaurantIndicators.clear()


        // -----------------------------------------------------
        // CLEAR MARKER MAPPING
        // -----------------------------------------------------

        markerRestaurants.clear()


        // -----------------------------------------------------
        // ADD MARKERS
        // -----------------------------------------------------

        for (
        restaurant
        in restaurants
        ) {

            try {

                val position =
                    LatLng(
                        restaurant.latitude,
                        restaurant.longitude
                    )


                val marker =
                    map.addMarker(
                        MarkerOptions()
                            .position(
                                position
                            )
                            .title(
                                restaurant.name
                            )
                            .snippet(
                                restaurant.address
                            )
                    )


                if (marker != null) {

                    markerRestaurants[
                        marker
                    ] = restaurant
                }


                Log.d(
                    "FoodEaseMap",
                    "Marker added: " +
                            restaurant.name
                )

            } catch (e: Exception) {

                Log.e(
                    "FoodEaseMap",
                    "Failed to add marker: " +
                            restaurant.name,
                    e
                )
            }
        }
    }


    // =========================================================
    // SHOW RESTAURANT PREVIEW
    // =========================================================

    private fun showRestaurantPreview(
        restaurant: Restaurant
    ) {

        selectedRestaurant =
            restaurant


        tvPreviewRestaurantName.text =
            restaurant.name


        tvPreviewRestaurantAddress.text =
            restaurant.address


        tvPreviewRestaurantRating.text =
            "⭐ ${restaurant.rating}"


        // =====================================================
        // IMAGE
        // =====================================================

        val imageId =
            restaurant.image?.id


        if (imageId != null) {

            val imageUrl =
                "${ApiClient.BASE_URL}" +
                        "images/$imageId/data"


            ivPreviewRestaurantImage.load(
                imageUrl
            ) {

                placeholder(
                    R.drawable.ic_launcher_background
                )

                error(
                    R.drawable.ic_launcher_background
                )
            }

        } else {

            ivPreviewRestaurantImage
                .setImageResource(
                    R.drawable.ic_launcher_background
                )
        }


        // =====================================================
        // SHOW CARD
        // =====================================================

        restaurantPreviewCard.visibility =
            View.VISIBLE


        // =====================================================
        // POSITION CARD
        // =====================================================

        positionPreviewNearRestaurant(
            restaurant
        )
    }


    // =========================================================
    // POSITION PREVIEW
    // =========================================================

    private fun positionPreviewNearRestaurant(
        restaurant: Restaurant
    ) {

        val map =
            mapLibreMap
                ?: return


        restaurantPreviewCard.post {

            positionPreviewCard(
                restaurant
            )
        }
    }


    // =========================================================
    // UPDATE PREVIEW POSITION
    // =========================================================

    private fun updatePreviewPosition() {

        val restaurant =
            selectedRestaurant
                ?: return


        if (
            restaurantPreviewCard.visibility !=
            View.VISIBLE
        ) {
            return
        }


        restaurantPreviewCard.post {

            positionPreviewCard(
                restaurant
            )
        }
    }


    // =========================================================
    // ACTUAL PREVIEW POSITION CALCULATION
    // =========================================================

    private fun positionPreviewCard(
        restaurant: Restaurant
    ) {

        val map =
            mapLibreMap
                ?: return


        val screenPoint =
            map.projection.toScreenLocation(
                LatLng(
                    restaurant.latitude,
                    restaurant.longitude
                )
            )


        // =====================================================
        // MAP LOCATION ON SCREEN
        // =====================================================

        val mapLocation =
            IntArray(2)

        mapView.getLocationOnScreen(
            mapLocation
        )


        // =====================================================
        // MAIN LOCATION ON SCREEN
        // =====================================================

        val mainLocation =
            IntArray(2)

        findViewById<View>(
            R.id.main
        ).getLocationOnScreen(
            mainLocation
        )


        // =====================================================
        // RESTAURANT POSITION RELATIVE TO MAIN
        // =====================================================

        val restaurantX =
            mapLocation[0] +
                    screenPoint.x -
                    mainLocation[0]


        val restaurantY =
            mapLocation[1] +
                    screenPoint.y -
                    mainLocation[1]


        // =====================================================
        // DEFAULT CARD POSITION
        // ABOVE RESTAURANT
        // =====================================================

        var x =
            restaurantX -
                    restaurantPreviewCard.width / 2f


        var y =
            restaurantY -
                    restaurantPreviewCard.height -
                    30f


        // =====================================================
        // SCREEN LIMITS
        // =====================================================

        val screenWidth =
            findViewById<View>(
                R.id.main
            ).width


        val screenHeight =
            findViewById<View>(
                R.id.main
            ).height


        val margin =
            12f


        // Keep horizontally inside screen

        if (x < margin) {

            x = margin
        }


        if (
            x +
            restaurantPreviewCard.width >
            screenWidth - margin
        ) {

            x =
                screenWidth -
                        restaurantPreviewCard.width -
                        margin
        }


        // =====================================================
        // IF TOO HIGH
        // PUT BELOW RESTAURANT
        // =====================================================

        if (y < 95f) {

            y =
                restaurantY +
                        30f
        }


        // =====================================================
        // AVOID GREEN USER DOT
        // =====================================================

        val userLat =
            userLatitude

        val userLon =
            userLongitude


        if (
            userLat != null &&
            userLon != null &&
            userLocationPulse.visibility ==
            View.VISIBLE
        ) {

            val userScreenPoint =
                map.projection.toScreenLocation(
                    LatLng(
                        userLat,
                        userLon
                    )
                )


            val userX =
                mapLocation[0] +
                        userScreenPoint.x -
                        mainLocation[0]


            val userY =
                mapLocation[1] +
                        userScreenPoint.y -
                        mainLocation[1]


            // Green dot rectangle

            val userLeft =
                userX -
                        userLocationPulse.width / 2f -
                        20f


            val userRight =
                userX +
                        userLocationPulse.width / 2f +
                        20f


            val userTop =
                userY -
                        userLocationPulse.height / 2f -
                        20f


            val userBottom =
                userY +
                        userLocationPulse.height / 2f +
                        20f


            // Preview card rectangle

            val cardLeft =
                x


            val cardRight =
                x +
                        restaurantPreviewCard.width


            val cardTop =
                y


            val cardBottom =
                y +
                        restaurantPreviewCard.height


            val overlapsUserDot =
                cardLeft < userRight &&
                        cardRight > userLeft &&
                        cardTop < userBottom &&
                        cardBottom > userTop


            if (overlapsUserDot) {

                // Try placing card underneath restaurant

                val belowY =
                    restaurantY +
                            40f


                if (
                    belowY +
                    restaurantPreviewCard.height <
                    screenHeight - 20f
                ) {

                    y =
                        belowY

                } else {

                    // Otherwise place it to the side

                    val rightX =
                        restaurantX +
                                40f


                    if (
                        rightX +
                        restaurantPreviewCard.width <
                        screenWidth - 20f
                    ) {

                        x =
                            rightX

                    } else {

                        x =
                            restaurantX -
                                    restaurantPreviewCard.width -
                                    40f
                    }
                }
            }
        }


        // =====================================================
        // APPLY
        // =====================================================

        restaurantPreviewCard.translationX =
            x


        restaurantPreviewCard.translationY =
            y
    }


    // =========================================================
    // NAVBAR
    // =========================================================

    private fun updateNavbar() {

        val tvFoodEaseLeft =
            findViewById<TextView>(
                R.id.tvFoodEaseLeft
            )


        val tvFoodEaseCenter =
            findViewById<TextView>(
                R.id.tvFoodEaseCenter
            )


        val tvUsername =
            findViewById<TextView>(
                R.id.tvUsername
            )


        val tvLogin =
            findViewById<TextView>(
                R.id.tvLogin
            )


        val btnSignup =
            findViewById<Button>(
                R.id.btnSignup
            )


        val btnMyOrders =
            findViewById<Button>(
                R.id.btnMyOrders
            )


        val userProfile =
            findViewById<LinearLayout>(
                R.id.userProfile
            )


        val token =
            TokenManager.getToken(
                this
            )


        val isLoggedIn =
            !token.isNullOrEmpty()


        if (isLoggedIn) {

            val username =
                getSharedPreferences(
                    "FoodEasePrefs",
                    MODE_PRIVATE
                ).getString(
                    "username",
                    "User"
                )


            tvUsername.text =
                username


            userProfile.visibility =
                View.VISIBLE

            tvUsername.visibility =
                View.VISIBLE

            tvFoodEaseCenter.visibility =
                View.VISIBLE

            btnMyOrders.visibility =
                View.VISIBLE


            tvFoodEaseLeft.visibility =
                View.GONE

            tvLogin.visibility =
                View.GONE

            btnSignup.visibility =
                View.GONE

        } else {

            tvFoodEaseLeft.visibility =
                View.VISIBLE

            tvLogin.visibility =
                View.VISIBLE

            btnSignup.visibility =
                View.VISIBLE


            userProfile.visibility =
                View.GONE

            tvUsername.visibility =
                View.GONE

            tvFoodEaseCenter.visibility =
                View.GONE

            btnMyOrders.visibility =
                View.GONE
        }
    }


    // =========================================================
    // MAP LIFECYCLE
    // =========================================================

    override fun onStart() {

        super.onStart()

        mapView.onStart()
    }



    override fun onResume() {

        super.onResume()

        mapView.onResume()

        val latitude = userLatitude
        val longitude = userLongitude

        if (
            latitude != null &&
            longitude != null
        ) {

            // Restore green dot
            updateUserLocationMarker(
                latitude,
                longitude
            )

            // Re-check restaurant radius
            checkNearbyRestaurants(
                latitude,
                longitude
            )

            // Restart green pulse animation
            val pulseAnimation =
                AnimationUtils.loadAnimation(
                    this,
                    R.anim.user_location_pulse
                )

            userLocationRing.startAnimation(
                pulseAnimation
            )
        }
    }


    override fun onPause() {

        userLocationRing.clearAnimation()

        mapView.onPause()

        super.onPause()
    }


    override fun onStop() {

        mapView.onStop()

        super.onStop()
    }


    override fun onDestroy() {

        for (
        indicator
        in nearbyRestaurantIndicators.values
        ) {

            indicator.animate()
                .cancel()
        }


        nearbyRestaurantIndicators.clear()


        locationManager.removeUpdates(
            userLocationListener
        )


        mapView.onDestroy()

        super.onDestroy()
    }


    override fun onLowMemory() {

        super.onLowMemory()

        mapView.onLowMemory()
    }

    private fun drawWalkingRoute(
        restaurant: Restaurant
    ) {

        val userLat =
            userLatitude

        val userLon =
            userLongitude

        if (userLat == null || userLon == null) {

            Log.e(
                "FoodEaseRoute",
                "User location not available"
            )

            return
        }

        Log.d(
            "FoodEaseRoute",
            "Walking route requested"
        )

        Log.d(
            "FoodEaseRoute",
            "From: $userLon, $userLat"
        )

        Log.d(
            "FoodEaseRoute",
            "To: ${restaurant.longitude}, ${restaurant.latitude}"
        )


        // =========================================================
        // OSRM COORDINATES
        // =========================================================

        val coordinates =
            "$userLon,$userLat;${restaurant.longitude},${restaurant.latitude}"


        // =========================================================
        // REQUEST WALKING ROUTE
        // =========================================================

        RoutingApiClient.api
            .getWalkingRoute(
                coordinates
            )
            .enqueue(
                object : Callback<OsrmRouteResponse> {

                    override fun onResponse(
                        call: Call<OsrmRouteResponse>,
                        response: Response<OsrmRouteResponse>
                    ) {

                        Log.d(
                            "FoodEaseRoute",
                            "OSRM HTTP ${response.code()}"
                        )


                        if (!response.isSuccessful) {

                            Log.e(
                                "FoodEaseRoute",
                                "Routing request failed: " +
                                        response.code()
                            )

                            return
                        }


                        val routeResponse =
                            response.body()


                        if (
                            routeResponse == null ||
                            routeResponse.routes.isEmpty()
                        ) {

                            Log.e(
                                "FoodEaseRoute",
                                "No route found"
                            )

                            return
                        }


                        if (
                            routeResponse.code !=
                            "Ok"
                        ) {

                            Log.e(
                                "FoodEaseRoute",
                                "OSRM returned: " +
                                        routeResponse.code
                            )

                            return
                        }


                        val coordinatesList =
                            routeResponse
                                .routes[0]
                                .geometry
                                .coordinates


                        Log.d(
                            "FoodEaseRoute",
                            "Route points: " +
                                    coordinatesList.size
                        )


                        drawRouteOnMap(
                            coordinatesList
                        )
                    }


                    override fun onFailure(
                        call: Call<OsrmRouteResponse>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FoodEaseRoute",
                            "Routing request failed",
                            t
                        )
                    }
                }
            )
    }

    private fun drawRouteOnMap(
        coordinates: List<List<Double>>
    ) {

        val map =
            mapLibreMap
                ?: return


        if (coordinates.isEmpty()) {
            return
        }


        // =========================================================
        // CONVERT OSRM COORDINATES TO MAPLIBRE POINTS
        // =========================================================

        val points =
            coordinates.map {

                Point.fromLngLat(
                    it[0], // longitude
                    it[1]  // latitude
                )
            }


        val lineString =
            LineString.fromLngLats(
                points
            )


        val feature =
            Feature.fromGeometry(
                lineString
            )


        // =========================================================
        // REMOVE OLD ROUTE
        // =========================================================

        walkingRouteLayer?.let {

            map.style?.removeLayer(
                it
            )
        }


        walkingRouteSource?.let {

            map.style?.removeSource(
                it
            )
        }


        // =========================================================
        // ADD NEW ROUTE SOURCE
        // =========================================================

        val source =
            GeoJsonSource(
                "walking-route-source",
                feature
            )


        walkingRouteSource =
            source


        map.style?.addSource(
            source
        )


        // =========================================================
        // ADD ROUTE LINE
        // =========================================================

        val layer =
            LineLayer(
                "walking-route-layer",
                "walking-route-source"
            )


        layer.setProperties(
            lineColor(
                Color.rgb(
                    0,
                    150,
                    255
                )
            ),

            lineWidth(
                6f
            ),

            lineOpacity(
                0.9f
            )
        )


        walkingRouteLayer =
            layer


        map.style?.addLayer(
            layer
        )


        Log.d(
            "FoodEaseRoute",
            "Walking route drawn"
        )
    }

    private fun setupPremiumFoodEaseUi() {

        val searchCard = findViewById<View>(R.id.searchCard)
        val filter = findViewById<View>(R.id.btnFilter)
        val recenter = findViewById<View>(R.id.btnRecenter)
        val locationBadge = findViewById<View>(R.id.locationBadge)

        fun press(view: View) {
            view.animate()
                .scaleX(0.96f)
                .scaleY(0.96f)
                .setDuration(70)
                .withEndAction {
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start()
                }
                .start()
        }

        searchCard.setOnClickListener {
            press(searchCard)

            // Launch your existing search screen here if you have one.
            // Example:
            // startActivity(Intent(this, SearchActivity::class.java))
        }

        filter.setOnClickListener {
            press(filter)

            // Connect this to your existing filter logic.
        }

        locationBadge.setOnClickListener {
            press(locationBadge)
            recenterOnUserLocation()
        }

        recenter.setOnClickListener {
            press(recenter)
            recenterOnUserLocation()
        }

        val chips = listOf(
            findViewById<MaterialButton>(R.id.chipAll),
            findViewById<MaterialButton>(R.id.chipBurgers),
            findViewById<MaterialButton>(R.id.chipChicken),
            findViewById<MaterialButton>(R.id.chipRice),
            findViewById<MaterialButton>(R.id.chipDrinks)
        )sdsd

        chips.forEachIndexed { index, chip ->

            chip.setOnClickListener {

                chips.forEachIndexed { i, other ->

                    if (i == index) {

                        other.backgroundTintList =
                            ColorStateList.valueOf(
                                ContextCompat.getColor(
                                    this,
                                    R.color.fe_green_800
                                )
                            )

                        other.setTextColor(
                            ContextCompat.getColor(
                                this,
                                android.R.color.white
                            )
                        )

                    } else {

                        other.backgroundTintList =
                            ColorStateList.valueOf(
                                ContextCompat.getColor(
                                    this,
                                    R.color.fe_chip
                                )
                            )

                        other.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color.fe_text_secondary
                            )
                        )
                    }
                }

                /*
                 * Connect your existing RestaurantAdapter filtering
                 * method here.
                 *
                 * Example:
                 *
                 * restaurantAdapter.filterByCategory("Burgers")
                 */
            }
        }
    }
}