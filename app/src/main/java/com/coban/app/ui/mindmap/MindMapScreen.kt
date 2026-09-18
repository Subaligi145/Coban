package com.coban.app.ui.mindmap

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.domain.model.MindMapRegion
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.ui.session.BrainBackdrop
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val MIN_BUBBLE = 48.dp
private val MAX_BUBBLE = 140.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindMapScreen(onBack: () -> Unit = {}, viewModel: MindMapViewModel = hiltViewModel()) {
    val regions by viewModel.regions.collectAsState()
    var selected by remember { mutableStateOf<ThoughtCategory?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Zihin Haritası") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Text(
                "Günün içinde tekrar eden düşüncelerin ne kadar yer kapladığını gösterir. " +
                    "Bir alana dokunup büyütmeyi dene, ya da tutup taşı.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp)
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                BrainBackdrop(modifier = Modifier.fillMaxSize(), showLobes = false)

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }
                    val minRadiusPx = with(density) { (MIN_BUBBLE / 2).toPx() }
                    val maxRadiusPx = with(density) { (MAX_BUBBLE / 2).toPx() }

                    if (widthPx > 0f && heightPx > 0f) {
                        regions.forEach { region ->
                            key(region.category) {
                                MindMapBubble(
                                    region = region,
                                    isSelected = selected == region.category,
                                    widthPx = widthPx,
                                    heightPx = heightPx,
                                    minRadiusPx = minRadiusPx,
                                    maxRadiusPx = maxRadiusPx,
                                    onSelect = { selected = region.category },
                                    onMoved = { x, y -> viewModel.move(region.category, x, y) }
                                )
                            }
                        }
                    }
                }
            }

            selected?.let { category ->
                regions.find { it.category == category }?.let { region ->
                    SelectedRegionCard(
                        region = region,
                        onGrow = { viewModel.grow(category) },
                        onShrink = { viewModel.shrink(category) },
                        onDismiss = { selected = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun MindMapBubble(
    region: MindMapRegion,
    isSelected: Boolean,
    widthPx: Float,
    heightPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float,
    onSelect: () -> Unit,
    onMoved: (x: Float, y: Float) -> Unit
) {
    val density = LocalDensity.current
    val defaultX = remember(region.category) { defaultPositionFraction(region.category).first }
    val defaultY = remember(region.category) { defaultPositionFraction(region.category).second }

    var offset by remember(region.category, widthPx, heightPx) {
        mutableStateOf(
            Offset(
                (region.positionX ?: defaultX) * widthPx,
                (region.positionY ?: defaultY) * heightPx
            )
        )
    }

    val shareFraction = (region.effectiveShare / MindMapRegion.MAX_SHARE).coerceIn(0f, 1f)
    val radiusPx = minRadiusPx + (maxRadiusPx - minRadiusPx) * sqrt(shareFraction)
    val diameterDp = with(density) { (radiusPx * 2).toDp() }
    val colorScheme = MaterialTheme.colorScheme
    val color = categoryColor(region.category, colorScheme)

    Box(
        modifier = Modifier
            .offset { IntOffset((offset.x - radiusPx).roundToInt(), (offset.y - radiusPx).roundToInt()) }
            .size(diameterDp)
            .clip(CircleShape)
            .background(if (isSelected) color else color.copy(alpha = 0.75f))
            .pointerInput(region.category) {
                detectDragGestures(
                    onDragEnd = {
                        onMoved(
                            (offset.x / widthPx).coerceIn(0f, 1f),
                            (offset.y / heightPx).coerceIn(0f, 1f)
                        )
                    }
                ) { change, dragAmount ->
                    change.consume()
                    offset = Offset(
                        (offset.x + dragAmount.x).coerceIn(radiusPx, widthPx - radiusPx),
                        (offset.y + dragAmount.y).coerceIn(radiusPx, heightPx - radiusPx)
                    )
                }
            }
            .pointerInput(region.category) {
                detectTapGestures { onSelect() }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(region.category.emoji, style = MaterialTheme.typography.titleMedium)
            if (diameterDp > 64.dp) {
                Text(
                    "%${(region.effectiveShare * 100).roundToInt()}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun SelectedRegionCard(
    region: MindMapRegion,
    onGrow: () -> Unit,
    onShrink: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "${region.category.emoji} ${region.category.displayName}",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Şu anki pay: %${(region.effectiveShare * 100).roundToInt()}" +
                    if (!region.category.isResearchBacked) " (tahmini ortalama)" else " (araştırma ortalaması)",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            Row {
                OutlinedButton(onClick = onShrink) { Text("– Küçült") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onGrow) { Text("+ Büyütmeye çalış") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onDismiss) { Text("Kapat") }
            }
        }
    }
}

/** Elle taşınmamış kategoriler için varsayılan konum: beyin görünümündeki 3x3 lob ızgarasıyla aynı hücre. */
private fun defaultPositionFraction(category: ThoughtCategory): Pair<Float, Float> {
    val index = category.ordinal
    val col = index % 3
    val row = index / 3
    return Pair((col + 0.5f) / 3f, (row + 0.5f) / 3f)
}

private fun categoryColor(category: ThoughtCategory, scheme: ColorScheme): Color = when (category) {
    ThoughtCategory.BODY_SENSES -> scheme.primaryContainer
    ThoughtCategory.WORK -> scheme.secondaryContainer
    ThoughtCategory.FOOD -> scheme.tertiaryContainer
    ThoughtCategory.RELATIONSHIPS -> scheme.errorContainer
    ThoughtCategory.LEISURE -> scheme.primary
    ThoughtCategory.PHONE_SOCIAL -> scheme.secondary
    ThoughtCategory.CHORES_MONEY -> scheme.tertiary
    ThoughtCategory.FUTURE_WORRY -> scheme.surfaceVariant
    ThoughtCategory.OTHER -> scheme.outlineVariant
}
