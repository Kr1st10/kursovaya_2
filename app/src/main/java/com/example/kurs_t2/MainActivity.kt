package com.example.kurs_t2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.kurs_t2.ui.screens.WeatherNavigation
import com.example.kurs_t2.ui.theme.Kurs_t2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Kurs_t2Theme {
                WeatherNavigation()
            }
        }
    }
}
