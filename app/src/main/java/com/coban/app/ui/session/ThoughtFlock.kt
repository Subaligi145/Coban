package com.coban.app.ui.session

import android.graphics.Region
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val LOBE_GRID_SIZE = 3 // 3x3 = ThoughtCategory.entries.size (9)

/**
 * Kıvrımlı (gyrus/sulcus) bir beyin siluetine benzeyen kapalı bir yol üretir. Önceki sürüm
 * neredeyse düz bir oval çiziyordu ve çok soluk boyandığı için "beyin" olarak okunmuyordu;
 * burada hem kenarda daha sık, belirgin lob çıkıntıları (yüksek frekanslı sinüs modülasyonu)
 * hem de üstte iki yarım küreyi ayıran net bir girinti var.
 */
private fun buildBlobPath(width: Float, height: Float, seed: Long, scale: Float): Path {
    val random = Random(seed)
    val cx = width / 2f
    val cy = height / 2f
    val baseRx = width * 0.44f * scale
    val baseRy = height * 0.34f * scale
    val pointCount = 36
    val lobeFrequency = 9.0
    val lobePhase = random.nextDouble() * 2 * Math.PI
    val points = List(pointCount) { i ->
        val angle = (i.toFloat() / pointCount) * (2 * Math.PI)
        // Üstte iki lob hissi vermek için üst yarımda belirgin bir girinti (boyuna yarık).
        val lobeDip = if (sin(angle) < -0.15) 0.82f else 1f
        // Kenar boyunca tekrar eden küçük çıkıntılar: gerçek bir beyin yüzeyindeki
        // girus (kıvrım) tümseklerini andıran dalgalanma.
        val scallop = 1f + 0.09f * sin(angle * lobeFrequency + lobePhase).toFloat()
        val jitter = 0.95f + random.nextFloat() * 0.08f
        val r = lobeDip * scallop * jitter
        Offset(
            x = cx + (cos(angle) * baseRx * r).toFloat(),
            y = cy + (sin(angle) * baseRy * r).toFloat()
        )
    }
    val path = Path()
    val start = Offset((points[0].x + points.last().x) / 2f, (points[0].y + points.last().y) / 2f)
    path.moveTo(start.x, start.y)
    for (i in points.indices) {
        val current = points[i]
        val next = points[(i + 1) % points.size]
        val mid = Offset((current.x + next.x) / 2f, (current.y + next.y) / 2f)
        path.quadraticTo(current.x, current.y, mid.x, mid.y)
    }
    path.close()
    return path
}

private fun regionOf(path: Path, width: Float, height: Float): Region {
    val region = Region()
    val clip = Region(0, 0, width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
    region.setPath(path.asAndroidPath(), clip)
    return region
}

private fun sampleInside(region: Region, width: Float, height: Float, seed: Long): Offset {
    val random = Random(seed)
    repeat(40) {
        val x = random.nextFloat() * width
        val y = random.nextFloat() * height
        if (region.contains(x.roundToInt(), y.roundToInt())) return Offset(x, y)
    }
    return Offset(width / 2f, height / 2f)
}

/** Beyni [ThoughtCategory] sayısı kadar (3x3) hücreye bölen ızgaradaki bir hücrenin sınırları. */
private fun lobeCellBounds(index: Int, width: Float, height: Float): android.graphics.Rect {
    val col = index % LOBE_GRID_SIZE
    val row = index / LOBE_GRID_SIZE
    val cellW = width / LOBE_GRID_SIZE
    val cellH = height / LOBE_GRID_SIZE
    return android.graphics.Rect(
        (col * cellW).roundToInt(),
        (row * cellH).roundToInt(),
        ((col + 1) * cellW).roundToInt(),
        ((row + 1) * cellH).roundToInt()
    )
}

/** Beyin bölgesiyle bir lobun ızgara hücresinin kesişimi; kategoriye ait koyunlar bu alanda otlar. */
private fun lobeRegion(brainRegion: Region, index: Int, width: Float, height: Float): Region {
    val cell = lobeCellBounds(index, width, height)
    return Region(brainRegion).apply { op(cell, Region.Op.INTERSECT) }
}

@Composable
fun BrainBackdrop(modifier: Modifier = Modifier, showLobes: Boolean = true) {
    val textPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 34f
        }
    }

    // Gerçek, döndürülebilir bir 3D beyin modeli (Blender'da prosedürel olarak
    // üretildi, bkz. app/src/main/assets/models/brain.glb) arka planı oluşturur;
    // kategori ızgarası ve emoji etiketleri onun üstüne şeffaf bir katman olarak
    // çizilir (koyunların otladığı 2D bölge hesaplaması bu ızgarayla eşleşir).
    Box(modifier = modifier) {
        Brain3DBackdrop(modifier = Modifier.matchParentSize())

        if (showLobes) {
            Canvas(modifier = Modifier.matchParentSize()) {
                for (col in 1 until LOBE_GRID_SIZE) {
                    val x = size.width / LOBE_GRID_SIZE * col
                    drawLine(Color.White.copy(alpha = 0.12f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 2f)
                }
                for (row in 1 until LOBE_GRID_SIZE) {
                    val y = size.height / LOBE_GRID_SIZE * row
                    drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
                }
                ThoughtCategory.entries.forEachIndexed { index, category ->
                    val cell = lobeCellBounds(index, size.width, size.height)
                    drawContext.canvas.nativeCanvas.drawText(
                        category.emoji,
                        cell.exactCenterX(),
                        cell.exactCenterY(),
                        textPaint
                    )
                }
            }
        }
    }
}

@Composable
fun ThoughtFlock(
    thoughts: List<Thought>,
    modifier: Modifier = Modifier,
    onThoughtObserved: (Thought) -> Unit = {}
) {
    if (thoughts.isEmpty()) return
    var selected by remember { mutableStateOf<Thought?>(null) }
    val density = LocalDensity.current
    val infiniteTransition = rememberInfiniteTransition(label = "flock")

    Box(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.matchParentSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            // Koyunların otladığı alan: aynı beyin siluetinin biraz içeri çekilmiş hâli,
            // böylece gezinme yarıçapıyla birlikte hep görsel şeklin içinde kalırlar.
            val homeRegion = remember(widthPx, heightPx) {
                if (widthPx <= 0f || heightPx <= 0f) null
                else regionOf(buildBlobPath(widthPx, heightPx, seed = 7L, scale = 0.72f), widthPx, heightPx)
            }
            // Her kategori kendi lobunda otlar: aynı otlak alanı, kategori ızgara hücresiyle kesişimi.
            val lobeRegions = remember(homeRegion, widthPx, heightPx) {
                homeRegion?.let { region ->
                    ThoughtCategory.entries.indices.map { index -> lobeRegion(region, index, widthPx, heightPx) }
                }
            }

            if (homeRegion != null && lobeRegions != null) {
                thoughts.take(18).forEachIndexed { index, thought ->
                    val random = remember(thought.id) { Random(thought.id * 31 + index) }
                    val categoryRegion = lobeRegions[thought.category.ordinal]
                    val home = remember(thought.id, widthPx, heightPx) {
                        sampleInside(categoryRegion, widthPx, heightPx, seed = thought.id * 17 + 3)
                    }
                    val wanderRadiusDp = remember(thought.id) { 10 + random.nextInt(10) }
                    val wanderRadiusPx = with(density) { wanderRadiusDp.dp.toPx() }
                    val periodXMs = remember(thought.id) { 6000 + random.nextInt(4000) }
                    val periodYMs = remember(thought.id) { 4000 + random.nextInt(3000) }
                    val bobPeriodMs = remember(thought.id) { 700 + random.nextInt(300) }
                    val startDelay = remember(thought.id) { random.nextInt(3000) }
                    val breathePeriodMs = remember(thought.id) { 1800 + random.nextInt(800) }

                    val phaseX by infiniteTransition.animateFloatLoop(periodXMs, startDelay)
                    val phaseY by infiniteTransition.animateFloatLoop(periodYMs, startDelay)
                    val bobPhase by infiniteTransition.animateFloatLoop(bobPeriodMs, startDelay)
                    val breathePhase by infiniteTransition.animateFloatLoop(breathePeriodMs, startDelay)

                    val x = home.x + sin(phaseX * 2 * Math.PI).toFloat() * wanderRadiusPx
                    val y = home.y + cos(phaseY * 2 * Math.PI).toFloat() * (wanderRadiusPx * 0.7f) -
                        (kotlin.math.abs(sin(bobPhase * 2 * Math.PI)).toFloat() * with(density) { 3.dp.toPx() })
                    val rotation = sin(bobPhase * 2 * Math.PI).toFloat() * 8f
                    val scale = 1f + sin(breathePhase * 2 * Math.PI).toFloat() * 0.06f

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                            .graphicsLayer(
                                rotationZ = rotation,
                                scaleX = scale,
                                scaleY = scale
                            )
                            .clickable {
                                selected = thought
                                onThoughtObserved(thought)
                            }
                    ) {
                        // Hazır (sabit) fikirler koyun, kullanıcının kendi eklediği fikirler koç olarak görünür.
                        Text(text = if (thought.isBuiltIn) "🐑" else "🐏", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
        }

        selected?.let { thought ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            ) {
                ThoughtBubble(text = thought.text, onDismiss = { selected = null })
            }
        }
    }
}

@Composable
private fun InfiniteTransition.animateFloatLoop(durationMs: Int, delayMs: Int) = animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = durationMs, delayMillis = delayMs, easing = LinearEasing),
        repeatMode = RepeatMode.Restart
    ),
    label = "sheep"
)

@Composable
private fun ThoughtBubble(text: String, onDismiss: () -> Unit) {
    LaunchedEffect(text) {
        delay(2500)
        onDismiss()
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(com.coban.app.ui.theme.CobanColors.NightRaised.copy(alpha = 0.92f))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}
