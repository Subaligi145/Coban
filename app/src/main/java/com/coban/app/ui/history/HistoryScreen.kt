package com.coban.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.FocusSession
import com.coban.app.ui.LocalBottomBarPadding
import com.coban.app.ui.components.EmptyState
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.SectionTitle
import com.coban.app.ui.components.StatTile
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val turkish = Locale.forLanguageTag("tr-TR")
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", turkish)
private val dayFormatter = DateTimeFormatter.ofPattern("d MMMM, EEEE", turkish)

private enum class SessionStatus(val label: String, val emoji: String, val color: Color) {
    Completed("Tamamlandı", "🐑", CobanColors.Meadow),
    Broken("Kurt kaptı", "🐺", CobanColors.Wolf),
    Running("Devam ediyor", "⏳", CobanColors.Sky)
}

private fun FocusSession.status() = when {
    brokenByPackage != null -> SessionStatus.Broken
    completed -> SessionStatus.Completed
    else -> SessionStatus.Running
}

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Yolculuğun", title = "Geçmiş")
        if (items.isEmpty()) {
            EmptyState(
                emoji = "📜",
                title = "Defter henüz boş",
                body = "Tamamladığın ya da kurda kaptırdığın oturumlar burada bir zaman çizelgesi olarak birikecek.",
                glow = CobanColors.Lavender
            )
            return@Column
        }

        val completed = items.count { it.session.status() == SessionStatus.Completed }
        val broken = items.count { it.session.status() == SessionStatus.Broken }
        val focusMinutes = items.filter { it.session.status() == SessionStatus.Completed }
            .sumOf { it.session.plannedDurationMinutes }
        val zone = ZoneId.systemDefault()
        val grouped = items.groupBy { it.session.startTime.atZone(zone).toLocalDate() }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = LocalBottomBarPadding.current + 8.dp)
        ) {
            item(key = "stats") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    StatTile(completed, "tamamlandı", Modifier.weight(1f).entrance(0), CobanColors.Meadow)
                    StatTile(broken, "kurda gitti", Modifier.weight(1f).entrance(1), CobanColors.Wolf)
                    StatTile(focusMinutes, "dk odak", Modifier.weight(1f).entrance(2), CobanColors.Lavender)
                }
            }
            var running = 3
            grouped.forEach { (date, dayItems) ->
                item(key = "day-$date") {
                    SectionTitle(dayLabel(date), modifier = Modifier.padding(top = 18.dp, bottom = 10.dp).entrance(running))
                }
                running++
                items(dayItems, key = { it.session.id }) { item ->
                    TimelineEntry(
                        item = item,
                        isLast = item == dayItems.last(),
                        modifier = Modifier.animateItem().entrance(running)
                    )
                }
                running += dayItems.size
            }
        }
    }
}

private fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Bugün"
        today.minusDays(1) -> "Dün"
        else -> dayFormatter.format(date)
    }
}

@Composable
private fun TimelineEntry(item: HistoryItem, isLast: Boolean, modifier: Modifier = Modifier) {
    val session = item.session
    val status = session.status()
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Zaman çizelgesinin noktası ve aşağı doğru inen ince çizgisi.
        Column(
            modifier = Modifier.width(28.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(status.color)
                    .border(3.dp, status.color.copy(alpha = 0.3f), CircleShape)
            )
            if (!isLast) {
                Box(
                    Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        GlassCard(
            modifier = Modifier.weight(1f).padding(bottom = 10.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    timeFormatter.format(session.startTime.atZone(ZoneId.systemDefault())),
                    style = MaterialTheme.typography.titleMedium,
                    color = CobanColors.TextPrimary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "${session.plannedDurationMinutes} dk" + if (session.isDeepFocus) " · 🔒 Ağıl" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobanColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(status.color.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("${status.emoji} ${status.label}", style = MaterialTheme.typography.labelMedium, color = status.color)
                }
            }
            if (session.brokenByPackage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Bozan: ${item.brokenByAppName ?: session.brokenByPackage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobanColors.Wolf
                )
            }
            if (item.pledgeText != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "“${item.pledgeText}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CobanColors.Lantern
                )
            }
        }
    }
}
