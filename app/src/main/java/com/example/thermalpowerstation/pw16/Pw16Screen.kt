package com.example.thermalpowerstation.pw16

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.thermalpowerstation.pw14.StationGrid
import com.example.thermalpowerstation.pw15.CatalogState
import com.example.thermalpowerstation.pw15.CatalogViewModel
import com.example.thermalpowerstation.stations.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

private data class CameraTarget(val coordinates: Coordinates, val zoom: Float, val request: Long)

@Composable
fun Pw16Screen(
    catalog: CatalogViewModel = viewModel(key = "map-catalog"),
    locationModel: LocationViewModel = viewModel()
) {
    val state by catalog.state.collectAsStateWithLifecycle()
    val location by locationModel.state.collectAsStateWithLifecycle()
    val permission = rememberLocationPermission(locationModel::refresh)
    val context = LocalContext.current
    val hasMapsKey = remember(context) {
        @Suppress("DEPRECATION")
        val appInfo = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        !appInfo.metaData?.getString("com.google.android.geo.API_KEY").isNullOrBlank()
    }
    val listState = rememberLazyListState()
    var markerTap by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var target by remember { mutableStateOf<CameraTarget?>(null) }
    var requestNumber by remember { mutableLongStateOf(0) }

    // Працюємо з тією самою відфільтрованою колекцією для маркерів і карток.
    fun selectMarker(id: Int) {
        target = null
        catalog.select(id)
        markerTap = id to ++requestNumber
    }

    LaunchedEffect(markerTap, state.stations) {
        markerTap?.let { (id, _) ->
            val index = state.stations.indexOfFirst { it.id == id }
            if (index >= 0) listState.animateScrollToItem(index + 1)
        }
    }
    LaunchedEffect(location.coordinates) {
        location.coordinates?.let { target = CameraTarget(it, 12f, ++requestNumber) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { locationModel.leaveScreen() }
    DisposableEffect(locationModel) {
        onDispose { locationModel.leaveScreen() }
    }

    Column(
        Modifier.fillMaxSize().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Мапа станцій і геолокація", style = MaterialTheme.typography.headlineSmall)
        val mapModifier = Modifier.fillMaxWidth().weight(1f)
        if (hasMapsKey) {
            StationsGoogleMap(state, location.coordinates, target, ::selectMarker, mapModifier)
        } else {
            StationGrid(state.stations, state.selectedId, ::selectMarker, mapModifier)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1.3f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "controls") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!hasMapsKey) {
                        Text("Для Google Maps додайте MAPS_API_KEY. Зараз показано координатну сітку.",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    LocationControls(location, permission)
                    StationFilters(
                        state.filter,
                        listOf(StationSort.Name, StationSort.PowerDescending, StationSort.PowerAscending)
                    ) {
                        markerTap = null
                        target = null
                        catalog.filterBy(it)
                    }
                    Text(if (state.stations.isEmpty()) "За цими умовами станцій не знайдено"
                        else "Станцій на мапі · ${state.stations.size}",
                        style = MaterialTheme.typography.titleSmall)
                }
            }
            items(state.stations, key = { it.id }) { station ->
                StationCard(station, state.selectedId == station.id, {
                    markerTap = null
                    catalog.select(station.id)
                    target = CameraTarget(station.coordinates, 10f, ++requestNumber)
                }, expanded = true)
            }
        }
    }
}

@Composable
private fun StationsGoogleMap(
    state: CatalogState,
    user: Coordinates?,
    target: CameraTarget?,
    onMarkerClick: (Int) -> Unit,
    modifier: Modifier
) {
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(49.0, 30.6), 5.2f)
    }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(loaded, target) {
        if (loaded && target != null) {
            camera.animate(CameraUpdateFactory.newLatLngZoom(target.coordinates.latLng(), target.zoom), 650)
        }
    }
    GoogleMap(
        modifier = modifier.clip(RoundedCornerShape(24.dp)),
        cameraPositionState = camera,
        onMapLoaded = { loaded = true },
        uiSettings = MapUiSettings(mapToolbarEnabled = false, zoomControlsEnabled = false)
    ) {
        state.stations.forEach { station ->
            key(station.id) {
                val selected = station.id == state.selectedId
                Marker(
                    state = rememberUpdatedMarkerState(position = station.coordinates.latLng()),
                    title = station.name,
                    snippet = "${station.type.label} · ${station.status.label} · ${station.powerMw} МВт",
                    icon = BitmapDescriptorFactory.defaultMarker(
                        if (selected) BitmapDescriptorFactory.HUE_ORANGE else BitmapDescriptorFactory.HUE_RED
                    ),
                    zIndex = if (selected) 1f else 0f,
                    onClick = {
                        onMarkerClick(station.id)
                        false // Google Maps відкриває InfoWindow стандартним обробником.
                    }
                )
            }
        }
        if (user != null) {
            Marker(
                state = rememberUpdatedMarkerState(position = user.latLng()),
                title = "Ви тут",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                zIndex = 2f
            )
        }
    }
}

@Composable
private fun rememberLocationPermission(onRequest: () -> Unit): LocationPermissionActions {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity
    var rationale by rememberSaveable { mutableStateOf(false) }
    var deniedPermanently by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val shouldExplain = {
        activity != null && locationPermissions.any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        denied = result.values.none { it } && !context.hasLocationPermission()
        deniedPermanently = denied && !shouldExplain()
        if (!denied) onRequest()
    }
    val requestLocation: () -> Unit = {
        when {
            context.hasLocationPermission() -> {
                denied = false
                deniedPermanently = false
                onRequest()
            }
            shouldExplain() -> rationale = true
            deniedPermanently -> context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
            else -> permissions.launch(locationPermissions)
        }
    }
    if (rationale) {
        AlertDialog(
            onDismissRequest = { rationale = false },
            title = { Text("Доступ до геолокації") },
            text = { Text("Дозвіл потрібен, щоб показати на мапі маркер «Ви тут».") },
            confirmButton = {
                Button(onClick = {
                    rationale = false
                    permissions.launch(locationPermissions)
                }) { Text("Продовжити") }
            },
            dismissButton = { TextButton(onClick = { rationale = false }) { Text("Скасувати") } }
        )
    }
    val needsSettings = deniedPermanently && !context.hasLocationPermission()
    val permissionDenied = denied && !context.hasLocationPermission()
    return LocationPermissionActions(requestLocation, needsSettings, permissionDenied)
}

private data class LocationPermissionActions(
    val request: () -> Unit,
    val needsSettings: Boolean,
    val denied: Boolean
)

@Composable
private fun LocationControls(location: LocationState, permission: LocationPermissionActions) {
    Button(
        onClick = permission.request,
        modifier = Modifier.fillMaxWidth(),
        enabled = !location.loading
    ) {
        Text(when {
            location.loading -> "Визначаємо місцезнаходження…"
            permission.needsSettings -> "Відкрити налаштування дозволів"
            location.coordinates != null -> "Оновити місцезнаходження"
            else -> "Показати моє місцезнаходження"
        })
    }
    val message = location.message ?: when {
        permission.denied -> "Доступ до геолокації відхилено."
        location.coordinates != null -> "Поточне місцезнаходження визначено"
        else -> null
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

private fun Coordinates.latLng() = LatLng(latitude, longitude)
