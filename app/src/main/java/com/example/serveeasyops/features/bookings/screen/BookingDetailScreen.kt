package com.example.serveeasyops.features.bookings.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.serveeasyops.core.component.AppBar
import com.example.serveeasyops.core.location.LocationSharing
import com.example.serveeasyops.core.ui.UIState
import com.example.serveeasyops.core.ui.statusLabel
import com.example.serveeasyops.data.model.Booking
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.features.bookings.components.StatusChip
import com.example.serveeasyops.features.bookings.viewmodel.BookingDetailViewModel

@Composable
fun BookingDetailScreen(vm: BookingDetailViewModel = hiltViewModel(), onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var waitingTarget by rememberSaveable { mutableStateOf<String?>(null) }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        waitingTarget?.let { vm.changeStatus(BookingStatus.valueOf(it)) }
        waitingTarget = null
    }

    LaunchedEffect(Unit) {
        vm.events.collect { snackbar.showSnackbar(it) }
    }

    val onAction: (BookingStatus) -> Unit = { target ->
        if (target == BookingStatus.IN_PROGRESS && !LocationSharing.hasPermission(context)) {
            waitingTarget = target.name
            locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            vm.changeStatus(target)
        }
    }

    Scaffold(
        topBar = { AppBar(title = "Booking", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        when (val current = state) {
            UIState.Loading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is UIState.Error -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) { Text(current.message) }

            is UIState.Success -> BookingDetailContent(
                booking = current.data,
                onAction = onAction,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun BookingDetailContent(
    booking: Booking,
    onAction: (BookingStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val allowed = BookingStatus.from(booking.status)?.next.orEmpty()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(booking.customerName, style = MaterialTheme.typography.headlineSmall)
        StatusChip(booking.status)
        DetailRow("Service", booking.serviceName)
        DetailRow("Slot", booking.slot.replace("T", " "))
        DetailRow("Address", booking.address)
        DetailRow("Notes", booking.notes.ifBlank { "None" })

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("Status history", style = MaterialTheme.typography.titleMedium)
        if (booking.history.isEmpty()) Text("No history yet")
        booking.history.forEach {
            Text("${statusLabel(it.status)}  -  ${it.at.replace("T", " ")}")
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        if (allowed.isEmpty()) {
            Text("This booking is final", style = MaterialTheme.typography.bodyMedium)
        }
        allowed.forEach { target ->
            if (target == BookingStatus.CANCELLED) {
                OutlinedButton(onClick = { onAction(target) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel booking")
                }
            } else {
                Button(onClick = { onAction(target) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Move to ${statusLabel(target.name)}")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
