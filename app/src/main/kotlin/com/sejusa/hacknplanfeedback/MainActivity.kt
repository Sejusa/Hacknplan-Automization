package com.sejusa.hacknplanfeedback

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sejusa.hacknplanfeedback.ui.AppContent
import com.sejusa.hacknplanfeedback.ui.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme { AppContent((application as App).container) }
        }
    }
}
