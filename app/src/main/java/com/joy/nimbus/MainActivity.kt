package com.joy.nimbus

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.joy.nimbus.data.Place
import com.joy.nimbus.data.Prefs
import com.joy.nimbus.data.TempUnit
import com.joy.nimbus.data.ThemeMode
import com.joy.nimbus.notify.WeatherWorker
import com.joy.nimbus.ui.NimbusApp
import com.joy.nimbus.ui.NimbusTheme
import com.joy.nimbus.ui.rememberPalette
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Prefs.notificationsEnabled(this)) {
            WeatherWorker.schedule(this)
        }

        setContent {
            val state by viewModel.state.collectAsState()
            var themeMode by remember { mutableStateOf(Prefs.themeMode(this)) }
            var unit by remember { mutableStateOf(Prefs.tempUnit(this)) }
            var notifications by remember {
                mutableStateOf(Prefs.notificationsEnabled(this))
            }
            var locating by remember { mutableStateOf(false) }

            val palette = rememberPalette(state, themeMode)

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.dark
                controller.isAppearanceLightNavigationBars = !palette.dark
            }

            fun useCurrentLocation() {
                locating = true
                fetchCurrentPlace(
                    onResult = { place ->
                        locating = false
                        if (place != null) {
                            viewModel.load(place)
                        } else {
                            Toast.makeText(
                                this,
                                "Couldn't get your location — search for your city instead.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                )
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                val locationGranted =
                    grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (locationGranted) useCurrentLocation()
            }

            fun requestLocation() {
                val granted = ContextCompat.checkSelfPermission(
                    this, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    useCurrentLocation()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    )
                }
            }

            val notificationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* worker checks permission before posting */ }

            fun setNotifications(enabled: Boolean) {
                notifications = enabled
                Prefs.setNotificationsEnabled(this, enabled)
                if (enabled) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            this, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    WeatherWorker.schedule(this)
                    WeatherWorker.checkNow(this)
                } else {
                    WeatherWorker.cancel(this)
                }
            }

            // First launch: ask for location (so the forecast is *yours*)
            // and notification permission (for significant-weather alerts).
            LaunchedEffect(Unit) {
                if (!Prefs.hasChosenPlace(this@MainActivity)) {
                    val permissions = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    )
                    if (Build.VERSION.SDK_INT >= 33) {
                        permissions += Manifest.permission.POST_NOTIFICATIONS
                    }
                    permissionLauncher.launch(permissions.toTypedArray())
                }
            }

            NimbusTheme(palette) {
                NimbusApp(
                    state = state,
                    palette = palette,
                    themeMode = themeMode,
                    unit = unit,
                    notificationsEnabled = notifications,
                    locating = locating,
                    onThemeChange = { mode ->
                        themeMode = mode
                        Prefs.setThemeMode(this, mode)
                    },
                    onUnitChange = { u ->
                        unit = u
                        Prefs.setTempUnit(this, u)
                    },
                    onNotificationsChange = { setNotifications(it) },
                    onRefresh = { viewModel.refresh() },
                    onSearch = { viewModel.search(it) },
                    onClearSearch = { viewModel.clearSearch() },
                    onSelectPlace = { viewModel.load(it) },
                    onUseLocation = { requestLocation() },
                )
            }
        }
    }

    /**
     * Gets the device location using the platform LocationManager only —
     * no Google Play Services dependency, so it works on every Android
     * device from Android 10 up, including de-Googled phones.
     */
    @SuppressLint("MissingPermission")
    private fun fetchCurrentPlace(onResult: (Place?) -> Unit) {
        val manager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            onResult(null)
            return
        }
        val providers = listOfNotNull(
            if (Build.VERSION.SDK_INT >= 31) LocationManager.FUSED_PROVIDER else null,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        ).filter { provider ->
            try { manager.isProviderEnabled(provider) } catch (e: Exception) { false }
        }

        var best: Location? = null
        for (provider in providers) {
            try {
                val loc = manager.getLastKnownLocation(provider)
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            } catch (e: Exception) {
                // provider unavailable — try the next one
            }
        }

        val freshEnough = best != null &&
            System.currentTimeMillis() - best.time < 30 * 60 * 1000L
        if (freshEnough || providers.isEmpty()) {
            resolvePlace(best, onResult)
            return
        }

        // Ask for one fresh fix, with a timeout that falls back to the
        // last known location.
        var finished = false
        val handler = Handler(Looper.getMainLooper())
        lateinit var listener: LocationListener
        fun finish(location: Location?) {
            if (finished) return
            finished = true
            try { manager.removeUpdates(listener) } catch (e: Exception) { }
            resolvePlace(location ?: best, onResult)
        }
        listener = LocationListener { location -> finish(location) }
        try {
            for (provider in providers) {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            }
            handler.postDelayed({ finish(null) }, 12_000L)
        } catch (e: Exception) {
            resolvePlace(best, onResult)
        }
    }

    private fun resolvePlace(location: Location?, onResult: (Place?) -> Unit) {
        if (location == null) {
            onResult(null)
            return
        }
        Thread {
            val place = try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(this, Locale.getDefault())
                    .getFromLocation(location.latitude, location.longitude, 1)
                val address = addresses?.firstOrNull()
                Place(
                    name = address?.locality ?: address?.subAdminArea
                        ?: address?.adminArea ?: "Current location",
                    admin = address?.adminArea ?: "",
                    country = address?.countryName ?: "",
                    latitude = location.latitude,
                    longitude = location.longitude,
                )
            } catch (e: Exception) {
                Place(
                    name = "Current location",
                    latitude = location.latitude,
                    longitude = location.longitude,
                )
            }
            runOnUiThread { onResult(place) }
        }.start()
    }
}
