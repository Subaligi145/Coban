package com.coban.app.ui.leaderboard

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.ui.LocalBottomBarPadding
import com.coban.app.ui.components.CircleIconButton
import com.coban.app.ui.components.CobanChip
import com.coban.app.ui.components.CobanTextField
import com.coban.app.ui.components.GhostButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.SectionTitle
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors
import kotlinx.coroutines.delay

private val Gold = Color(0xFFFFD36B)
private val Silver = Color(0xFFCAD3E8)
private val Bronze = Color(0xFFE29B6B)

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
    val requestLocation = {
        permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.onLocationPermissionResult(true) else requestLocation()
    }

    val neighborhoodNames = neighborhoods.associateBy({ it.id }, { it.name })
    val grouped = entries.groupBy { it.neighborhoodId }
    val podium = entries.sortedByDescending { it.completedSessions }.take(3)

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            eyebrow = "Mahallendeki çobanlar",
            title = "Liderlik",
            actions = { CircleIconButton(Icons.AutoMirrored.Filled.ExitToApp, "Çıkış yap", viewModel::signOut) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = LocalBottomBarPadding.current + 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (servers.isNotEmpty()) {
                item(key = "servers") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).entrance(0),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        servers.forEach { server ->
                            CobanChip(
                                text = server.name,
                                selected = server.id == selectedServerId,
                                onClick = { viewModel.selectServer(server.id) },
                                accent = CobanColors.Lantern
                            )
                        }
                    }
                }
            }

            if (!locationPermissionGranted) {
                item(key = "location") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().entrance(1),
                        fill = CobanColors.Sky.copy(alpha = 0.08f),
                        contentPadding = PaddingValues(16.dp),
                        onClick = requestLocation
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📍", fontSize = 22.sp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mahalleni bul", style = MaterialTheme.typography.titleSmall, color = CobanColors.Sky)
                                Text(
                                    "Gerçek mahalle sıralaması için konum izni gerekiyor. Sokak bilgin kimseyle paylaşılmaz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CobanColors.TextSecondary
                                )
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = CobanColors.Sky)
                        }
                    }
                }
            }

            if (podium.isNotEmpty()) {
                item(key = "podium") {
                    Podium(podium = podium, currentUserId = currentUserId, modifier = Modifier.entrance(2))
                }
            }

            item(key = "topic") {
                FocusTopicPicker(
                    errorMessage = focusTopicError,
                    topicCounts = focusTopicCounts,
                    onSetTopic = viewModel::setFocusTopic,
                    onDismissError = viewModel::dismissFocusTopicError,
                    modifier = Modifier.entrance(3)
                )
            }

            var running = 4
            grouped.forEach { (neighborhoodId, neighborhoodEntries) ->
                item(key = "hood-$neighborhoodId") {
                    SectionTitle(
                        neighborhoodNames[neighborhoodId] ?: "Mahalle",
                        modifier = Modifier.padding(top = 8.dp).entrance(running)
                    )
                }
                running++
                itemsIndexed(neighborhoodEntries, key = { _, entry -> "$neighborhoodId-${entry.userId}" }) { index, entry ->
                    LeaderboardRow(
                        rank = index + 1,
                        entry = entry,
                        isMe = entry.userId == currentUserId,
                        modifier = Modifier.animateItem().entrance(running + index)
                    )
                }
                running += neighborhoodEntries.size
            }
        }
    }
}

/** İlk üç: sütunlar alttan yaylanarak yükselir, birincinin tacı hafifçe parlar. */
@Composable
private fun Podium(podium: List<LeaderboardEntry>, currentUserId: String?, modifier: Modifier = Modifier) {
    // Görsel sıra: 2 - 1 - 3
    val order = listOfNotNull(podium.getOrNull(1), podium.getOrNull(0), podium.getOrNull(2))
    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            order.forEach { entry ->
                val rank = podium.indexOf(entry) + 1
                val (color, height) = when (rank) {
                    1 -> Gold to 128.dp
                    2 -> Silver to 96.dp
                    else -> Bronze to 72.dp
                }
                PodiumColumn(
                    entry = entry,
                    rank = rank,
                    color = color,
                    height = height,
                    isMe = entry.userId == currentUserId,
                    delayMs = when (rank) { 1 -> 250; 2 -> 100; else -> 0 },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: LeaderboardEntry,
    rank: Int,
    color: Color,
    height: Dp,
    isMe: Boolean,
    delayMs: Int,
    modifier: Modifier = Modifier
) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        rise.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (rank == 1) 60.dp else 50.dp)
                .graphicsLayer { scaleX = rise.value; scaleY = rise.value }
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f))
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                entry.userName.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleLarge,
                color = color
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (isMe) "Sen" else entry.userName,
            style = MaterialTheme.typography.labelLarge,
            color = CobanColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            "${entry.completedSessions} 🐑",
            style = MaterialTheme.typography.bodySmall,
            color = CobanColors.TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height * rise.value.coerceAtLeast(0f))
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.08f)))),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                "$rank",
                style = MaterialTheme.typography.headlineMedium,
                color = CobanColors.Night,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: LeaderboardEntry, isMe: Boolean, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        fill = if (isMe) CobanColors.Meadow.copy(alpha = 0.10f) else CobanColors.GlassFill,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$rank",
                style = MaterialTheme.typography.titleMedium,
                color = when (rank) {
                    1 -> Gold
                    2 -> Silver
                    3 -> Bronze
                    else -> CobanColors.TextMuted
                },
                modifier = Modifier.width(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isMe) "${entry.userName} (sen)" else entry.userName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isMe) CobanColors.Meadow else CobanColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                entry.focusTopic?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = CobanColors.TextSecondary, maxLines = 1)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${entry.completedSessions} oturum", style = MaterialTheme.typography.labelLarge, color = CobanColors.TextPrimary)
                Text("🔥 ${entry.streakDays} gün", style = MaterialTheme.typography.bodySmall, color = CobanColors.Lantern)
            }
        }
    }
}

@Composable
private fun FocusTopicPicker(
    errorMessage: String?,
    topicCounts: Map<String, Int>,
    onSetTopic: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var customTopic by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = modifier.fillMaxWidth(), onClick = { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Şu an ne için odaklanıyorsun?", style = MaterialTheme.typography.titleSmall, color = CobanColors.TextPrimary)
                Text(
                    "Başlığın sıralamada adının altında görünür.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobanColors.TextSecondary
                )
            }
            Text(if (expanded) "−" else "+", style = MaterialTheme.typography.headlineSmall, color = CobanColors.Lavender)
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThoughtCategory.entries.forEach { category ->
                        CobanChip(
                            text = "${category.emoji} ${category.displayName}",
                            selected = false,
                            onClick = {
                                onDismissError()
                                onSetTopic("${category.emoji} ${category.displayName}")
                            },
                            accent = CobanColors.Lavender
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CobanTextField(
                        value = customTopic,
                        onValueChange = { customTopic = it; onDismissError() },
                        label = "Kendi başlığın (örn. Boks)",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GhostButton(
                        text = "Kaydet",
                        onClick = {
                            onSetTopic(customTopic)
                            customTopic = ""
                        },
                        color = CobanColors.Lavender,
                        enabled = customTopic.isNotBlank()
                    )
                }
            }
        }
        AnimatedVisibility(visible = errorMessage != null) {
            Text(
                "🐺 ${errorMessage.orEmpty()}",
                color = CobanColors.Wolf,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (topicCounts.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionTitle("Bu sunucuda kim ne için odaklanıyor")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topicCounts.forEach { (topic, count) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CobanColors.Lavender.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("$topic · $count", style = MaterialTheme.typography.labelMedium, color = CobanColors.Lavender)
                    }
                }
            }
        }
    }
}
