package com.mugenwatch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mugenwatch.app.ui.MugenWatchApp
import com.mugenwatch.app.ui.theme.MugenWatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MugenWatchTheme {
                MugenWatchApp()
            }
        }
    }
}
