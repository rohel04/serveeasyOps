package com.example.serveeasyops

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.serveeasyops.navigation.AppNavigation
import com.example.serveeasyops.ui.theme.ServeEasyOpsTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ServeEasyOpsTheme {
                AppNavigation()
            }
        }
    }
}
