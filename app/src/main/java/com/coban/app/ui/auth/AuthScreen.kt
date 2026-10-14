package com.coban.app.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.ui.scene.CobanScene
import com.coban.app.ui.scene.SceneBackground
import com.coban.app.ui.components.CobanTextField
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.GlowEmoji
import com.coban.app.ui.components.PrimaryButton
import com.coban.app.ui.components.SegmentedPicker
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors

@Composable
fun AuthScreen(viewModel: AuthViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val isLogin = uiState.mode == AuthMode.LOGIN
    var passwordVisible by remember { mutableStateOf(false) }

    // Hata geldiğinde form kartı kısa bir "hayır" sallantısı yapar.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            listOf(14f, -12f, 9f, -6f, 3f, 0f).forEach { shake.animateTo(it, tween(55)) }
        }
    }

    SceneBackground(scene = CobanScene.Giris) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(24.dp))
            GlowEmoji("🐑", modifier = Modifier.entrance(0))
            Text(
                "Çoban",
                style = MaterialTheme.typography.displayMedium,
                color = CobanColors.TextPrimary,
                modifier = Modifier.entrance(1)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Dikkatini sürü gibi güt. Kurtları uzak tut.",
                style = MaterialTheme.typography.bodyLarge,
                color = CobanColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.entrance(2)
            )
            Spacer(Modifier.height(32.dp))

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .entrance(3)
                    .graphicsLayer { translationX = shake.value * density },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
            ) {
                SegmentedPicker(
                    options = listOf(AuthMode.LOGIN, AuthMode.REGISTER),
                    selected = uiState.mode,
                    onSelect = { if (it != uiState.mode) viewModel.toggleMode() },
                    label = { if (it == AuthMode.LOGIN) "Giriş yap" else "Kayıt ol" }
                )
                Spacer(Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = !isLogin,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        CobanTextField(
                            value = uiState.displayName,
                            onValueChange = viewModel::onDisplayNameChange,
                            label = "İsmin",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }

                CobanTextField(
                    value = uiState.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "E-posta",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                CobanTextField(
                    value = uiState.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = "Şifre",
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(if (passwordVisible) "Gizle" else "Göster", color = CobanColors.TextSecondary)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = uiState.errorMessage != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(modifier = Modifier.padding(top = 12.dp)) {
                        Text("🐺  ", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            uiState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CobanColors.Wolf
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                AnimatedContent(
                    targetState = isLogin,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    label = "authButton"
                ) { login ->
                    PrimaryButton(
                        text = if (login) "Sürüme dön" else "Çobanlığa başla",
                        onClick = viewModel::submit,
                        loading = uiState.isLoading
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
