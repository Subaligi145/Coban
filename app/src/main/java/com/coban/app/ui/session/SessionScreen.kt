package com.coban.app.ui.session

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.ui.LocalBottomBarPadding
import com.coban.app.ui.components.AnimatedNumber
import com.coban.app.ui.components.CobanChip
import com.coban.app.ui.components.CobanTextField
import com.coban.app.ui.components.GhostButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.PrimaryButton
import com.coban.app.ui.components.ProgressRing
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.SectionTitle
import com.coban.app.ui.components.SegmentedPicker
import com.coban.app.ui.components.bouncyClickable
import com.coban.app.ui.components.cobanSwitchColors
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private val DURATION_OPTIONS = listOf(15, 25, 45, 60)
private const val MAX_VISIBLE_SHEEP = 36

@Composable
fun SessionScreen(onOpenMindMap: () -> Unit = {}, viewModel: SessionViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val activePledge by viewModel.activePledge.collectAsState()
    val thoughts by viewModel.thoughts.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* izin reddedilse de oturum başlar, bildirim görünmeyebilir */ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            eyebrow = greeting(),
            title = "Sürü",
            actions = { EmojiCircleButton("🧠", "Zihin Haritası", onOpenMindMap) }
        )

        AnimatedContent(
            targetState = uiState.activeSession,
            contentKey = { it?.id },
            transitionSpec = {
                (fadeIn(tween(450, delayMillis = 100)) + scaleIn(tween(450), initialScale = 0.92f)) togetherWith
                    (fadeOut(tween(200)) + scaleOut(tween(250), targetScale = 1.04f))
            },
            label = "sessionState"
        ) { session ->
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (session == null) {
                    IdleContent(
                        thoughts = thoughts,
                        completedCount = uiState.completedCount,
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
                    FlockCard(count = uiState.completedCount, modifier = Modifier.entrance(3))
                }
            }
        }
        Spacer(Modifier.height(LocalBottomBarPadding.current + 8.dp))
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Günaydın çoban"
    in 12..17 -> "İyi günler çoban"
    in 18..22 -> "İyi akşamlar çoban"
    else -> "Gece nöbetinde misin?"
}

@Composable
private fun EmojiCircleButton(emoji: String, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .clip(CircleShape)
            .background(CobanColors.GlassFill)
            .border(1.dp, CobanColors.GlassBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 20.sp, modifier = Modifier.semantics { this.contentDescription = contentDescription })
    }
}

// ---------------------------------------------------------------------------------------------
// Boşta: oturum kurma
// ---------------------------------------------------------------------------------------------

@Composable
private fun IdleContent(
    thoughts: List<Thought>,
    completedCount: Int,
    onAddThought: (String, ThoughtCategory) -> Unit,
    onRemoveThought: (Long) -> Unit,
    onStart: (Int, Boolean, String) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var isDeepFocus by remember { mutableStateOf(false) }
    var pledgeText by remember { mutableStateOf("") }

    GlassCard(modifier = Modifier.fillMaxWidth().entrance(0)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressRing(
                progress = selectedMinutes / 60f,
                modifier = Modifier.size(220.dp),
                colors = if (isDeepFocus) {
                    listOf(CobanColors.Lantern, CobanColors.LanternDeep, CobanColors.Lavender, CobanColors.Lantern)
                } else {
                    listOf(CobanColors.Meadow, CobanColors.Sky, CobanColors.Lavender, CobanColors.Meadow)
                }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedNumber(
                        value = selectedMinutes,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                    Text("dakika", style = MaterialTheme.typography.labelMedium, color = CobanColors.TextSecondary)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        SegmentedPicker(
            options = DURATION_OPTIONS,
            selected = selectedMinutes,
            onSelect = { selectedMinutes = it },
            label = { "$it dk" }
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth().entrance(1),
        fill = if (isDeepFocus) CobanColors.Lantern.copy(alpha = 0.08f) else CobanColors.GlassFill,
        onClick = { isDeepFocus = !isDeepFocus }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔒", fontSize = 26.sp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Ağıl Modu", style = MaterialTheme.typography.titleMedium, color = CobanColors.TextPrimary)
                Text(
                    "Sert kilit: oturum bitene kadar diğer uygulamalar kapalı.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobanColors.TextSecondary
                )
            }
            Switch(checked = isDeepFocus, onCheckedChange = { isDeepFocus = it }, colors = cobanSwitchColors())
        }
        AnimatedVisibility(
            visible = isDeepFocus,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            CobanTextField(
                value = pledgeText,
                onValueChange = { pledgeText = it },
                label = "Taahhüdün ne? (örn. bölümü bitireceğim)",
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            )
        }
    }

    PrimaryButton(
        text = if (isDeepFocus) "Ağıla kapan" else "Sürüyü otlağa çıkar",
        onClick = { onStart(selectedMinutes, isDeepFocus, pledgeText) },
        brush = if (isDeepFocus) CobanColors.LanternGradient else CobanColors.MeadowGradient,
        glowColor = if (isDeepFocus) CobanColors.Lantern else CobanColors.Meadow,
        pulse = true,
        modifier = Modifier.entrance(2)
    )

    FlockCard(count = completedCount, modifier = Modifier.entrance(3))

    ThoughtManager(
        thoughts = thoughts,
        onAddThought = onAddThought,
        onRemoveThought = onRemoveThought,
        modifier = Modifier.entrance(4)
    )
}

@Composable
private fun FlockCard(count: Int, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            AnimatedNumber(value = count, style = MaterialTheme.typography.displaySmall, color = CobanColors.Lantern)
            Spacer(Modifier.width(8.dp))
            Text(
                "koyunluk sürü",
                style = MaterialTheme.typography.titleMedium,
                color = CobanColors.TextSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Text(
            "Tamamladığın her oturum sürüne bir koyun katar.",
            style = MaterialTheme.typography.bodySmall,
            color = CobanColors.TextMuted
        )
        Spacer(Modifier.height(14.dp))
        if (count == 0) {
            Text(
                "Henüz otlak boş. İlk oturumunla ilk kuzunu kazan 🌱",
                style = MaterialTheme.typography.bodyMedium,
                color = CobanColors.TextSecondary
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(count.coerceAtMost(MAX_VISIBLE_SHEEP)) { index ->
                    key(index) { GrazingSheep(index) }
                }
                if (count > MAX_VISIBLE_SHEEP) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(CobanColors.Lantern.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+${count - MAX_VISIBLE_SHEEP}", style = MaterialTheme.typography.labelLarge, color = CobanColors.Lantern)
                    }
                }
            }
        }
    }
}

/** Sırayla belirip kendi ritminde hafifçe sallanan küçük koyun. */
@Composable
private fun GrazingSheep(index: Int) {
    val transition = rememberInfiniteTransition(label = "graze")
    val tilt by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(900 + (index * 137) % 700), RepeatMode.Reverse),
        label = "tilt"
    )
    Text(
        "🐑",
        fontSize = 24.sp,
        modifier = Modifier
            .entrance(index, distance = 12.dp)
            .graphicsLayer { rotationZ = tilt }
    )
}

@Composable
private fun ThoughtManager(
    thoughts: List<Thought>,
    onAddThought: (String, ThoughtCategory) -> Unit,
    onRemoveThought: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var newThought by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ThoughtCategory.OTHER) }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Text("Aklındaki koyunlar", style = MaterialTheme.typography.titleLarge, color = CobanColors.TextPrimary)
        Text(
            "Seni oyalayan fikirleri buraya bırak; oturumda beyninde koç 🐏 olarak dolaşırlar.",
            style = MaterialTheme.typography.bodySmall,
            color = CobanColors.TextSecondary
        )
        Spacer(Modifier.height(16.dp))
        SectionTitle("Konu")
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThoughtCategory.entries.forEach { category ->
                CobanChip(
                    text = "${category.emoji} ${category.displayName}",
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    accent = CobanColors.Lavender
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CobanTextField(
                value = newThought,
                onValueChange = { newThought = it },
                label = "Yeni fikir",
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .bouncyClickable(pressedScale = 0.85f, enabled = newThought.isNotBlank()) {
                        onAddThought(newThought, selectedCategory)
                        newThought = ""
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (newThought.isNotBlank()) CobanColors.Lavender else CobanColors.GlassFillStrong
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Ekle",
                    tint = if (newThought.isNotBlank()) CobanColors.Night else CobanColors.TextMuted
                )
            }
        }
        if (thoughts.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                thoughts.forEachIndexed { index, thought ->
                    key(thought.id) {
                        ThoughtPill(
                            thought = thought,
                            onRemove = { onRemoveThought(thought.id) },
                            modifier = Modifier.entrance(index, distance = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThoughtPill(thought: Thought, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(CobanColors.GlassFillStrong)
            .border(1.dp, CobanColors.GlassBorder, shape)
            .padding(start = 12.dp, end = if (thought.isBuiltIn) 12.dp else 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(thought.category.emoji, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        Text(thought.text, style = MaterialTheme.typography.bodyMedium, color = CobanColors.TextPrimary)
        if (!thought.isBuiltIn) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .bouncyClickable(pressedScale = 0.8f, onClick = onRemove)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Text("×", style = MaterialTheme.typography.labelLarge, color = CobanColors.TextSecondary)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Aktif oturum
// ---------------------------------------------------------------------------------------------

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
    val totalSeconds = session.plannedDurationMinutes * 60L
    val elapsedSeconds = ChronoUnit.SECONDS.between(session.startTime, now).coerceIn(0L, totalSeconds)
    val remainingSeconds = totalSeconds - elapsedSeconds
    val progress = elapsedSeconds.toFloat() / totalSeconds
    val accent = if (session.isDeepFocus) CobanColors.Lantern else CobanColors.Meadow

    StatusPill(
        text = if (session.isDeepFocus) "Ağıldasın · sert kilit açık" else "Sürü otlakta · odaktasın",
        color = accent,
        modifier = Modifier.entrance(0)
    )

    // Kozmik beyin: 3D beyin modeli ve aklındaki fikirlerin koyun/koç olarak otladığı sahne.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .entrance(1)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, CobanColors.GlassBorder, RoundedCornerShape(28.dp))
    ) {
        BrainBackdrop(modifier = Modifier.fillMaxSize())
        ThoughtFlock(thoughts = thoughts, modifier = Modifier.fillMaxSize(), onThoughtObserved = onThoughtObserved)
        MiniStat("Aktif fikir", "${thoughts.size}", Modifier.align(Alignment.TopStart).padding(12.dp))
        MiniStat("Odak", "%${(progress * 100).toInt()}", Modifier.align(Alignment.TopEnd).padding(12.dp))
    }

    GlassCard(modifier = Modifier.fillMaxWidth().entrance(2)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressRing(
                progress = progress,
                modifier = Modifier.size(230.dp),
                colors = if (session.isDeepFocus) {
                    listOf(CobanColors.Lantern, CobanColors.LanternDeep, CobanColors.Lavender, CobanColors.Lantern)
                } else {
                    listOf(CobanColors.Meadow, CobanColors.Sky, CobanColors.Lavender, CobanColors.Meadow)
                }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                        color = CobanColors.TextPrimary
                    )
                    Text(
                        "${session.plannedDurationMinutes} dakikadan kalan",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobanColors.TextSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (session.isDeepFocus) {
            PledgeControl(pledgeText = pledgeText, onUpdatePledge = onUpdatePledge)
            Spacer(Modifier.height(12.dp))
            DeepFocusCancelControl(onCancel = onCancel)
        } else {
            GhostButton(text = "Oturumu iptal et", onClick = onCancel, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "liveDot"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .graphicsLayer { alpha = pulse; scaleX = 0.7f + pulse * 0.5f; scaleY = 0.7f + pulse * 0.5f }
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, CobanColors.GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = CobanColors.TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = CobanColors.TextPrimary)
    }
}

@Composable
private fun PledgeControl(pledgeText: String?, onUpdatePledge: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(pledgeText) { mutableStateOf(pledgeText.orEmpty()) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fill = CobanColors.Lantern.copy(alpha = 0.08f),
        contentPadding = PaddingValues(16.dp),
        onClick = { editing = true }
    ) {
        Text("TAAHHÜDÜN", style = MaterialTheme.typography.labelSmall, color = CobanColors.Lantern)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (pledgeText.isNullOrBlank()) "Bir taahhüt belirlemedin, eklemek için dokun" else "“$pledgeText”",
            style = MaterialTheme.typography.bodyLarge,
            color = CobanColors.TextPrimary
        )
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = CobanColors.NightRaised,
            title = { Text("Taahhüdün ne?") },
            text = {
                CobanTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = "Taahhüt",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdatePledge(draft)
                    editing = false
                }) { Text("Kaydet", color = CobanColors.Meadow) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Vazgeç", color = CobanColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun DeepFocusCancelControl(onCancel: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    AnimatedContent(targetState = confirming, label = "cancelConfirm") { isConfirming ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            if (isConfirming) {
                Text(
                    "Taahhüdünü bozarsan hesap verebilirlik kişin bilgilendirilecek.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobanColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(text = "Vazgeç", onClick = { confirming = false }, modifier = Modifier.weight(1f))
                    GhostButton(
                        text = "Yine de bitir",
                        onClick = onCancel,
                        color = CobanColors.Wolf,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                GhostButton(
                    text = "Taahhüdümü boz ve bitir",
                    onClick = { confirming = true },
                    color = CobanColors.Wolf,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
