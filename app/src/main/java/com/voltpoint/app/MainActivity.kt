package com.voltpoint.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.voltpoint.app.core.LocalAppContainer
import com.voltpoint.app.ui.navigation.VoltPointRoot
import com.voltpoint.app.ui.navigation.LocalBackendAccess
import com.voltpoint.app.ui.theme.VoltPointTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as VoltPointApplication).container
        setContent {
            VoltPointTheme {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    LocalBackendAccess { VoltPointRoot() }
                }
            }
        }
    }
}
