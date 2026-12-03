package com.example.serveeasyops.features.map.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.serveeasyops.core.component.AppBar
import com.example.serveeasyops.core.location.LocationSharing
import com.example.serveeasyops.features.map.viewmodel.MapViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

private val Kathmandu = LatLng(27.7172, 85.3240)

private fun markerHue(status: String): Float = when (status) {
    "PENDING" -> BitmapDescriptorFactory.HUE_YELLOW
    "CONFIRMED" -> BitmapDescriptorFactory.HUE_AZURE
    "IN_PROGRESS" -> BitmapDescriptorFactory.HUE_VIOLET
    "COMPLETED" -> BitmapDescriptorFactory.HUE_GREEN
    else -> BitmapDescriptorFactory.HUE_RED
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun MapScreen(vm: MapViewModel = hiltViewModel(), onOpen: (String) -> Unit) {
    val bookings by vm.bookings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var granted by remember { mutableStateOf(LocationSharing.hasPermission(context)) }
    var blocked by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        granted = isGranted
        val activity = context.findActivity()
        blocked = !isGranted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
    }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = LocationSharing.hasPermission(context)
        if (granted) blocked = false
    }

    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(Kathmandu, 11f)
    }

    Scaffold(topBar = { AppBar(title = "Today on the map") }) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            if (!granted) {
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Location permission is off, so your position is hidden.")
                        if (blocked) {
                            Button(onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        "package:${context.packageName}".toUri()
                                    )
                                )
                            }) { Text("Open settings") }
                        } else {
                            Button(onClick = {
                                launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }) { Text("Allow location") }
                        }
                    }
                }
            }
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                properties = MapProperties(isMyLocationEnabled = granted)
            ) {
                bookings.forEach { booking ->
                    Marker(
                        state = rememberMarkerState(
                            key = booking.id,
                            position = LatLng(booking.lat, booking.lng)
                        ),
                        title = booking.customerName,
                        snippet = booking.serviceName,
                        icon = BitmapDescriptorFactory.defaultMarker(markerHue(booking.status)),
                        onClick = {
                            onOpen(booking.id)
                            true
                        }
                    )
                }
            }
        }
    }
}
