package com.coban.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.FocusSession
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Geçmiş") }) }) { innerPadding ->
        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Henüz tamamlanmış veya bozulmuş bir oturum yok.")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { item -> HistoryCard(item) }
        }
    }
}

@Composable
private fun HistoryCard(item: HistoryItem) {
    val session = item.session
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = dateFormatter.format(session.startTime.atZone(ZoneId.systemDefault())),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = statusText(session),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "${session.plannedDurationMinutes} dk" + if (session.isDeepFocus) " · 🔒 Ağıl Modu" else "",
                style = MaterialTheme.typography.bodySmall
            )
            if (session.brokenByPackage != null) {
                Text(
                    text = "Bozan uygulama: ${item.brokenByAppName ?: session.brokenByPackage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (item.pledgeText != null) {
                Text(
                    text = "Taahhüt: \"${item.pledgeText}\"",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun statusText(session: FocusSession): String = when {
    session.brokenByPackage != null -> "Bozuldu 🐺"
    session.completed -> "Tamamlandı 🐑"
    else -> "Devam ediyor"
}
