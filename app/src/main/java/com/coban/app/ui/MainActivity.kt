package com.coban.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
                // Giriş yapılınca giriş ekranı sönerken uygulama hafifçe büyüyerek belirir (ve tersi).
                AnimatedContent(
                    targetState = currentUser != null,
                    transitionSpec = {
                        (fadeIn(tween(500, delayMillis = 120)) + scaleIn(tween(500), initialScale = 0.94f)) togetherWith
                            fadeOut(tween(250))
                    },
                    label = "root"
                ) { signedIn ->
                    if (signedIn) CobanApp() else AuthScreen()
                }
            }
        }
    }
}
