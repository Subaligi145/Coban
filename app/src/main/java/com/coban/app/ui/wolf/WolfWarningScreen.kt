package com.coban.app.ui.wolf

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coban.app.ui.components.GhostButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.GlowEmoji
import com.coban.app.ui.components.PrimaryButton
import com.coban.app.ui.components.entrance
import com.coban.app.ui.scene.CobanScene
import com.coban.app.ui.scene.SceneBackground
import com.coban.app.ui.theme.CobanColors
import kotlinx.coroutines.delay

private const val WAIT_SECONDS = 4

@Composable
fun WolfWarningScreen(appName: String, onContinue: () -> Unit, onGoHome: () -> Unit) {
    var secondsLeft by remember { mutableIntStateOf(WAIT_SECONDS) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    // Kart alttan yaylanarak gelir; arkadaki kırmızı ışık nefes alır gibi atar.
    val rise = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        rise.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
    }
    val pulse by rememberInfiniteTransition(label = "wolfPulse").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    SceneBackground(scene = CobanScene.Kurt) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(CobanColors.Wolf.copy(alpha = pulse), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.75f
                    ),
                    radius = size.minDimension * 0.75f
                )
            },
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = rise.value * 400f
                    alpha = 1f - rise.value
                },
            fill = CobanColors.NightRaised.copy(alpha = 0.92f),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                GlowEmoji("🐺", size = 72.dp, glow = CobanColors.Wolf)
                Text(
                    "Kurt yaklaşıyor!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CobanColors.Wolf,
                    modifier = Modifier.entrance(0)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "$appName sürünün otlağının dışında. Devam etmeden önce bir nefes al.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CobanColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.entrance(1)
                )
                Spacer(Modifier.height(24.dp))
                PrimaryButton(
                    text = "Sürüye dön",
                    onClick = onGoHome,
                    pulse = true,
                    modifier = Modifier.fillMaxWidth().entrance(2)
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = if (secondsLeft > 0) "Yine de devam et ($secondsLeft)" else "Yine de devam et",
                    onClick = onContinue,
                    enabled = secondsLeft == 0,
                    color = if (secondsLeft > 0) CobanColors.TextMuted else CobanColors.Wolf,
                    modifier = Modifier.fillMaxWidth().entrance(3)
                )
            }
        }
    }
    }
}
