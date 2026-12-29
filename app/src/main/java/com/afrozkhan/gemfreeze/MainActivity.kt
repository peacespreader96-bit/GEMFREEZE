package com.afrozkhan.gemfreeze

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.afrozkhan.gemfreeze.ui.screens.GemFreezeScreen
import com.afrozkhan.gemfreeze.ui.theme.GemFreezeTheme
import com.afrozkhan.gemfreeze.ui.viewmodel.GemFreezeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val app = application as GemFreezeApp
        setContent {
            GemFreezeTheme {
                val vm: GemFreezeViewModel = viewModel(
                    factory = GemFreezeViewModel.factory(app.adbEngine, app.controller)
                )
                GemFreezeScreen(viewModel = vm)
            }
        }
    }
}
