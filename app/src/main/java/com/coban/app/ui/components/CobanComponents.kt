package com.coban.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coban.app.ui.theme.CobanColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------------------------
// Arka plan
// ---------------------------------------------------------------------------------------------

private class StarSpec(val x: Float, val y: Float, val radius: Float, val phase: Float)

/**
 * Bütün ekranların altındaki canlı gece gökyüzü: yavaşça süzülen üç aurora ışığı ve göz kırpan
 * yıldızlar. Animasyon değerleri yalnızca çizim aşamasında okunur, böylece her karede
 * recomposition değil sadece yeniden çizim olur.
 */
@Composable
fun CobanBackground(
    modifier: Modifier = Modifier,
    accent: Color = CobanColors.Meadow,
    content: @Composable BoxScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "sky")
    val drift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing)),
        label = "drift"
    )
    val twinkle = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5_000, easing = LinearEasing)),
        label = "twinkle"
    )
    val animatedAccent by animateColorAsState(accent, tween(900), label = "accent")
    val stars = remember {
        val random = Random(42)
        List(80) { StarSpec(random.nextFloat(), random.nextFloat() * 0.8f, 0.5f + random.nextFloat() * 1.3f, random.nextFloat()) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CobanColors.NightDeep, CobanColors.Night)))
            .drawBehind {
                val a = drift.value * 2 * PI
                fun glow(center: Offset, color: Color, radius: Float) = drawCircle(
                    brush = Brush.radialGradient(listOf(color, Color.Transparent), center = center, radius = radius),
                    radius = radius,
                    center = center
                )
                glow(
                    Offset(size.width * (0.2f + 0.18f * cos(a).toFloat()), size.height * (0.1f + 0.05f * sin(a).toFloat())),
                    animatedAccent.copy(alpha = 0.20f),
                    size.width * 0.85f
                )
                glow(
                    Offset(size.width * (0.9f - 0.12f * sin(a).toFloat()), size.height * (0.38f + 0.07f * cos(a).toFloat())),
                    CobanColors.Lavender.copy(alpha = 0.13f),
                    size.width * 0.75f
                )
                glow(
                    Offset(size.width * (0.3f + 0.1f * sin(a * 2).toFloat()), size.height * 0.95f),
                    CobanColors.Lantern.copy(alpha = 0.07f),
                    size.width * 0.7f
                )
                val t = twinkle.value
                stars.forEach { star ->
                    val wave = (sin((t + star.phase) * 2 * PI).toFloat() + 1f) / 2f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f + 0.5f * wave),
                        radius = star.radius * density,
                        center = Offset(star.x * size.width, star.y * size.height)
                    )
                }
            },
        content = content
    )
}

// ---------------------------------------------------------------------------------------------
// Etkileşim / giriş animasyonları
// ---------------------------------------------------------------------------------------------

/** Basılınca yaylanarak küçülen, ripple yerine fiziksel his veren tıklama. */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "press"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

/** Ekran açılırken öğelerin sırayla aşağıdan süzülerek gelmesi (staggered entrance). */
fun Modifier.entrance(index: Int = 0, distance: Dp = 28.dp): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(10) * 60L)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * distance.toPx()
    }
}

/** Sonsuz, hafif yukarı-aşağı süzülme (maskot / boş durum emojileri için). */
fun Modifier.floating(amplitude: Dp = 8.dp, periodMs: Int = 2600): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "float")
    val phase = transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs), RepeatMode.Reverse),
        label = "floatPhase"
    )
    graphicsLayer { translationY = phase.value * amplitude.toPx() }
}

// ---------------------------------------------------------------------------------------------
// Yüzeyler
// ---------------------------------------------------------------------------------------------

private val defaultGlassBorder = Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x0AFFFFFF)))

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    fill: Color = CobanColors.GlassFill,
    border: Brush = defaultGlassBorder,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.bouncyClickable(pressedScale = 0.98f, onClick = onClick) else Modifier)
            .clip(shape)
            .background(fill)
            .border(BorderStroke(1.dp, border), shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (navigation != null) {
            navigation()
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).entrance()) {
            eyebrow?.let {
                Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = CobanColors.Meadow)
                Spacer(Modifier.height(2.dp))
            }
            Text(title, style = MaterialTheme.typography.headlineLarge, color = CobanColors.TextPrimary)
            subtitle?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = CobanColors.TextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CobanColors.TextPrimary
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .clip(CircleShape)
            .background(CobanColors.GlassFill)
            .border(1.dp, CobanColors.GlassBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = CobanColors.TextMuted,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

// ---------------------------------------------------------------------------------------------
// Butonlar ve seçiciler
// ---------------------------------------------------------------------------------------------

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    brush: Brush = CobanColors.MeadowGradient,
    glowColor: Color = CobanColors.Meadow,
    contentColor: Color = CobanColors.Night,
    pulse: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    val glow = if (pulse) {
        val transition = rememberInfiniteTransition(label = "pulse")
        transition.animateFloat(10f, 26f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "glow").value
    } else 14f
    val alpha by animateFloatAsState(if (enabled) 1f else 0.45f, label = "enabledAlpha")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer { this.alpha = alpha }
            .bouncyClickable(enabled = enabled && !loading, onClick = onClick)
            .shadow(glow.dp, shape, ambientColor = glowColor, spotColor = glowColor)
            .clip(shape)
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.8f)) },
            label = "buttonContent"
        ) { isLoading ->
            if (isLoading) {
                CircularProgressIndicator(color = contentColor, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                Text(text, style = MaterialTheme.typography.titleMedium, color = contentColor)
            }
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CobanColors.TextPrimary,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .bouncyClickable(enabled = enabled, onClick = onClick)
            .clip(shape)
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.28f), shape)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
fun CobanChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = CobanColors.Meadow
) {
    val background by animateColorAsState(if (selected) accent.copy(alpha = 0.18f) else CobanColors.GlassFill, label = "chipBg")
    val borderColor by animateColorAsState(if (selected) accent.copy(alpha = 0.8f) else CobanColors.GlassBorder, label = "chipBorder")
    val textColor by animateColorAsState(if (selected) accent else CobanColors.TextSecondary, label = "chipText")
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .bouncyClickable(pressedScale = 0.92f, onClick = onClick)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = textColor)
    }
}

/** İçinde kayan tek bir parlak "hap" bulunan segment seçici (süre seçimi vb.). */
@Composable
fun <T> SegmentedPicker(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(CobanColors.GlassFill)
            .border(1.dp, CobanColors.GlassBorder, shape)
            .padding(5.dp)
    ) {
        val itemWidth = maxWidth / options.size
        val index = options.indexOf(selected).coerceAtLeast(0)
        val indicatorOffset by animateDpAsState(
            targetValue = itemWidth * index,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            label = "segment"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .fillMaxHeight()
                .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = CobanColors.Meadow, spotColor = CobanColors.Meadow)
                .clip(RoundedCornerShape(16.dp))
                .background(CobanColors.MeadowGradient)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selected
                val color by animateColorAsState(
                    if (isSelected) CobanColors.Night else CobanColors.TextSecondary,
                    label = "segmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
        }
    }
}

@Composable
fun cobanSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = CobanColors.Night,
    checkedTrackColor = CobanColors.Meadow,
    checkedBorderColor = CobanColors.Meadow,
    uncheckedThumbColor = CobanColors.TextSecondary,
    uncheckedTrackColor = CobanColors.GlassFill,
    uncheckedBorderColor = CobanColors.GlassBorder
)

@Composable
fun CobanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    isError: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        isError = isError,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(18.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CobanColors.Meadow,
            unfocusedBorderColor = CobanColors.GlassBorder,
            focusedLabelColor = CobanColors.Meadow,
            unfocusedLabelColor = CobanColors.TextMuted,
            cursorColor = CobanColors.Meadow,
            focusedContainerColor = CobanColors.GlassFill,
            unfocusedContainerColor = CobanColors.GlassFill,
            focusedTextColor = CobanColors.TextPrimary,
            unfocusedTextColor = CobanColors.TextPrimary
        ),
        modifier = modifier
    )
}

// ---------------------------------------------------------------------------------------------
// Veri gösterimi
// ---------------------------------------------------------------------------------------------

/**
 * Gradyanlı, ucu parlayan dairesel ilerleme halkası. [progress] değişince yay şeklinde
 * yumuşakça akar; [breathing] açıkken halkanın parıltısı nefes alır gibi büyüyüp küçülür.
 */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    colors: List<Color> = listOf(CobanColors.Meadow, CobanColors.Sky, CobanColors.Lavender, CobanColors.Meadow),
    trackColor: Color = Color.White.copy(alpha = 0.07f),
    breathing: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessVeryLow),
        label = "ring"
    )
    val transition = rememberInfiniteTransition(label = "ringGlow")
    val breath = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = if (breathing) 0.8f else 0.35f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "breath"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = size.minDimension - stroke * 2
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(colors.first().copy(alpha = 0.18f * breath.value), Color.Transparent),
                    center = center,
                    radius = diameter * 0.75f
                ),
                radius = diameter * 0.75f,
                center = center
            )
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (animated > 0f) {
                rotate(-90f, center) {
                    val sweep = 360f * animated
                    drawArc(
                        brush = Brush.sweepGradient(colors, center),
                        startAngle = 0f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    val angle = Math.toRadians(sweep.toDouble())
                    val head = Offset(
                        center.x + (diameter / 2f) * cos(angle).toFloat(),
                        center.y + (diameter / 2f) * sin(angle).toFloat()
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.9f * breath.value), Color.Transparent),
                            center = head,
                            radius = stroke * 1.8f
                        ),
                        radius = stroke * 1.8f,
                        center = head
                    )
                    drawCircle(Color.White, radius = stroke * 0.28f, center = head)
                }
            }
        }
        content()
    }
}

/** Değer değiştikçe rakamları yukarı/aşağı kaydırarak değiştiren sayaç. */
@Composable
fun AnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    color: Color = CobanColors.TextPrimary,
    suffix: String = ""
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            if (targetState > initialState) {
                (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
            } else {
                (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
            }
        },
        modifier = modifier,
        label = "number"
    ) { target ->
        Text("$target$suffix", style = style, color = color)
    }
}

@Composable
fun StatTile(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = CobanColors.Meadow,
    suffix: String = "",
    emoji: String? = null
) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            emoji?.let {
                Text(it, fontSize = 18.sp)
                Spacer(Modifier.width(6.dp))
            }
            AnimatedNumber(value = value, style = MaterialTheme.typography.headlineMedium, color = accent, suffix = suffix)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = CobanColors.TextSecondary)
    }
}

/** Arkasında yumuşak bir ışık halesi olan, süzülen büyük emoji. */
@Composable
fun GlowEmoji(emoji: String, modifier: Modifier = Modifier, size: Dp = 96.dp, glow: Color = CobanColors.Meadow) {
    Box(modifier = modifier.size(size * 1.6f).floating(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                Brush.radialGradient(listOf(glow.copy(alpha = 0.35f), Color.Transparent)),
                radius = this.size.minDimension / 2f
            )
        }
        Text(emoji, fontSize = (size.value * 0.62f).sp)
    }
}

@Composable
fun EmptyState(
    emoji: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    glow: Color = CobanColors.Meadow,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlowEmoji(emoji, glow = glow, modifier = Modifier.entrance(0))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = CobanColors.TextPrimary, modifier = Modifier.entrance(1))
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = CobanColors.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.entrance(2)
        )
        action?.let {
            Spacer(Modifier.height(24.dp))
            Box(Modifier.entrance(3)) { it() }
        }
    }
}
