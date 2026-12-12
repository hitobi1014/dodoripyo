package com.dodoripyo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.navigation.DodoripyoApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DODORIPYOTheme {
                DodoripyoApp()
            }
        }
    }
}
