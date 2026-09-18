package com.coban.app.ui.leaderboard

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.ThoughtCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = hiltViewModel()) {
    val servers by viewModel.servers.collectAsState()
    val selectedServerId by viewModel.selectedServerId.collectAsState()
    val neighborhoods by viewModel.neighborhoods.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val locationPermissionGranted by viewModel.locationPermissionGranted.collectAsState()
    val focusTopicCounts by viewModel.focusTopicCounts.collectAsState()
    val focusTopicError by viewModel.focusTopicError.collectAsState()
    val currentUserId = viewModel.currentUserId
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.onLocationPermissionResult(results.values.any { it })
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.onLocationPermissionResult(true)
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Liderlik Tablosu") },
                actions = {
                    IconButton(onClick = viewModel::signOut) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Çıkış yap")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            if (!locationPermissionGranted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Gerçek mahalle/sokak sıralaması için konum izni gerekiyor.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }) {
                        Text("İzin ver")
                    }
                }
                HorizontalDivider()
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
            HorizontalDivider()

            FocusTopicPicker(
                errorMessage = focusTopicError,
                onSetTopic = viewModel::setFocusTopic,
                onDismissError = viewModel::dismissFocusTopicError
            )
            HorizontalDivider()

            if (focusTopicCounts.isNotEmpty()) {
                Text(
                    "Total dışında: bu sunucuda kim ne için odaklanıyor",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(focusTopicCounts.entries.toList(), key = { it.key }) { (topic, count) ->
                        AssistChip(onClick = {}, label = { Text("$topic: $count") })
                    }
                }
                HorizontalDivider()
            }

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
                        LeaderboardRow(rank = index + 1, entry = entry, isMe = entry.userId == currentUserId)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: LeaderboardEntry, isMe: Boolean) {
    ListItem(
        headlineContent = {
            Text(
                text = "$rank. ${entry.userName}",
                fontWeight = if (isMe) FontWeight.Bold else null
            )
        },
        supportingContent = entry.focusTopic?.let { topic -> { Text(topic) } },
        trailingContent = {
            Text("${entry.completedSessions} oturum · ${entry.streakDays} gün seri")
        }
    )
}

@Composable
private fun FocusTopicPicker(
    errorMessage: String?,
    onSetTopic: (String) -> Unit,
    onDismissError: () -> Unit
) {
    var customTopic by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Şu an ne için odaklanıyorsun?", style = MaterialTheme.typography.labelMedium)
        LazyRow(
            contentPadding = PaddingValues(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ThoughtCategory.entries) { category ->
                FilterChip(
                    selected = false,
                    onClick = {
                        onDismissError()
                        onSetTopic("${category.emoji} ${category.displayName}")
                    },
                    label = { Text("${category.emoji} ${category.displayName}") }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it; onDismissError() },
                label = { Text("Kendi başlığın (örn. Boks)") },
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                onSetTopic(customTopic)
                customTopic = ""
            }) {
                Text("Kaydet")
            }
        }
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
