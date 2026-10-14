package com.coban.app.ui.deepfocus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.ui.scene.CobanScene
import com.coban.app.ui.scene.SceneBackground
import com.coban.app.ui.components.GhostButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.GlowEmoji
import com.coban.app.ui.components.PrimaryButton
import com.coban.app.ui.components.ProgressRing
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors

@Composable
fun DeepFocusLockScreen(
    sessionId: Long,
    onReturnToCoban: () -> Unit,
    viewModel: DeepFocusLockViewModel = hiltViewModel()
) {
    var confirmingBreak by remember { mutableStateOf(false) }
    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val totalSeconds by viewModel.totalSeconds.collectAsState()
    val sessionEnded by viewModel.sessionEnded.collectAsState()

    // Oturum süresi dolduğunda ya da başka bir yerden bozulduğunda Ağıl kendini otomatik kapatır;
    // kullanıcının bittiğini fark edip elle "Çoban'a Dön"e basmasını beklemeye gerek kalmaz.
    LaunchedEffect(sessionEnded) {
        if (sessionEnded) onReturnToCoban()
    }

    SceneBackground(scene = CobanScene.Agil) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            Text(
                "AĞIL MODU",
                style = MaterialTheme.typography.labelLarge,
                color = CobanColors.Lavender,
                modifier = Modifier.entrance(0)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Sürü ağılda, güvende",
                style = MaterialTheme.typography.headlineMedium,
                color = CobanColors.TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.entrance(1)
            )
            Spacer(Modifier.height(28.dp))

            val remaining = remainingSeconds
            val total = totalSeconds
            val progress = if (remaining != null && total != null && total > 0) {
                1f - remaining.toFloat() / total
            } else 0f
            ProgressRing(
                progress = progress,
                colors = listOf(CobanColors.Lavender, CobanColors.Sky, CobanColors.Meadow, CobanColors.Lavender),
                modifier = Modifier.size(260.dp).entrance(2)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlowEmoji("🐑", size = 52.dp, glow = CobanColors.Lavender)
                    Text(
                        text = remaining?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "--:--",
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                        color = CobanColors.TextPrimary
                    )
                    Text("kaldı", style = MaterialTheme.typography.bodySmall, color = CobanColors.TextSecondary)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Oturum bitene kadar başka bir uygulamaya giremezsin. Çoban seni bekliyor.",
                style = MaterialTheme.typography.bodyMedium,
                color = CobanColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.entrance(3)
            )
            Spacer(Modifier.height(28.dp))
            PrimaryButton(
                text = "Çoban'a dön",
                onClick = onReturnToCoban,
                modifier = Modifier.fillMaxWidth().entrance(4)
            )
            Spacer(Modifier.height(14.dp))
            AnimatedContent(
                targetState = confirmingBreak,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 })
                },
                label = "breakConfirm",
                modifier = Modifier.fillMaxWidth().entrance(5)
            ) { confirming ->
                if (confirming) {
                    GlassCard(
                        fill = CobanColors.Wolf.copy(alpha = 0.08f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                    ) {
                        Text(
                            "Taahhüdünü bozarsan hesap verebilirlik kişin bilgilendirilecek.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobanColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GhostButton("Vazgeç", onClick = { confirmingBreak = false }, modifier = Modifier.weight(1f))
                            GhostButton(
                                "Yine de bitir",
                                onClick = { viewModel.breakPledge(sessionId, onReturnToCoban) },
                                color = CobanColors.Wolf,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    GhostButton(
                        "Taahhüdümü boz",
                        onClick = { confirmingBreak = true },
                        color = CobanColors.TextMuted,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
