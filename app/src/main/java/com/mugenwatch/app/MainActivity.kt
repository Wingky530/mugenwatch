package com.mugenwatch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mugenwatch.app.ui.MugenWatchApp
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.MugenWatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MugenWatchViewModel = viewModel()
            val incognito by vm.incognito.collectAsState()
            MugenWatchTheme(incognito = incognito) {
                MugenWatchApp(vm = vm)
            }
        }
    }
}
