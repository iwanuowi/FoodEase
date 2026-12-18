package com.example.foodease

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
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
import com.example.foodease.api.OsrmRouteResponse
import com.example.foodease.api.Restaurant
import com.example.foodease.api.RoutingApiClient
import com.example.foodease.api.TokenManager

import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource

import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText


class MainActivity : AppCompatActivity() {

    // =========================================================
    // USER LOCATION
    // =========================================================

    private lateinit var userLocationPulse: View
    private lateinit var userLocationRing: View
    private lateinit var locationManager: LocationManager

    private var userLatitude: Double? = null
    private var userLongitude: Double? = null

    private lateinit var navbar: View
    private lateinit var searchCard: View
    private lateinit var locationBadge: View
    private lateinit var restaurantBottomSheet: View
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>

    private lateinit var navigationPanel: MaterialCardView
    private lateinit var btnCancelNavigation: MaterialButton
    private lateinit var btnNavigationBack: TextView
    private lateinit var tvNavigationRestaurant: TextView
    private lateinit var tvNavigationInfo: TextView

    private val LOCATION_PERMISSION_REQUEST = 1001


    // =========================================================
    // RESTAURANTS
    // =========================================================

    private lateinit var recyclerRestaurants: RecyclerView
    private lateinit var restaurantAdapter: RestaurantAdapter

    private var allRestaurants =
        emptyList<Restaurant>()

    private lateinit var etRestaurantSearch: EditText
    private lateinit var btnClearSearch: TextView


    // =========================================================
    // MAP
    // =========================================================

    private lateinit var mapView: MapView

    private var mapLibreMap: MapLibreMap? = null

    private var walkingRouteSource: GeoJsonSource? = null
    private var walkingRouteLayer: LineLayer? = null


    // =========================================================
    // RESTAURANT MARKERS
    // =========================================================

    private val nearbyRestaurantIndicators =
        HashMap<Restaurant, View>()

    private val markerRestaurants =
        HashMap<Marker, Restaurant>()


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

    private lateinit var btnWalkThere: MaterialCardView




    // =========================================================
    // WALKING NAVIGATION
    // =========================================================

    private var isWalkingNavigation = false

    private var navigationRestaurant: Restaurant? = null

    private var navigationRouteCoordinates =
        emptyList<List<Double>>()

    private var lastNavigationBearing = 0.0

    private var lastRerouteLocation: Location? = null


    // =========================================================
    // CAMERA
    // =========================================================

    private var hasCenteredOnUser = false


    // =========================================================
    // CONSTANTS
    // =========================================================

    private val REROUTE_DISTANCE_METERS = 25f

    private val ARRIVAL_DISTANCE_METERS = 25f


    // =========================================================
    // RESTAURANT RADIUS
    // =========================================================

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
    // ON CREATE
    // =========================================================

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContentView(
            R.layout.activity_main
        )

        etRestaurantSearch = findViewById(R.id.etRestaurantSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        navbar = findViewById(R.id.navbar)
        searchCard = findViewById(R.id.searchCard)
        locationBadge = findViewById(R.id.locationBadge)
        restaurantBottomSheet = findViewById(R.id.restaurantBottomSheet)

        navigationPanel = findViewById(R.id.navigationPanel)
        btnCancelNavigation = findViewById(R.id.btnCancelNavigation)
        btnNavigationBack = findViewById(R.id.btnNavigationBack)
        tvNavigationRestaurant = findViewById(R.id.tvNavigationRestaurant)
        tvNavigationInfo = findViewById(R.id.tvNavigationInfo)

        // =====================================================
        // USER LOCATION VIEWS
        // =====================================================

        userLocationPulse =
            findViewById(
                R.id.userLocationPulse
            )

        userLocationRing =
            findViewById(
                R.id.userLocationRing
            )

        userLocationPulse.visibility =
            View.VISIBLE

        userLocationRing.visibility =
            View.VISIBLE


        // =====================================================
        // LOCATION MANAGER
        // =====================================================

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

        bottomSheetBehavior =
            BottomSheetBehavior.from(
                restaurantBottomSheet
            )

        bottomSheetBehavior.peekHeight = 260

        bottomSheetBehavior.state =
            BottomSheetBehavior.STATE_COLLAPSED

        bottomSheetBehavior.isHideable =
            false


        // =====================================================
        // LOCATION BADGE
        // =====================================================

        val locationBadge =
            findViewById<MaterialCardView>(
                R.id.locationBadge
            )

        locationBadge.setOnClickListener {

            bottomSheetBehavior.state =
                BottomSheetBehavior.STATE_EXPANDED
        }


        // =====================================================
        // RESTAURANT PREVIEW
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

        navigationPanel = findViewById(R.id.navigationPanel)
        btnCancelNavigation = findViewById(R.id.btnCancelNavigation)
        btnNavigationBack = findViewById(R.id.btnNavigationBack)
        tvNavigationRestaurant = findViewById(R.id.tvNavigationRestaurant)
        tvNavigationInfo = findViewById(R.id.tvNavigationInfo)

        btnCancelNavigation.setOnClickListener {
            finishWalkingNavigation()
        }

        btnNavigationBack.setOnClickListener {
            finishWalkingNavigation()
        }


        restaurantPreviewCard.visibility =
            View.GONE


        // =====================================================
        // WALK THERE
        // =====================================================

        btnWalkThere.setOnClickListener {

            val restaurant =
                selectedRestaurant

            if (restaurant != null) {

                startWalkingNavigation(
                    restaurant
                )
            }
        }


        // =====================================================
        // PREVIEW CARD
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

        etRestaurantSearch.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                val query = s?.toString()?.trim()?.lowercase() ?: ""

                btnClearSearch.visibility =
                    if (query.isEmpty()) View.GONE else View.VISIBLE

                // Show restaurant results when searching
                if (query.isNotEmpty()) {
                    bottomSheetBehavior.state =
                        BottomSheetBehavior.STATE_EXPANDED
                }

                filterRestaurants(query)
            }

            override fun afterTextChanged(s: Editable?) {
            }
        })

        btnClearSearch.setOnClickListener {
            etRestaurantSearch.text.clear()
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

        val btnMyOrders =
            findViewById<Button>(
                R.id.btnMyOrders
            )


        userProfile.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ProfileActivity::class.java
                )
            )
        }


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
        // RECYCLER VIEW
        // =====================================================

        recyclerRestaurants =
            findViewById(
                R.id.recyclerRestaurants
            )


        restaurantAdapter =
            RestaurantAdapter(emptyList()) { restaurant ->

                if (etRestaurantSearch.text.toString().trim().isNotEmpty()) {
                    focusRestaurantOnMap(restaurant)
                } else {
                    openRestaurant(restaurant)
                }
            }


        recyclerRestaurants.layoutManager =
            LinearLayoutManager(this)

        recyclerRestaurants.adapter =
            restaurantAdapter

        requestUserLocation()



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
            // CAMERA MOVE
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
                        "https://tiles.openfreemap.org/styles/bright"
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

                    if (!isWalkingNavigation) {

                        selectedRestaurant = null

                        restaurantPreviewCard.visibility =
                            View.GONE
                    }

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

        val fineGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED


        if (!fineGranted && !coarseGranted) {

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

        val fineGranted =
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED


        val coarseGranted =
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED


        if (!fineGranted && !coarseGranted) {
            return
        }


        try {

            if (fineGranted) {

                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    5f,
                    userLocationListener
                )
            }


            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                2000L,
                5f,
                userLocationListener
            )


            // =================================================
            // GET LAST KNOWN LOCATION
            // =================================================

            var lastLocation: Location? = null


            if (fineGranted) {

                lastLocation =
                    locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                    )
            }


            if (lastLocation == null) {

                lastLocation =
                    locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER
                    )
            }


            if (lastLocation != null) {

                userLocationListener
                    .onLocationChanged(
                        lastLocation
                    )
            }

        } catch (e: SecurityException) {

            Log.e(
                "FoodEaseLocation",
                "Location permission error",
                e
            )
        }
    }


    // =========================================================
    // LOCATION LISTENER
    // =========================================================

    private val userLocationListener =
        object : LocationListener {

            override fun onLocationChanged(
                location: Location
            ) {

                val oldLocation =
                    if (
                        userLatitude != null &&
                        userLongitude != null
                    ) {

                        Location(
                            "previous"
                        ).apply {

                            latitude =
                                userLatitude!!

                            longitude =
                                userLongitude!!
                        }

                    } else {
                        null
                    }


                userLatitude =
                    location.latitude

                userLongitude =
                    location.longitude


                if (::restaurantAdapter.isInitialized) {
                    val latitude = userLatitude
                    val longitude = userLongitude

                    if (latitude != null && longitude != null) {
                        restaurantAdapter.updateUserLocation(
                            latitude,
                            longitude
                        )
                    }
                }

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


                // =================================================
                // WALKING NAVIGATION
                // =================================================

                if (isWalkingNavigation) {

                    updateNavigationBearing(
                        location
                    )


                    checkNavigationArrival(
                        location
                    )


                    if (shouldReroute(location)) {

                        navigationRestaurant?.let {

                            drawWalkingRoute(
                                it
                            )
                        }
                    }


                    // Follow user while navigating
                    if (oldLocation != null) {

                        moveCameraDuringNavigation(
                            location
                        )
                    }
                }
            }


            override fun onProviderEnabled(
                provider: String
            ) {
                Log.d(
                    "FoodEaseLocation",
                    "Provider enabled: $provider"
                )
            }


            override fun onProviderDisabled(
                provider: String
            ) {
                Log.d(
                    "FoodEaseLocation",
                    "Provider disabled: $provider"
                )
            }
        }


    // =========================================================
    // UPDATE USER LOCATION MARKER
    // =========================================================

    private fun updateUserLocationMarker(
        latitude: Double,
        longitude: Double
    ) {

        val map =
            mapLibreMap
                ?: return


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


            userLocationRing.x =
                x

            userLocationRing.y =
                y


            userLocationPulse.visibility =
                View.VISIBLE

            userLocationRing.visibility =
                View.VISIBLE
        }


        // =====================================================
        // CENTER ON USER ONLY ONCE
        // =====================================================

        if (!hasCenteredOnUser && !isWalkingNavigation) {

            hasCenteredOnUser = true

            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(userPosition)
                        .zoom(14.0)
                        .build()
                ),
                800
            )
        }
    }


    // =========================================================
    // UPDATE USER MARKER WHILE CAMERA MOVES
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


    private fun filterRestaurants(query: String) {

        if (!::restaurantAdapter.isInitialized) {
            Log.e(
                "FoodEaseSearch",
                "Restaurant adapter is not initialized"
            )
            return
        }

        Log.d(
            "FoodEaseSearch",
            "Search query: '$query'"
        )

        Log.d(
            "FoodEaseSearch",
            "Total restaurants: ${allRestaurants.size}"
        )

        if (query.isEmpty()) {

            restaurantAdapter.updateRestaurants(
                allRestaurants
            )

            Log.d(
                "FoodEaseSearch",
                "Search cleared. Showing ${allRestaurants.size} restaurants"
            )

            return
        }

        val filteredRestaurants =
            allRestaurants.filter { restaurant ->

                val name =
                    restaurant.name
                        ?.trim()
                        ?.lowercase()
                        ?: ""

                val address =
                    restaurant.address
                        ?.trim()
                        ?.lowercase()
                        ?: ""

                name.contains(query) ||
                        address.contains(query)
            }

        restaurantAdapter.updateRestaurants(
            filteredRestaurants
        )

        Log.d(
            "FoodEaseSearch",
            "Found ${filteredRestaurants.size} restaurants"
        )

        filteredRestaurants.forEach {
            Log.d(
                "FoodEaseSearch",
                "Result: ${it.name}"
            )
        }
    }

    // =========================================================
    // MOVE USER DOT ONLY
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


            userLocationRing.x =
                x

            userLocationRing.y =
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

        if (!::restaurantAdapter.isInitialized) {
            return
        }

        val restaurants =
            restaurantAdapter.getRestaurants()


        for (restaurant in restaurants) {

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


            if (
                distanceMeters <=
                getRestaurantProximityMeters()
            ) {

                showRestaurantProximity(
                    restaurant
                )

            } else {

                hideRestaurantProximity(
                    restaurant
                )
            }
        }
    }


    // =========================================================
    // SHOW RESTAURANT GLOW
    // =========================================================

    private fun showRestaurantProximity(
        restaurant: Restaurant
    ) {

        val map =
            mapLibreMap
                ?: return


        if (
            nearbyRestaurantIndicators
                .containsKey(restaurant)
        ) {
            return
        }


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


        val indicator =
            View(this)


        val size =
            64


        indicator.layoutParams =
            ViewGroup.LayoutParams(
                size,
                size
            )


        indicator.background =
            createRestaurantGlow()


        mapView.addView(
            indicator,
            indicator.layoutParams
        )


        nearbyRestaurantIndicators[
            restaurant
        ] = indicator


        indicator.post {

            updateSingleRestaurantProximityPosition(
                restaurant,
                indicator
            )


            indicator.visibility =
                View.VISIBLE


            indicator.scaleX =
                0.75f

            indicator.scaleY =
                0.75f

            indicator.alpha =
                0.9f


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
            nearbyRestaurantIndicators[
                restaurant
            ] != indicator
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
                    nearbyRestaurantIndicators[
                        restaurant
                    ] != indicator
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

    private fun createRestaurantGlow():
            GradientDrawable {

        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,

            intArrayOf(

                Color.argb(
                    0,
                    255,
                    0,
                    0
                ),

                Color.argb(
                    150,
                    31,
                    99,
                    58
                )
            )
        ).apply {

            shape =
                GradientDrawable.OVAL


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


        indicator.post {

            indicator.x =
                screenPoint.x -
                        indicator.width / 2f


            indicator.y =
                screenPoint.y -
                        indicator.height / 2f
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

                indicator.x =
                    screenPoint.x -
                            indicator.width / 2f


                indicator.y =
                    screenPoint.y -
                            indicator.height / 2f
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
                ?: return


        indicator.animate()
            .cancel()


        indicator.animate()
            .alpha(0f)
            .scaleX(0.6f)
            .scaleY(0.6f)
            .setDuration(180)
            .withEndAction {

                (
                        indicator.parent
                                as? ViewGroup
                        )?.removeView(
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

            val granted =
                grantResults.any {
                    it ==
                            PackageManager.PERMISSION_GRANTED
                }


            if (granted) {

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
// FOCUS MAP ON RESTAURANT
// =========================================================

    private fun focusRestaurantOnMap(restaurant: Restaurant) {

        val map = mapLibreMap ?: return

        val position = LatLng(
            restaurant.latitude,
            restaurant.longitude
        )

        selectedRestaurant = restaurant

        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(position)
                    .zoom(16.5)
                    .bearing(0.0)
                    .tilt(0.0)
                    .build()
            ),
            800
        )

        showRestaurantPreview(restaurant)

        Log.d(
            "FoodEaseSearch",
            "Focused map on: ${restaurant.name}"
        )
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


                        allRestaurants =
                            restaurants


                        restaurantAdapter
                            .updateRestaurants(
                                restaurants
                            )


                        addRestaurantMarkers(
                            restaurants
                        )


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
                ?: return


        // =====================================================
        // REMOVE OLD GLOWS
        // =====================================================

        for (
        indicator
        in nearbyRestaurantIndicators.values
        ) {

            indicator.animate()
                .cancel()


            (
                    indicator.parent
                            as? ViewGroup
                    )?.removeView(
                    indicator
                )
        }


        nearbyRestaurantIndicators.clear()


        // =====================================================
        // REMOVE OLD MARKERS
        // =====================================================

        map.clear()


        markerRestaurants.clear()


        // =====================================================
        // IMPORTANT:
        // map.clear() removes route layers too.
        //
        // Restaurants are loaded before navigation normally,
        // but if this function is called again, restore route.
        // =====================================================


        for (restaurant in restaurants) {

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

            } catch (e: Exception) {

                Log.e(
                    "FoodEaseMap",
                    "Failed to add marker: " +
                            restaurant.name,
                    e
                )
            }
        }


        // Restore route if navigation is active
        if (
            isWalkingNavigation &&
            navigationRouteCoordinates.isNotEmpty()
        ) {

            drawRouteOnMap(
                navigationRouteCoordinates
            )
        }
    }


    // =========================================================
    // SHOW RESTAURANT PREVIEW
    // =========================================================

    private fun showRestaurantPreview(
        restaurant: Restaurant
    ) {

        selectedRestaurant = restaurant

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

            ivPreviewRestaurantImage.setImageResource(
                R.drawable.ic_launcher_background
            )
        }

        // =====================================================
        // SHOW PREVIEW
        // =====================================================

        restaurantPreviewCard.visibility =
            View.VISIBLE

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
    // POSITION PREVIEW CARD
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


        val restaurantX =
            mapLocation[0] +
                    screenPoint.x -
                    mainLocation[0]


        val restaurantY =
            mapLocation[1] +
                    screenPoint.y -
                    mainLocation[1]


        var x =
            restaurantX -
                    restaurantPreviewCard.width / 2f


        var y =
            restaurantY -
                    restaurantPreviewCard.height -
                    30f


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


        // =====================================================
        // HORIZONTAL LIMITS
        // =====================================================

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
        // =====================================================

        if (y < 95f) {

            y =
                restaurantY +
                        30f
        }


        // =====================================================
        // AVOID USER DOT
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


            val displayUsername =
                if (
                    username != null &&
                    username.length > 8
                ) {

                    username.take(5) +
                            "..."

                } else {

                    username
                }


            tvUsername.text =
                displayUsername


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
    // WALKING ROUTE
    // =========================================================

    private fun drawWalkingRoute(
        restaurant: Restaurant
    ) {

        val userLat =
            userLatitude

        val userLon =
            userLongitude


        if (
            userLat == null ||
            userLon == null
        ) {

            Log.e(
                "FoodEaseRoute",
                "User location unavailable"
            )

            return
        }


        val coordinates =
            "$userLon,$userLat;" +
                    "${restaurant.longitude}," +
                    "${restaurant.latitude}"


        Log.d(
            "FoodEaseRoute",
            "Requesting walking route: $coordinates"
        )


        RoutingApiClient.api
            .getWalkingRoute(
                coordinates
            )
            .enqueue(
                object :
                    Callback<OsrmRouteResponse> {

                    override fun onResponse(
                        call: Call<OsrmRouteResponse>,
                        response: Response<OsrmRouteResponse>
                    ) {

                        if (!response.isSuccessful) {

                            Log.e(
                                "FoodEaseRoute",
                                "HTTP ${response.code()}"
                            )

                            return
                        }


                        val routeResponse =
                            response.body()


                        if (routeResponse == null) {

                            Log.e(
                                "FoodEaseRoute",
                                "Empty route response"
                            )

                            return
                        }


                        if (
                            routeResponse.code !=
                            "Ok"
                        ) {

                            Log.e(
                                "FoodEaseRoute",
                                "OSRM returned " +
                                        routeResponse.code
                            )

                            return
                        }


                        if (
                            routeResponse.routes.isEmpty()
                        ) {

                            Log.e(
                                "FoodEaseRoute",
                                "No routes found"
                            )

                            return
                        }


                        val coordinatesList =
                            routeResponse
                                .routes[0]
                                .geometry
                                .coordinates



                        if (
                            coordinatesList.isEmpty()
                        ) {

                            Log.e(
                                "FoodEaseRoute",
                                "Route has no coordinates"
                            )

                            return
                        }


                        navigationRouteCoordinates =
                            coordinatesList


                        lastRerouteLocation =
                            Location(
                                "route"
                            ).apply {

                                latitude =
                                    userLat

                                longitude =
                                    userLon
                            }


                        drawRouteOnMap(
                            coordinatesList
                        )


                        Log.d(
                            "FoodEaseRoute",
                            "Route drawn: " +
                                    coordinatesList.size +
                                    " points"
                        )
                    }


                    override fun onFailure(
                        call: Call<OsrmRouteResponse>,
                        t: Throwable
                    ) {

                        Log.e(
                            "FoodEaseRoute",
                            "Routing failed",
                            t
                        )
                    }
                }
            )
    }


    // =========================================================
    // DRAW ROUTE ON MAP
    // =========================================================

    private fun drawRouteOnMap(
        coordinates: List<List<Double>>
    ) {

        val map =
            mapLibreMap
                ?: return


        val style =
            map.style
                ?: return


        if (coordinates.isEmpty()) {
            return
        }


        val points =
            coordinates.mapNotNull {

                if (it.size < 2) {
                    null
                } else {

                    Point.fromLngLat(
                        it[0],
                        it[1]
                    )
                }
            }


        if (points.isEmpty()) {
            return
        }


        val lineString =
            LineString.fromLngLats(
                points
            )


        val feature =
            Feature.fromGeometry(
                lineString
            )


        // =====================================================
        // REMOVE OLD ROUTE
        // =====================================================

        try {

            style.removeLayer(
                "walking-route-layer"
            )

        } catch (_: Exception) {
        }


        try {

            style.removeSource(
                "walking-route-source"
            )

        } catch (_: Exception) {
        }


        walkingRouteLayer =
            null

        walkingRouteSource =
            null


        // =====================================================
        // SOURCE
        // =====================================================

        val source =
            GeoJsonSource(
                "walking-route-source",
                feature
            )


        walkingRouteSource =
            source


        style.addSource(
            source
        )


        // =====================================================
        // LAYER
        // =====================================================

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


        style.addLayer(
            layer
        )
    }


    // =========================================================
    // CLEAR WALKING ROUTE
    // =========================================================

    private fun clearWalkingRoute() {

        val map =
            mapLibreMap
                ?: return


        val style =
            map.style
                ?: return


        try {

            style.removeLayer(
                "walking-route-layer"
            )

        } catch (_: Exception) {
        }


        try {

            style.removeSource(
                "walking-route-source"
            )

        } catch (_: Exception) {
        }


        walkingRouteLayer =
            null

        walkingRouteSource =
            null

        navigationRouteCoordinates =
            emptyList()
    }


    // =========================================================
    // GET NEARBY RESTAURANTS
    // =========================================================

    private fun getNearbyRestaurants(): List<Restaurant> {

        if (!::restaurantAdapter.isInitialized) {
            return emptyList()
        }


        val userLat =
            userLatitude
                ?: return emptyList()


        val userLon =
            userLongitude
                ?: return emptyList()


        val radiusMeters =
            getRestaurantProximityMeters()


        return restaurantAdapter
            .getRestaurants()
            .filter { restaurant ->

                val distance =
                    FloatArray(1)


                Location.distanceBetween(
                    userLat,
                    userLon,
                    restaurant.latitude,
                    restaurant.longitude,
                    distance
                )


                distance[0] <=
                        radiusMeters
            }
    }


    // =========================================================
    // START WALKING NAVIGATION
    // =========================================================

    private fun startWalkingNavigation(restaurant: Restaurant) {
        val userLat = userLatitude
        val userLon = userLongitude

        if (userLat == null || userLon == null) {
            Log.e("FoodEaseNavigation", "Location unavailable")
            return
        }

        navigationRestaurant = restaurant
        isWalkingNavigation = true

        selectedRestaurant = null

        // Hide normal FoodEase interface
        navbar.visibility = View.GONE
        searchCard.visibility = View.GONE
        locationBadge.visibility = View.GONE
        restaurantBottomSheet.visibility = View.GONE
        restaurantPreviewCard.visibility = View.GONE

        // Show navigation interface
        navigationPanel.visibility = View.VISIBLE

        tvNavigationRestaurant.text = restaurant.name
        tvNavigationInfo.text = "Calculating route..."

        lastNavigationBearing = 0.0
        lastRerouteLocation = null
        navigationRouteCoordinates = emptyList()

        drawWalkingRoute(restaurant)

        moveCameraIntoNavigationMode(
            userLat,
            userLon
        )

        Log.d(
            "FoodEaseNavigation",
            "Navigation started: ${restaurant.name}"
        )
    }


    // =========================================================
    // NAVIGATION CAMERA
    // =========================================================

    private fun moveCameraIntoNavigationMode(
        latitude: Double,
        longitude: Double
    ) {

        val map =
            mapLibreMap
                ?: return


        val position =
            CameraPosition.Builder()
                .target(
                    LatLng(
                        latitude,
                        longitude
                    )
                )
                .zoom(17.5)
                .bearing(
                    lastNavigationBearing
                )
                .tilt(35.0)
                .build()


        map.animateCamera(
            CameraUpdateFactory
                .newCameraPosition(
                    position
                ),
            800
        )
    }


    // =========================================================
    // FOLLOW USER DURING NAVIGATION
    // =========================================================

    private fun moveCameraDuringNavigation(
        location: Location
    ) {

        val map =
            mapLibreMap
                ?: return


        if (!isWalkingNavigation) {
            return
        }


        val position =
            CameraPosition.Builder()
                .target(
                    LatLng(
                        location.latitude,
                        location.longitude
                    )
                )
                .zoom(17.5)
                .bearing(
                    lastNavigationBearing
                )
                .tilt(35.0)
                .build()


        map.animateCamera(
            CameraUpdateFactory
                .newCameraPosition(
                    position
                ),
            500
        )
    }


    // =========================================================
    // NAVIGATION BEARING
    // =========================================================

    private fun updateNavigationBearing(
        location: Location
    ) {

        if (
            location.hasBearing() &&
            location.speed > 0.5f
        ) {

            lastNavigationBearing =
                location.bearing.toDouble()
        }
    }


    // =========================================================
    // SHOULD REROUTE
    // =========================================================

    private fun shouldReroute(
        location: Location
    ): Boolean {

        if (!isWalkingNavigation) {
            return false
        }


        val previous =
            lastRerouteLocation
                ?: return true


        val distance =
            previous.distanceTo(
                location
            )


        return distance >=
                REROUTE_DISTANCE_METERS
    }


    // =========================================================
    // CHECK ARRIVAL
    // =========================================================

    private fun checkNavigationArrival(
        location: Location
    ) {

        val restaurant =
            navigationRestaurant
                ?: return


        val distance =
            FloatArray(1)


        Location.distanceBetween(
            location.latitude,
            location.longitude,
            restaurant.latitude,
            restaurant.longitude,
            distance
        )


        val distanceMeters =
            distance[0]


        Log.d(
            "FoodEaseNavigation",
            "Distance to restaurant: " +
                    "${distanceMeters.toInt()}m"
        )


        if (
            distanceMeters <=
            ARRIVAL_DISTANCE_METERS
        ) {

            finishWalkingNavigation()
        }
    }


    // =========================================================
    // FINISH NAVIGATION
    // =========================================================

    private fun finishWalkingNavigation() {
        Log.d("FoodEaseNavigation", "Navigation ended")

        isWalkingNavigation = false

        // Hide Google Maps-style navigation guide
        navigationPanel.visibility = View.GONE

        // Clear navigation state
        navigationRestaurant = null
        lastRerouteLocation = null
        navigationRouteCoordinates = emptyList()

        // Remove walking route from map
        clearWalkingRoute()

        // Restore normal FoodEase UI
        navbar.visibility = View.VISIBLE
        searchCard.visibility = View.VISIBLE
        locationBadge.visibility = View.VISIBLE
        restaurantBottomSheet.visibility = View.VISIBLE

        // Return camera to normal map mode
        val map = mapLibreMap

        if (map != null) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(
                            LatLng(
                                userLatitude ?: 5.4141,
                                userLongitude ?: 100.3288
                            )
                        )
                        .zoom(15.0)
                        .bearing(0.0)
                        .tilt(0.0)
                        .build()
                ),
                800
            )
        }
    }


    // =========================================================
    // LIFECYCLE
    // =========================================================

    override fun onStart() {

        super.onStart()

        mapView.onStart()
    }


    override fun onResume() {

        super.onResume()

        mapView.onResume()


        updateNavbar()


        val latitude =
            userLatitude

        val longitude =
            userLongitude


        if (
            latitude != null &&
            longitude != null
        ) {

            updateUserLocationMarker(
                latitude,
                longitude
            )


            checkNearbyRestaurants(
                latitude,
                longitude
            )
        }


        // =====================================================
        // USER PULSE
        // =====================================================

        val pulseAnimation =
            AnimationUtils.loadAnimation(
                this,
                R.anim.user_location_pulse
            )


        userLocationRing.startAnimation(
            pulseAnimation
        )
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

        // =====================================================
        // STOP GLOW ANIMATIONS
        // =====================================================

        for (
        indicator
        in nearbyRestaurantIndicators.values
        ) {

            indicator.animate()
                .cancel()
        }


        nearbyRestaurantIndicators.clear()


        // =====================================================
        // STOP LOCATION
        // =====================================================

        try {

            locationManager.removeUpdates(
                userLocationListener
            )

        } catch (e: Exception) {

            Log.e(
                "FoodEaseLocation",
                "Failed to remove location updates",
                e
            )
        }


        // =====================================================
        // DESTROY MAP
        // =====================================================

        mapView.onDestroy()


        super.onDestroy()
    }


    override fun onLowMemory() {

        super.onLowMemory()

        mapView.onLowMemory()
    }


}