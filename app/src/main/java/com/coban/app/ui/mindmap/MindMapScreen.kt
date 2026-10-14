package com.coban.app.ui.mindmap

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

private val MIN_BUBBLE = 44.dp
private val MAX_BUBBLE = 112.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindMapScreen(onBack: () -> Unit = {}, viewModel: MindMapViewModel = hiltViewModel()) {
    val regions by viewModel.regions.collectAsState()
    var selected by remember { mutableStateOf<ThoughtCategory?>(null) }
    // Sürükleme sırasında her karede güncellenen konum: kalıcı repository/Flow gidiş-dönüşünü
    // beklemeden 3D koyunun parmağı anlık takip etmesini sağlar (bkz. MindMapSheepScene).
    val liveFractions = remember { mutableStateMapOf<ThoughtCategory, Pair<Float, Float>>() }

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

                MindMapSheepScene(
                    regions = regions,
                    liveFractions = liveFractions,
                    selectedCategory = selected,
                    modifier = Modifier.fillMaxSize()
                )

                // Bir koyunun tam üzerine denk gelmeyen dokunuş/sürüklemeleri burada yutuyoruz;
                // aksi halde bu jestler altındaki 3D sahneye sızıp onun kamerasını sürüklermiş
                // gibi davranıyor (bkz. MindMapSheepScene) ve tüm sürü aynı anda kaymış gibi
                // görünüyor. Koyunların kendi pointerInput'ları önce çalıştığı için normal
                // sürükleme burada etkilenmiyor, sadece boşluğa denk gelen jestler yakalanıyor.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ -> change.consume() }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures {}
                        }
                ) {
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
                                    widthPx = widthPx,
                                    heightPx = heightPx,
                                    minRadiusPx = minRadiusPx,
                                    maxRadiusPx = maxRadiusPx,
                                    onSelect = { selected = region.category },
                                    onDrag = { x, y -> liveFractions[region.category] = x to y },
                                    onMoved = { x, y ->
                                        liveFractions[region.category] = x to y
                                        viewModel.move(region.category, x, y)
                                    }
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
                        onReset = { viewModel.resetToDefault(category) },
                        onDismiss = { selected = null }
                    )
                }
            }
        }
    }
}

/**
 * Görünmez bir dokunma/sürükleme hedefi: gerçek 3D koyun görseli [MindMapSheepScene] içinde,
 * bu Box'la aynı konum/boyut hesabını paylaşarak ayrı bir sahnede çiziliyor (bkz. o dosyadaki
 * açıklama). Burada sadece jest algılama var; parmak hareket ederken [onDrag] her karede,
 * bırakıldığında ise kalıcı kaydetmek için [onMoved] bir kez çağrılır.
 */
@Composable
private fun MindMapBubble(
    region: MindMapRegion,
    widthPx: Float,
    heightPx: Float,
    minRadiusPx: Float,
    maxRadiusPx: Float,
    onSelect: () -> Unit,
    onDrag: (x: Float, y: Float) -> Unit,
    onMoved: (x: Float, y: Float) -> Unit
) {
    val defaultX = remember(region.category) { defaultPositionFraction(region.category).first }
    val defaultY = remember(region.category) { defaultPositionFraction(region.category).second }

    var offset by remember(region.category, widthPx, heightPx, region.positionX, region.positionY) {
        mutableStateOf(
            Offset(
                (region.positionX ?: defaultX) * widthPx,
                (region.positionY ?: defaultY) * heightPx
            )
        )
    }

    val shareFraction = (region.effectiveShare / MindMapRegion.MAX_SHARE).coerceIn(0f, 1f)
    val radiusPx = minRadiusPx + (maxRadiusPx - minRadiusPx) * sqrt(shareFraction)
    val diameterDp = with(LocalDensity.current) { (radiusPx * 2).toDp() }

    Box(
        modifier = Modifier
            .offset { IntOffset((offset.x - radiusPx).roundToInt(), (offset.y - radiusPx).roundToInt()) }
            .size(diameterDp)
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
                    onDrag((offset.x / widthPx).coerceIn(0f, 1f), (offset.y / heightPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(region.category) {
                detectTapGestures { onSelect() }
            }
    )
}

@Composable
private fun SelectedRegionCard(
    region: MindMapRegion,
    onGrow: () -> Unit,
    onShrink: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAdjusted = region.manualShareOverride != null || region.positionX != null || region.positionY != null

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
            if (isAdjusted) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onReset) { Text("Varsayılana sıfırla") }
            }
        }
    }
}

/** Elle taşınmamış kategoriler için varsayılan konum: beyin görünümündeki 3x3 lob ızgarasıyla aynı hücre. */
fun defaultPositionFraction(category: ThoughtCategory): Pair<Float, Float> {
    val index = category.ordinal
    val col = index % 3
    val row = index / 3
    return Pair((col + 0.5f) / 3f, (row + 0.5f) / 3f)
}
