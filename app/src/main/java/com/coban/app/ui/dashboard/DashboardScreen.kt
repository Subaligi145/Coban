package com.coban.app.ui.dashboard

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.coban.app.domain.model.AppUsageStat
import com.coban.app.ui.LocalBottomBarPadding
import com.coban.app.ui.components.CircleIconButton
import com.coban.app.ui.components.CobanChip
import com.coban.app.ui.components.EmptyState
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.PrimaryButton
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.SectionTitle
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors
import java.util.concurrent.TimeUnit

@Composable
fun DashboardScreen(
    onManageRiskyApps: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val riskyPackages by viewModel.riskyPackages.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) { viewModel.refresh() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            eyebrow = "Son 7 gün",
            title = "Panom",
            actions = {
                CircleIconButton(Icons.Filled.Settings, "Kurt uygulamaları yönet", onManageRiskyApps)
            }
        )
        AnimatedContent(
            targetState = uiState,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(150)) },
            label = "dashboardState"
        ) { state ->
            when (state) {
                is DashboardUiState.PermissionRequired -> PermissionRequiredContent()
                is DashboardUiState.Loading -> LoadingContent()
                is DashboardUiState.Loaded -> UsageListContent(
                    stats = state.stats,
                    riskyPackages = riskyPackages,
                    onToggleRisky = viewModel::toggleRisky
                )
            }
        }
    }
}

@Composable
private fun PermissionRequiredContent() {
    val context = LocalContext.current
    EmptyState(
        emoji = "📊",
        title = "Sürünü görmem lazım",
        body = "Hangi uygulamaların vaktini çaldığını gösterebilmem için kullanım erişimi iznine ihtiyacım var. Veriler telefonundan çıkmaz.",
        glow = CobanColors.Sky,
        action = {
            PrimaryButton(
                text = "Kullanım erişimini aç",
                onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                modifier = Modifier.width(260.dp)
            )
        }
    )
}

@Composable
private fun LoadingContent() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = CobanColors.Sky, strokeWidth = 3.dp)
    }
}

@Composable
private fun UsageListContent(
    stats: List<AppUsageStat>,
    riskyPackages: Set<String>,
    onToggleRisky: (String, Boolean) -> Unit
) {
    if (stats.isEmpty()) {
        EmptyState(
            emoji = "🌙",
            title = "Henüz veri yok",
            body = "Telefonunu biraz kullandıktan sonra burada son 7 günün dökümünü göreceksin.",
            glow = CobanColors.Sky
        )
        return
    }
    val context = LocalContext.current
    val totalMillis = stats.sumOf { it.totalMillis }
    val wolfMillis = stats.filter { it.packageName in riskyPackages }.sumOf { it.totalMillis }
    val maxMillis = stats.maxOf { it.totalMillis }.coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = LocalBottomBarPadding.current + 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "summary") {
            SummaryCard(totalMillis = totalMillis, wolfMillis = wolfMillis, modifier = Modifier.entrance(0))
        }
        item(key = "accessibility") {
            GlassCard(
                modifier = Modifier.fillMaxWidth().entrance(1),
                fill = CobanColors.Lantern.copy(alpha = 0.08f),
                contentPadding = PaddingValues(16.dp),
                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🛡️", fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kurt bekçisini aç", style = MaterialTheme.typography.titleSmall, color = CobanColors.Lantern)
                        Text(
                            "Kurt olarak işaretlediğin uygulamalarda uyarı alman için Erişilebilirlik izni gerekir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobanColors.TextSecondary
                        )
                    }
                    Text("›", style = MaterialTheme.typography.headlineMedium, color = CobanColors.Lantern)
                }
            }
        }
        item(key = "title") {
            SectionTitle("Uygulamalar", modifier = Modifier.padding(top = 8.dp).entrance(2))
        }
        itemsIndexed(stats, key = { _, stat -> stat.packageName }) { index, stat ->
            UsageRow(
                stat = stat,
                fraction = stat.totalMillis.toFloat() / maxMillis,
                isRisky = stat.packageName in riskyPackages,
                onToggleRisky = onToggleRisky,
                index = index,
                modifier = Modifier.animateItem().entrance(index + 3)
            )
        }
    }
}

@Composable
private fun SummaryCard(totalMillis: Long, wolfMillis: Long, modifier: Modifier = Modifier) {
    val wolfShare = if (totalMillis > 0) wolfMillis.toFloat() / totalMillis else 0f
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Text("EKRANDA GEÇEN", style = MaterialTheme.typography.labelSmall, color = CobanColors.TextMuted)
        Text(formatDuration(totalMillis), style = MaterialTheme.typography.displaySmall, color = CobanColors.TextPrimary)
        Text(
            "Günlük ortalama ${formatDuration(totalMillis / 7)}",
            style = MaterialTheme.typography.bodyMedium,
            color = CobanColors.TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        AnimatedBar(fraction = wolfShare, color = CobanColors.Wolf, trackColor = CobanColors.Meadow.copy(alpha = 0.35f), height = 12.dp)
        Spacer(Modifier.height(10.dp))
        Row {
            Legend(CobanColors.Wolf, "Kurtlar ${formatDuration(wolfMillis)}", Modifier.weight(1f))
            Legend(CobanColors.Meadow.copy(alpha = 0.6f), "Diğer ${formatDuration(totalMillis - wolfMillis)}")
        }
    }
}

@Composable
private fun Legend(color: Color, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = CobanColors.TextSecondary)
    }
}

/** Görünür olduğunda soldan sağa dolan yuvarlak uçlu çubuk. */
@Composable
private fun AnimatedBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.06f),
    height: androidx.compose.ui.unit.Dp = 6.dp,
    delayMs: Int = 0
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        progress.animateTo(fraction.coerceIn(0f, 1f), tween(900, delayMillis = delayMs, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.value.coerceAtLeast(0.001f))
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun UsageRow(
    stat: AppUsageStat,
    fraction: Float,
    isRisky: Boolean,
    onToggleRisky: (String, Boolean) -> Unit,
    index: Int,
    modifier: Modifier = Modifier
) {
    val barColor by animateColorAsState(if (isRisky) CobanColors.Wolf else CobanColors.Sky, label = "bar")
    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stat.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CobanColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(formatDuration(stat.totalMillis), style = MaterialTheme.typography.bodySmall, color = CobanColors.TextSecondary)
            }
            CobanChip(
                text = if (isRisky) "🐺 Kurt" else "Kurt mu?",
                selected = isRisky,
                onClick = { onToggleRisky(stat.packageName, !isRisky) },
                accent = CobanColors.Wolf
            )
        }
        Spacer(Modifier.height(12.dp))
        AnimatedBar(fraction = fraction, color = barColor, delayMs = (index.coerceAtMost(8)) * 60)
    }
}

private fun formatDuration(millis: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(millis)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
    return if (hours > 0) "$hours sa $minutes dk" else "$minutes dk"
}
