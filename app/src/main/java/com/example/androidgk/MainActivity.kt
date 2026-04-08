package com.example.androidgk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.androidgk.presentation.navigation.AppNavigation
import com.example.androidgk.ui.theme.AndroidGKTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndroidGKTheme {
                AppNavigation()
            }
        }
    }
}