package com.example.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GpsCoordinate(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

object LocationHelper {
    val GUJARAT_DEFAULT_CENTER = GpsCoordinate(22.2587, 71.1924)

    fun isMapsApiKeyConfigured(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_MAPS_API_KEY"
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGps(context: Context): Result<GpsCoordinate> = withContext(Dispatchers.Main) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
            val current = getCurrentLocationSuspend(client)
            if (current != null) {
                return@withContext Result.success(
                    GpsCoordinate(current.latitude, current.longitude, current.accuracy)
                )
            }
            val last = getLastLocationSuspend(client)
            if (last != null) {
                return@withContext Result.success(
                    GpsCoordinate(last.latitude, last.longitude, last.accuracy)
                )
            }
            Result.failure(
                IllegalStateException("GPS fix unavailable. Turn on device Location / GPS and try again, or pick pin directly on the map.")
            )
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Location permission not granted."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentLocationSuspend(
        client: com.google.android.gms.location.FusedLocationProviderClient
    ): Location? = suspendCancellableCoroutine { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (cont.isActive) cont.resume(loc)
            }
            .addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
            }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastLocationSuspend(
        client: com.google.android.gms.location.FusedLocationProviderClient
    ): Location? = suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { loc ->
                if (cont.isActive) cont.resume(loc)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }

    suspend fun resolvePlaceCenter(
        context: Context,
        village: String,
        taluka: String,
        district: String
    ): GpsCoordinate? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val query = listOf(village, taluka, district, "Gujarat", "India")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
        if (query.isBlank()) return@withContext null

        try {
            val geocoder = Geocoder(context.applicationContext, Locale.ENGLISH)
            val list: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 1) { addresses ->
                        if (cont.isActive) cont.resume(addresses)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1).orEmpty()
            }
            list.firstOrNull()?.let { addr ->
                GpsCoordinate(addr.latitude, addr.longitude)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun formatCoordinates(latitude: Double, longitude: Double): String {
        return String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
    }

    fun openInGoogleMaps(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label.ifBlank { "Farmer Plot" })
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            context.startActivity(geoIntent)
        } catch (_: Exception) {
            val webUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    }
}
