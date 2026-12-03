package com.example.margin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.model.UserPreferences
import com.example.margin.ui.navigation.MarginAppRoot
import com.example.margin.ui.theme.MarginTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MarginApplication).container

        setContent {
            val prefs by container.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            MarginTheme(themeMode = prefs.themeMode) {
                MarginAppRoot(container = container)
            }
        }
    }
}
