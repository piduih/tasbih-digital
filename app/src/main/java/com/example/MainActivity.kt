package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.TasbihAppRoot
import com.example.ui.theme.TasbihDigitalTheme
import com.example.ui.viewmodel.TasbihViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as TasbihApp).repository

        setContent {
            var isDark by remember { mutableStateOf(false) }
            val viewModel: TasbihViewModel = viewModel(
                factory = TasbihViewModel.Factory(repository)
            )

            TasbihDigitalTheme(darkTheme = isDark) {
                TasbihAppRoot(
                    viewModel = viewModel,
                    onDarkThemeChanged = { dark ->
                        isDark = dark
                        enableEdgeToEdge(
                            statusBarStyle = if (dark) {
                                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(
                                    android.graphics.Color.TRANSPARENT,
                                    android.graphics.Color.TRANSPARENT
                                )
                            },
                            navigationBarStyle = if (dark) {
                                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(
                                    android.graphics.Color.TRANSPARENT,
                                    android.graphics.Color.TRANSPARENT
                                )
                            }
                        )
                    }
                )
            }
        }
    }
}
