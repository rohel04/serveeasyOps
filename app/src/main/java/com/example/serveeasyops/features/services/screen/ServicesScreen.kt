package com.example.serveeasyops.features.services.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.serveeasyops.core.component.AppBar
import com.example.serveeasyops.features.services.viewmodel.ServicesViewModel

@Composable
fun ServicesScreen(vm: ServicesViewModel = hiltViewModel()) {
    val context = LocalContext.current
    Scaffold(topBar = { AppBar(title = "Services") }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("The service catalogue is a Flutter module.")
            Button(onClick = { vm.openCatalogue(context) }) {
                Text("Open catalogue")
            }
        }
    }
}
