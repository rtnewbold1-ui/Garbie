package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.model.PinDrop
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoCoords(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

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

@SuppressLint("MissingPermission")
suspend fun fetchCurrentLocation(context: Context): Result<GeoCoords> {
    if (!hasLocationPermission(context)) {
        return Result.failure(SecurityException("Location permission is required to get your GPS coordinates."))
    }
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        val tokenSource = CancellationTokenSource()
        val current = try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token).await()
        } catch (e: CancellationException) {
            tokenSource.cancel()
            throw e
        } catch (_: Exception) {
            null
        }
        val loc = current ?: client.lastLocation.await()
        if (loc != null) {
            Result.success(
                GeoCoords(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                )
            )
        } else {
            Result.failure(
                IllegalStateException("GPS signal unavailable. Move outdoors or enter coordinates manually.")
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SecurityException) {
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

@SuppressLint("MissingPermission")
fun observeLocationUpdates(
    context: Context,
    intervalMillis: Long = 5_000L,
    minDistanceMeters: Float = 8f
): Flow<GeoCoords> = callbackFlow {
    if (!hasLocationPermission(context)) {
        close()
        return@callbackFlow
    }
    val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMillis)
        .setMinUpdateIntervalMillis(3_000L)
        .setMinUpdateDistanceMeters(minDistanceMeters)
        .build()

    val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            trySend(
                GeoCoords(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                )
            )
        }
    }

    val registered = runCatching {
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        true
    }.getOrDefault(false)

    if (!registered) {
        close()
        return@callbackFlow
    }

    awaitClose {
        runCatching { client.removeLocationUpdates(callback) }
    }
}

fun distanceMiles(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusMiles = 3958.8
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusMiles * c
}

fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val phi1 = Math.toRadians(lat1)
    val phi2 = Math.toRadians(lat2)
    val deltaLambda = Math.toRadians(lng2 - lng1)
    val y = sin(deltaLambda) * cos(phi2)
    val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
    val theta = Math.toDegrees(atan2(y, x))
    return (theta + 360.0) % 360.0
}

fun compassLabel(bearingDeg: Double): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((bearingDeg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
    return dirs[index]
}

fun formatDistance(miles: Double): String {
    return when {
        miles < 0.1 -> {
            val feet = (miles * 5280.0).toInt().coerceAtLeast(10)
            "$feet ft"
        }
        miles < 10.0 -> String.format(Locale.US, "%.2f mi", miles)
        else -> String.format(Locale.US, "%.1f mi", miles)
    }
}

fun formatCoords(lat: Double, lng: Double): String {
    return String.format(Locale.US, "%.5f, %.5f", lat, lng)
}

fun openMapsNavigation(context: Context, lat: Double, lng: Double, label: String): Boolean {
    val encodedLabel = Uri.encode(label.ifBlank { "Garbie Pin" })
    val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(geoIntent)
        true
    }.getOrElse {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }
}

fun sharePin(context: Context, pin: PinDrop) {
    val mapsUrl = "https://www.google.com/maps/search/?api=1&query=${pin.latitude},${pin.longitude}"
    val body = buildString {
        append("${pin.dropTypeEnum.label}: ${pin.title}\n")
        if (pin.locationHint.isNotBlank()) append("Spot: ${pin.locationHint}\n")
        if (pin.notes.isNotBlank()) append("Notes: ${pin.notes}\n")
        append("GPS: ${formatCoords(pin.latitude, pin.longitude)}\n")
        append("Map: $mapsUrl")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Garbie Pin: ${pin.title}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val chooser = Intent.createChooser(sendIntent, "Share Garbie Pin").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}
