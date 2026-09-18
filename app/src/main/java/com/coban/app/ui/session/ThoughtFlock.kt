package com.coban.app.ui.session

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.coban.app.domain.model.Thought
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BrainBackdrop(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val random = Random(42)
        val nodes = List(10) {
            Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        }
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                if (random.nextFloat() < 0.25f) {
                    drawLine(
                        color = color.copy(alpha = 0.08f),
                        start = nodes[i],
                        end = nodes[j],
                        strokeWidth = 2f
                    )
                }
            }
        }
        nodes.forEach { center ->
            drawCircle(color = color.copy(alpha = 0.10f), radius = 26f, center = center, style = Stroke(width = 3f))
        }
    }
}

@Composable
fun ThoughtFlock(thoughts: List<Thought>, modifier: Modifier = Modifier) {
    if (thoughts.isEmpty()) return
    var selected by remember { mutableStateOf<Thought?>(null) }
    val density = LocalDensity.current
    val infiniteTransition = rememberInfiniteTransition(label = "flock")

    Box(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.matchParentSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            thoughts.take(18).forEachIndexed { index, thought ->
                val random = remember(thought.id) { Random(thought.id * 31 + index) }
                val baseY = remember(thought.id) { random.nextFloat() * 0.8f }
                val durationMs = remember(thought.id) { 14000 + random.nextInt(10000) }
                val startDelay = remember(thought.id) { random.nextInt(6000) }
                val amplitude = remember(thought.id) { 12f + random.nextInt(18) }
                val direction = remember(thought.id) { if (random.nextBoolean()) 1 else -1 }

                val progress by infiniteTransition.animateFloatLoop(durationMs, startDelay)

                val sheepSizePx = with(density) { 28.dp.toPx() }
                val travel = widthPx + sheepSizePx * 2
                val x = if (direction == 1) {
                    (progress * travel) - sheepSizePx
                } else {
                    widthPx - (progress * travel) + sheepSizePx
                }
                val y = (baseY * heightPx) + sin(progress * 2 * Math.PI * 2).toFloat() * amplitude

                Box(
                    modifier = Modifier
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .clickable { selected = thought }
                ) {
                    Text(text = "🐑", style = MaterialTheme.typography.headlineSmall)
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
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}
