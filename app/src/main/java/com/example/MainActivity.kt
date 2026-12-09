package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.security.configureAppCheck
import com.example.ui.NoxszViewModel
import com.example.ui.screens.NoxszScreen
import com.example.ui.theme.NoxszTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: NoxszViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()

            NoxszTheme(darkTheme = isDarkTheme) {
                NoxszScreen(viewModel = viewModel)
            }
        }
    }
}
