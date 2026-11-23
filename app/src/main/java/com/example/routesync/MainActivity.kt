package com.example.routesync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.routesync.ui.navigation.AppNavGraph
import com.example.routesync.ui.theme.RouteSyncTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RouteSyncTheme {
                AppNavGraph()
            }
        }
    }
}
