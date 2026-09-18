package com.coban.app.ui.session

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(onOpenMindMap: () -> Unit = {}, viewModel: SessionViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val activePledge by viewModel.activePledge.collectAsState()
    val thoughts by viewModel.thoughts.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* izin reddedilse de oturum başlar, bildirim görünmeyebilir */ }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sürü") },
                actions = {
                    IconButton(onClick = onOpenMindMap) {
                        Icon(Icons.Filled.Info, contentDescription = "Zihin Haritası")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val session = uiState.activeSession
            if (session == null) {
                IdleContent(
                    thoughts = thoughts,
                    onAddThought = viewModel::addThought,
                    onRemoveThought = viewModel::removeThought,
                    onStart = { minutes, isDeepFocus, pledgeText ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.startSession(minutes, isDeepFocus, pledgeText)
                    }
                )
            } else {
                ActiveSessionContent(
                    session = session,
                    pledgeText = activePledge,
                    thoughts = thoughts,
                    onCancel = viewModel::cancelSession,
                    onUpdatePledge = viewModel::updatePledge,
                    onThoughtObserved = viewModel::onThoughtObserved
                )
            }
            Spacer(Modifier.height(32.dp))
            Text("Tamamlanan oturumlar: ${uiState.completedCount}")
            Spacer(Modifier.height(16.dp))
            FlockGrid(count = uiState.completedCount)
        }
    }
}

@Composable
private fun IdleContent(
    thoughts: List<Thought>,
    onAddThought: (String, ThoughtCategory) -> Unit,
    onRemoveThought: (Long) -> Unit,
    onStart: (Int, Boolean, String) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var isDeepFocus by remember { mutableStateOf(false) }
    var pledgeText by remember { mutableStateOf("") }

    Text("Sürünü otlağa çıkar")
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 25, 45).forEach { minutes ->
            FilterChip(
                selected = selectedMinutes == minutes,
                onClick = { selectedMinutes = minutes },
                label = { Text("$minutes dk") }
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    FilterChip(
        selected = isDeepFocus,
        onClick = { isDeepFocus = !isDeepFocus },
        label = { Text("🔒 Ağıl Modu (sert kilit)") }
    )
    if (isDeepFocus) {
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pledgeText,
            onValueChange = { pledgeText = it },
            label = { Text("Taahhüdün ne?") },
            modifier = Modifier.fillMaxWidth()
        )
    }
    Spacer(Modifier.height(16.dp))
    Button(onClick = { onStart(selectedMinutes, isDeepFocus, pledgeText) }) {
        Text("Başlat")
    }
    Spacer(Modifier.height(24.dp))
    ThoughtManager(thoughts = thoughts, onAddThought = onAddThought, onRemoveThought = onRemoveThought)
}

@Composable
private fun ThoughtManager(
    thoughts: List<Thought>,
    onAddThought: (String, ThoughtCategory) -> Unit,
    onRemoveThought: (Long) -> Unit
) {
    var newThought by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ThoughtCategory.OTHER) }

    Text("Fikirlerin (oturumda koç 🐏 olarak dolaşır) 🐑", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))
    Text("Bu hangi konuyla ilgili?", style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(4.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(ThoughtCategory.entries, key = { it.id }) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { selectedCategory = category },
                label = { Text("${category.emoji} ${category.displayName}") }
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = newThought,
            onValueChange = { newThought = it },
            label = { Text("Yeni fikir") },
            modifier = Modifier.weight(1f)
        )
        Button(onClick = {
            onAddThought(newThought, selectedCategory)
            newThought = ""
        }) {
            Text("Ekle")
        }
    }
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(thoughts, key = { it.id }) { thought ->
            FilterChip(
                selected = false,
                onClick = { if (!thought.isBuiltIn) onRemoveThought(thought.id) },
                label = { Text(thought.text) }
            )
        }
    }
}

@Composable
private fun ActiveSessionContent(
    session: FocusSession,
    pledgeText: String?,
    thoughts: List<Thought>,
    onCancel: () -> Unit,
    onUpdatePledge: (String) -> Unit,
    onThoughtObserved: (Thought) -> Unit = {}
) {
    var now by remember(session.id) { mutableStateOf(Instant.now()) }
    LaunchedEffect(session.id) {
        while (true) {
            now = Instant.now()
            delay(1000)
        }
    }
    val elapsedMinutes = ChronoUnit.SECONDS.between(session.startTime, now) / 60.0
    val remainingMinutes = (session.plannedDurationMinutes - elapsedMinutes).coerceAtLeast(0.0)
    val remainingSeconds = (remainingMinutes * 60).toInt()
    val focusPercent = ((elapsedMinutes / session.plannedDurationMinutes) * 100)
        .coerceIn(0.0, 100.0).roundToInt()

    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp)) {
        BrainBackdrop(modifier = Modifier.fillMaxSize())
        ThoughtFlock(thoughts = thoughts, modifier = Modifier.fillMaxSize(), onThoughtObserved = onThoughtObserved)

        HudPanel(
            title = "ANALİZ",
            lines = listOf("BEYİN YAPISI: ÇOBAN", "AKTİF FİKİR: ${thoughts.size}"),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
        )
        HudPanel(
            title = "KOGNİTİF KOZMOZ",
            lines = listOf("ODAK: %$focusPercent", "SÜRE: ${session.plannedDurationMinutes} DK"),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )

        // Kozmik beyin görünümü artık koyu bir zemin; üstündeki metin ve butonlar okunabilir
        // kalsın diye içerik rengini beyaza sabitliyoruz.
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (session.isDeepFocus) "Ağıldasın 🔒" else "Sürü otlaklarda", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(16.dp))
                if (session.isDeepFocus) {
                    PledgeControl(pledgeText = pledgeText, onUpdatePledge = onUpdatePledge)
                    Spacer(Modifier.height(16.dp))
                    DeepFocusCancelControl(onCancel = onCancel)
                } else {
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                    ) {
                        Text("İptal Et")
                    }
                }
            }
        }
    }
}

@Composable
private fun PledgeControl(pledgeText: String?, onUpdatePledge: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(pledgeText) { mutableStateOf(pledgeText.orEmpty()) }

    Text(
        text = if (pledgeText.isNullOrBlank()) "Bir taahhüt belirlemedin" else "Taahhüdün: \"$pledgeText\"",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center
    )
    TextButton(onClick = { editing = true }) {
        Text("Taahhüdü Düzenle")
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Taahhüdün ne?") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdatePledge(draft)
                    editing = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun DeepFocusCancelControl(onCancel: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        Text(
            "Taahhüdünü bozarsan hesap verebilirlik kişin bilgilendirilecek.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onCancel) {
            Text("Yine de bitir", color = MaterialTheme.colorScheme.error)
        }
    } else {
        TextButton(onClick = { confirming = true }) {
            Text("Taahhüdümü boz ve oturumu bitir")
        }
    }
}

/** Sürü ekranındaki beyin görünümünün köşelerine yerleştirilen, gerçek oturum verisini
 * gösteren küçük sci-fi telemetri paneli. */
@Composable
private fun HudPanel(title: String, lines: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.Cyan.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            title,
            color = Color.Cyan,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        lines.forEach { line ->
            Text(line, color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun FlockGrid(count: Int) {
    if (count == 0) return
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 40.dp),
        modifier = Modifier.heightIn(max = 200.dp)
    ) {
        items(count) {
            Text("🐑", style = MaterialTheme.typography.headlineMedium)
        }
    }
}
