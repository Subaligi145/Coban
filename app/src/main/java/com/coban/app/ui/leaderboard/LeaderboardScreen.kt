package com.coban.app.ui.leaderboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.LeaderboardEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = hiltViewModel()) {
    val servers by viewModel.servers.collectAsState()
    val selectedServerId by viewModel.selectedServerId.collectAsState()
    val neighborhoods by viewModel.neighborhoods.collectAsState()
    val entries by viewModel.entries.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Liderlik Tablosu") }) }) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            Text(
                "Örnek veriyle gösteriliyor. Gerçek zamanlı çok kullanıcılı senkronizasyon için Firebase kurulumu gerekiyor.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(servers, key = { it.id }) { server ->
                    FilterChip(
                        selected = server.id == selectedServerId,
                        onClick = { viewModel.selectServer(server.id) },
                        label = { Text(server.name) }
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))

            val neighborhoodNames = neighborhoods.associateBy({ it.id }, { it.name })
            val grouped = entries.groupBy { it.neighborhoodId }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                grouped.forEach { (neighborhoodId, neighborhoodEntries) ->
                    item {
                        Text(
                            text = neighborhoodNames[neighborhoodId] ?: "Mahalle",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    itemsIndexed(neighborhoodEntries) { index, entry ->
                        LeaderboardRow(rank = index + 1, entry = entry)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: LeaderboardEntry) {
    val isMe = entry.userId == "me"
    ListItem(
        headlineContent = {
            Text(
                text = "$rank. ${entry.userName}",
                fontWeight = if (isMe) FontWeight.Bold else null
            )
        },
        trailingContent = {
            Text("${entry.completedSessions} oturum · ${entry.streakDays} gün seri")
        }
    )
}
