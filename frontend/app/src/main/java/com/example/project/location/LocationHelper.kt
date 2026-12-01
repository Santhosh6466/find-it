package com.example.project.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.location.Location
import android.location.LocationListener
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object LocationHelper {

    private const val TAG = "LocationHelper"

    private fun isFresh(location: Location): Boolean = isUsableLocationFix(
        location.latitude, location.longitude,
        (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
    )

    /** Subscribe only while the visible screen needs GPS. Caller must invoke the returned cleanup. */
    @SuppressLint("MissingPermission")
    fun observeLocation(
        context: Context,
        onLocation: (Location) -> Unit,
        onError: (String) -> Unit
    ): () -> Unit {
        if (!hasLocationPermission(context)) {
            onError("Allow location access to show where you are.")
            return {}
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            onError("Location service is unavailable.")
            return {}
        }
        val handler = Handler(Looper.getMainLooper())
        var active = true
        var receivedFix = false
        var newestFixNanos = Long.MIN_VALUE
        val timeout = Runnable {
            if (active && !receivedFix) onError("Waiting for a current GPS fix. Enable Location or choose a location on the map.")
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (active && isFresh(location) && location.elapsedRealtimeNanos > newestFixNanos) {
                    newestFixNanos = location.elapsedRealtimeNanos
                    receivedFix = true
                    handler.removeCallbacks(timeout)
                    onLocation(location)
                }
            }
            override fun onProviderDisabled(provider: String) {
                if (active && !isLocationEnabled(context)) onError("Location is turned off. Enable it to resume live updates.")
            }
            override fun onProviderEnabled(provider: String) = Unit
            @Deprecated("Legacy Android callback")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
        }
        try {
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { manager.allProviders.contains(it) }
            var registered = false
            providers.forEach { provider ->
                try {
                    manager.requestLocationUpdates(provider, 5_000L, 5f, listener, Looper.getMainLooper())
                    registered = true
                } catch (_: IllegalArgumentException) {
                    // A provider may be unavailable on this device.
                }
            }
            if (!registered) onError("No location provider is available. Choose a location on the map.")
            else {
                providers.mapNotNull { manager.getLastKnownLocation(it) }
                    .filter(::isFresh).maxByOrNull { it.elapsedRealtimeNanos }
                    ?.let(listener::onLocationChanged)
                if (!receivedFix) handler.postDelayed(timeout, 15_000L)
                if (!isLocationEnabled(context)) listener.onProviderDisabled("")
            }
        } catch (_: SecurityException) {
            onError("Allow location access in app settings to show where you are.")
        }
        return {
            active = false
            handler.removeCallbacks(timeout)
            manager.removeUpdates(listener)
        }
    }

    /**
     * Checks if either FINE or COARSE location permission is granted.
     */
    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    /**
     * Checks if GPS or Network location provider is enabled.
     */
    fun isLocationEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        val gpsEnabled = try {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (_: Exception) {
            false
        }
        val networkEnabled = try {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) {
            false
        }
        return gpsEnabled || networkEnabled
    }

    /**
     * Retrieves current coordinates once using FusedLocationProviderClient with
     * fallback to standard Android LocationManager.
     */
    @SuppressLint("MissingPermission")
    fun getCurrentLocation(
        context: Context,
        onSuccess: (latitude: Double, longitude: Double) -> Unit,
        onError: (errorMessage: String) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onError("Location permission is required to detect your location.")
            return
        }

        if (!isLocationEnabled(context)) {
            onError("Location services (GPS) are disabled on your device. Please enable GPS or select location on map.")
            return
        }

        // Play Services may never deliver a fix indoors or without a GPS signal.
        // Complete once, using system location as a bounded fallback.
        val completed = AtomicBoolean(false)
        val handler = Handler(Looper.getMainLooper())
        val cts = CancellationTokenSource()
        lateinit var timeout: Runnable
        val deliverSuccess: (Double, Double) -> Unit = { lat, lng ->
            if (completed.compareAndSet(false, true)) {
                handler.removeCallbacks(timeout)
                cts.cancel()
                onSuccess(lat, lng)
            }
        }
        val deliverError: (String) -> Unit = { message ->
            if (completed.compareAndSet(false, true)) {
                handler.removeCallbacks(timeout)
                cts.cancel()
                onError(message)
            }
        }
        timeout = Runnable {
            fallbackToSystemLocationManager(context, deliverSuccess, deliverError)
        }
        handler.postDelayed(timeout, 15_000L)

        try {
            val fusedClient: FusedLocationProviderClient =
                LocationServices.getFusedLocationProviderClient(context)

            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (completed.get()) return@addOnSuccessListener
                    if (loc != null && isFresh(loc)) {
                        deliverSuccess(loc.latitude, loc.longitude)
                    } else {
                        // Try fallback to lastLocation
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                            if (lastLoc != null && isFresh(lastLoc)) {
                                deliverSuccess(lastLoc.latitude, lastLoc.longitude)
                            } else {
                                fallbackToSystemLocationManager(context, deliverSuccess, deliverError)
                            }
                        }.addOnFailureListener {
                            fallbackToSystemLocationManager(context, deliverSuccess, deliverError)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "FusedLocationProvider failed: ${e.message}, falling back to LocationManager", e)
                    fallbackToSystemLocationManager(context, deliverSuccess, deliverError)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get location via Play Services", e)
            fallbackToSystemLocationManager(context, deliverSuccess, deliverError)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackToSystemLocationManager(
        context: Context,
        onSuccess: (latitude: Double, longitude: Double) -> Unit,
        onError: (errorMessage: String) -> Unit
    ) {
        try {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (locationManager == null) {
                onError("Unable to access LocationManager service.")
                return
            }

            val gpsLoc = try {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            } catch (_: Exception) { null }

            val netLoc = try {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } catch (_: Exception) { null }

            val passiveLoc = try {
                locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            } catch (_: Exception) { null }

            val bestLoc = listOfNotNull(gpsLoc, netLoc, passiveLoc)
                .filter(::isFresh)
                .maxByOrNull { it.elapsedRealtimeNanos }
            if (bestLoc != null) {
                onSuccess(bestLoc.latitude, bestLoc.longitude)
            } else {
                onError("Could not retrieve current location. Please verify GPS is enabled or select on map.")
            }
        } catch (e: Exception) {
            onError("Location error: ${e.localizedMessage}")
        }
    }

    /**
     * Resolves human-readable address for given latitude & longitude using Android Geocoder.
     */
    suspend fun reverseGeocode(context: Context, latitude: Double, longitude: Double): String =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) {
                    return@withContext String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                }
                val geocoder = Geocoder(context, Locale.getDefault())

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var resultAddress: String? = null
                    val latch = java.util.concurrent.CountDownLatch(1)
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            resultAddress = formatAddress(addresses.firstOrNull())
                            latch.countDown()
                        }
                        override fun onError(errorMessage: String?) {
                            latch.countDown()
                        }
                    })
                    latch.await(3, java.util.concurrent.TimeUnit.SECONDS)
                    return@withContext resultAddress
                        ?: String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    val addr = addresses?.firstOrNull()
                    return@withContext formatAddress(addr)
                        ?: String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Geocoder lookup failed: ${e.message}")
                return@withContext String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
            }
        }

    private fun formatAddress(address: Address?): String? {
        if (address == null) return null
        val feature = address.featureName
        val thoroughfare = address.thoroughfare
        val subLocality = address.subLocality
        val locality = address.locality

        val parts = listOfNotNull(feature, thoroughfare, subLocality, locality).distinct()
        return if (parts.isNotEmpty()) {
            parts.take(3).joinToString(", ")
        } else {
            address.getAddressLine(0)
        }
    }
}

