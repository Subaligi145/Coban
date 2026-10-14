package com.coban.app.ui.deepfocus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun DeepFocusLockScreen(
    sessionId: Long,
    onReturnToCoban: () -> Unit,
    viewModel: DeepFocusLockViewModel = hiltViewModel()
) {
    var confirmingBreak by remember { mutableStateOf(false) }
    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val sessionEnded by viewModel.sessionEnded.collectAsState()

    // Oturum süresi dolduğunda ya da başka bir yerden bozulduğunda Ağıl kendini otomatik kapatır;
    // kullanıcının bittiğini fark edip elle "Çoban'a Dön"e basmasını beklemeye gerek kalmaz.
    LaunchedEffect(sessionEnded) {
        if (sessionEnded) onReturnToCoban()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text("🐑 Ağıldasın", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            remainingSeconds?.let { seconds ->
                Text(
                    text = "%02d:%02d".format(seconds / 60, seconds % 60),
                    style = MaterialTheme.typography.displayMedium
                )
                Spacer(Modifier.height(12.dp))
            }
            Text(
                "Oturum bitene kadar başka bir uygulamaya giremezsin.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = onReturnToCoban, modifier = Modifier.fillMaxWidth()) {
                Text("Çoban'a Dön")
            }
            Spacer(Modifier.height(24.dp))
            if (confirmingBreak) {
                Text(
                    "Taahhüdünü bozarsan hesap verebilirlik kişin bilgilendirilecek.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { viewModel.breakPledge(sessionId, onReturnToCoban) }) {
                    Text("Yine de bitir", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = { confirmingBreak = true }) {
                    Text("Taahhüdümü boz ve oturumu bitir")
                }
            }
        }
    }
}
