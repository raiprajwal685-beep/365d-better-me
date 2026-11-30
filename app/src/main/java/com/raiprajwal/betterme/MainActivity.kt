package com.raiprajwal.betterme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.raiprajwal.betterme.ui.TrackerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(18, 21, 18)
        window.navigationBarColor = android.graphics.Color.rgb(18, 21, 18)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB7C7A7),
                    onPrimary = Color(0xFF172016),
                    background = Color(0xFF121512),
                    surface = Color(0xFF1A1E1A),
                    onSurface = Color(0xFFE7E9E5),
                    secondary = Color(0xFFC59A78)
                )
            ) { TrackerScreen() }
        }
    }
}
