package com.example.crimewatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.crimewatch.ui.theme.CrimeWatchTheme
import com.example.crimewatch.work.ReportCleanupScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Schedule the daily background cleanup (KEEP: does nothing if already scheduled)
        ReportCleanupScheduler.scheduleDaily(applicationContext)
        // Draw behind the system bars; their icons switch between dark and light
        // automatically to match the device's light/dark setting
        enableEdgeToEdge()
        setContent {
            CrimeWatchTheme {
                AppNavigation()
            }
        }
    }
}
