package com.coban.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.ui.auth.AuthScreen
import com.coban.app.ui.theme.CobanTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CobanTheme {
                val rootViewModel: RootViewModel = hiltViewModel()
                val currentUser by rootViewModel.currentUser.collectAsState()
                if (currentUser != null) {
                    CobanApp()
                } else {
                    AuthScreen()
                }
            }
        }
    }
}
