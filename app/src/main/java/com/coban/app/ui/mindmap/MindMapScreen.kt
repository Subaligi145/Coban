package com.coban.app.ui.mindmap

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.coban.app.ui.components.CircleIconButton
import com.coban.app.ui.components.GhostButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

@Composable
fun MindMapScreen(onBack: () -> Unit = {}, viewModel: MindMapViewModel = hiltViewModel()) {
    val regions by viewModel.regions.collectAsState()
    var selected by remember { mutableStateOf<ThoughtCategory?>(null) }
    // Sürükleme sırasında her karede güncellenen konum: kalıcı repository/Flow gidiş-dönüşünü
    // beklemeden 3D koyunun parmağı anlık takip etmesini sağlar (bkz. MindMapSheepScene).
    val liveFractions = remember { mutableStateMapOf<ThoughtCategory, Pair<Float, Float>>() }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            eyebrow = "Düşünce sürün",
            title = "Zihin Haritası",
            subtitle = "Tekrar eden düşüncelerin ne kadar yer kapladığını gösterir. Bir koyuna dokun ya da tutup taşı.",
            navigation = { CircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Geri", onBack) }
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .entrance(1)
                    .clip(RoundedCornerShape(30.dp))
                    .background(CobanColors.GlassFill)
                    .border(1.dp, CobanColors.GlassBorder, RoundedCornerShape(30.dp))
            ) {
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

            // Seçim kartı kaybolurken içeriği boşalmasın diye son seçilen bölgeyi tutuyoruz.
            val selectedRegion = selected?.let { category -> regions.find { it.category == category } }
            var lastRegion by remember { mutableStateOf<MindMapRegion?>(null) }
            if (selectedRegion != null) lastRegion = selectedRegion
            AnimatedVisibility(
                visible = selectedRegion != null,
                enter = fadeIn() + slideInVertically { it / 2 } + expandVertically(),
                exit = fadeOut() + slideOutVertically { it / 2 } + shrinkVertically()
            ) {
                lastRegion?.let { region ->
                    val category = region.category
                    SelectedRegionCard(
                        region = region,
                        onGrow = { viewModel.grow(category) },
                        onShrink = { viewModel.shrink(category) },
                        onReset = { viewModel.resetToDefault(category) },
                        onDismiss = { selected = null }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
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

    val share by animateFloatAsState(
        (region.effectiveShare / MindMapRegion.MAX_SHARE).coerceIn(0f, 1f),
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "share"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        fill = CobanColors.NightRaised.copy(alpha = 0.9f),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(region.category.emoji, fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    region.category.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CobanColors.TextPrimary
                )
                AnimatedContent(
                    targetState = (region.effectiveShare * 100).roundToInt(),
                    transitionSpec = {
                        val up = targetState > initialState
                        (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                            (slideOutVertically { if (up) -it else it } + fadeOut())
                    },
                    label = "sharePct"
                ) { pct ->
                    Text(
                        "Zihninin %$pct kadarı" +
                            if (!region.category.isResearchBacked) " · tahmini ortalama" else " · araştırma ortalaması",
                        style = MaterialTheme.typography.bodySmall,
                        color = CobanColors.TextSecondary
                    )
                }
            }
            CircleIconButton(Icons.Filled.Close, "Kapat", onDismiss)
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.07f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(share)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(CobanColors.Lavender, CobanColors.Sky)))
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("– Küçült", onClick = onShrink, color = CobanColors.Meadow, modifier = Modifier.weight(1f))
            GhostButton("+ Büyüt", onClick = onGrow, color = CobanColors.Lantern, modifier = Modifier.weight(1f))
        }
        AnimatedVisibility(visible = isAdjusted) {
            GhostButton(
                "Varsayılana sıfırla",
                onClick = onReset,
                color = CobanColors.TextMuted,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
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
