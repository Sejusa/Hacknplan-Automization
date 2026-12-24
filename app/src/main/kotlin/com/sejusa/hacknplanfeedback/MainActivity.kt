package com.sejusa.hacknplanfeedback

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sejusa.hacknplanfeedback.ui.AppContent
import com.sejusa.hacknplanfeedback.ui.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Sin autorrelleno: ofrecería guardar la API key en un gestor de contraseñas externo.
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        setContent {
            AppTheme { AppContent((application as App).container) }
        }
    }
}
