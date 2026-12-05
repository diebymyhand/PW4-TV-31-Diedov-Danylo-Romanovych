package com.example.thermalpowerstation.pw16

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.thermalpowerstation.stations.Coordinates
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal val locationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

internal fun Context.hasLocationPermission() = locationPermissions.any { permission ->
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}

data class LocationState(
    val coordinates: Coordinates? = null,
    val loading: Boolean = false,
    val message: String? = null
)

class LocationViewModel(application: Application) : AndroidViewModel(application) {
    private val client by lazy { LocationServices.getFusedLocationProviderClient(application) }
    private val mutableState = MutableStateFlow(LocationState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun refresh() {
        if (request?.isActive == true) return
        request = viewModelScope.launch {
            mutableState.value = LocationState(loading = true)
            try {
                val coordinates = currentLocation()
                mutableState.value = LocationState(
                    coordinates = coordinates,
                    message = if (coordinates == null)
                        "Координати недоступні. Перевірте, чи ввімкнено геолокацію."
                    else null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SecurityException) {
                mutableState.value = LocationState(message = "Надайте дозвіл на геолокацію.")
            } catch (_: Exception) {
                mutableState.value = LocationState(message = "Не вдалося отримати координати. Спробуйте ще раз.")
            }
        }
    }

    fun leaveScreen() {
        request?.cancel()
        mutableState.value = LocationState()
    }

    @SuppressLint("MissingPermission") // Дозволи перевіряються безпосередньо перед запитом.
    private suspend fun currentLocation(): Coordinates? {
        val context = getApplication<Application>()
        if (!context.hasLocationPermission()) throw SecurityException("Location permission missing")
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val options = CurrentLocationRequest.Builder()
            .setPriority(if (fine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setMaxUpdateAgeMillis(10_000)
            .setDurationMillis(15_000)
            .build()
        return suspendCancellableCoroutine { continuation ->
            // З виходом з екрана або зупинкою Activity скасовується і запит провайдера.
            val token = CancellationTokenSource()
            continuation.invokeOnCancellation { token.cancel() }
            client.getCurrentLocation(options, token.token).addOnCompleteListener { task ->
                val failure = task.exception
                if (failure != null) {
                    continuation.resumeWithException(failure)
                } else {
                    val fix = if (task.isSuccessful) task.result else null
                    continuation.resume(fix?.let { Coordinates(it.latitude, it.longitude) })
                }
            }
        }
    }
}
