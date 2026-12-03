package com.example.serveeasyops.features.dashboard.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.serveeasyops.BuildConfig
import com.example.serveeasyops.core.component.AppBar
import com.example.serveeasyops.core.ui.statusColor
import com.example.serveeasyops.core.ui.syncedText
import com.example.serveeasyops.features.dashboard.components.CountCard
import com.example.serveeasyops.features.dashboard.viewmodel.DashboardViewModel

@Composable
fun DashboardScreen(vm: DashboardViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(Unit) {
        vm.events.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            AppBar(title = "Today") {
                IconButton(onClick = vm::logout) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Log out")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CountCard("Pending", state.pending, statusColor("PENDING"), Modifier.weight(1f))
                CountCard("Confirmed", state.confirmed, statusColor("CONFIRMED"), Modifier.weight(1f))
                CountCard("In progress", state.inProgress, statusColor("IN_PROGRESS"), Modifier.weight(1f))
            }
            Text(syncedText(state.lastSynced))
            Button(onClick = vm::refresh, modifier = Modifier.fillMaxWidth()) {
                Text("Sync now")
            }
            if (BuildConfig.DEBUG) {
                Button(
                    onClick = { throw RuntimeException("Test crash") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test crash (debug only)")
                }
            }
        }
    }
}
