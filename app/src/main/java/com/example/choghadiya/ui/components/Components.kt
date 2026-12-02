package com.example.choghadiya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.choghadiya.model.MuhuratIconStyle
import com.example.choghadiya.model.Quality
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbsUpDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.choghadiya.R
import com.example.choghadiya.model.Tone
import com.example.choghadiya.ui.theme.AppTheme

@Composable
fun AppLogo(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Image(
        painter = painterResource(R.drawable.ic_app_logo),
        contentDescription = stringResource(R.string.cd_app_logo),
        modifier = modifier.size(size)
    )
}

@Composable
fun toneColor(tone: Tone): Color = when (tone) {
    Tone.GOOD -> AppTheme.palette.good
    Tone.NEUTRAL -> AppTheme.palette.neutral
    Tone.BAD -> AppTheme.palette.bad
}

/** Badge colour per quality: Amrit dark green, Shubh/Labh olive, Char grey, the rest red. */
@Composable
fun qualityColor(quality: Quality): Color = when (quality) {
    Quality.BEST -> AppTheme.palette.best
    Quality.GOOD, Quality.GAIN -> AppTheme.palette.good
    Quality.NEUTRAL -> AppTheme.palette.neutral
    else -> AppTheme.palette.bad
}

/**
 * Caps the user's font scale for compact, fixed header elements (banner, date bar, tabs) so
 * they stay legible at very large system font sizes; scrolling content keeps the full scale.
 */
@Composable
fun CappedFontScale(max: Float = 1.3f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(max)),
        content = content
    )
}

/** Small lit diya shown on Choghadiya badges (decorative). */
@Composable
fun DiyaIcon(modifier: Modifier = Modifier, height: Dp = 22.dp) {
    Image(
        painter = painterResource(R.drawable.ic_diya),
        contentDescription = null,
        modifier = modifier.size(width = height * 0.83f, height = height)
    )
}

/**
 * Badge icon chosen in Settings → Choghadiya Muhurat Icon.
 * Traditional: lit diya. Modern: thumbs up (good), thumbs up/down (neutral), thumbs down (bad).
 */
@Composable
fun MuhuratIcon(quality: Quality, style: MuhuratIconStyle, height: Dp = 22.dp) {
    when (style) {
        MuhuratIconStyle.TRADITIONAL -> DiyaIcon(height = height)
        MuhuratIconStyle.MODERN -> Icon(
            imageVector = when (quality.tone) {
                Tone.GOOD -> Icons.Rounded.ThumbUp
                Tone.NEUTRAL -> Icons.Rounded.ThumbsUpDown
                Tone.BAD -> Icons.Rounded.ThumbDown
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(height)
        )
    }
}

/**
 * Rahu Kaal marker: the astrological symbol of Rahu (☊, the Moon's ascending node) in gold
 * on an indigo medallion with a gold rim.
 */
@Composable
fun RahuMarker(contentDescription: String?, size: Dp = 24.dp) {
    val base = AppTheme.palette.rahu
    Canvas(
        modifier = Modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        val s = this.size.minDimension
        val c = center
        drawCircle(
            brush = Brush.radialGradient(listOf(lerp(base, Color.White, 0.25f), base, lerp(base, Color.Black, 0.25f)), center = c, radius = s / 2),
            radius = s / 2
        )
        drawCircle(color = Gold, radius = s / 2 - s * 0.04f, style = Stroke(width = s * 0.06f))
        // ☊: an arch whose feet end in small rings.
        val w = s * 0.085f
        val r = s * 0.2f
        val arcCenter = Offset(c.x, c.y - s * 0.02f)
        drawArc(
            color = Gold,
            startAngle = 160f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(arcCenter.x - r, arcCenter.y - r),
            size = Size(2 * r, 2 * r),
            style = Stroke(width = w, cap = StrokeCap.Round)
        )
        val foot = s * 0.075f
        for (sign in listOf(-1f, 1f)) {
            val angle = Math.toRadians(if (sign < 0) 160.0 else 20.0)
            val end = Offset(arcCenter.x + r * cos(angle).toFloat(), arcCenter.y + r * sin(angle).toFloat())
            drawCircle(color = Gold, radius = foot, center = Offset(end.x, end.y + foot * 0.9f), style = Stroke(width = w * 0.8f))
        }
    }
}

/**
 * Vaar Vela / Kaal Vela / Kaal Ratri marker: a red hexagonal caution badge with a white rim
 * and a white cross ("avoid").
 */
@Composable
fun VelaMarker(contentDescription: String?, size: Dp = 24.dp) {
    val red = AppTheme.palette.bad
    Canvas(
        modifier = Modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        val s = this.size.minDimension
        val c = center
        fun hexagon(radius: Float) = Path().apply {
            for (i in 0 until 6) {
                val a = Math.toRadians(60.0 * i - 90.0)
                val x = c.x + radius * cos(a).toFloat()
                val y = c.y + radius * sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(hexagon(s / 2), color = Color.White)
        drawPath(
            hexagon(s / 2 - s * 0.08f),
            brush = Brush.verticalGradient(listOf(lerp(red, Color.White, 0.18f), lerp(red, Color.Black, 0.22f)))
        )
        val d = s * 0.17f
        val stroke = s * 0.11f
        drawLine(Color.White, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(c.x + d, c.y - d), Offset(c.x - d, c.y + d), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/**
 * Animated sand timer for the running Choghadiya: sand drains from the upper bulb into the
 * lower one, then the glass turns over and starts again.
 */
@Composable
fun AnimatedHourglass(
    contentDescription: String?,
    size: Dp = 20.dp,
    frameColor: Color = AppTheme.palette.accent,
    sandColor: Color = Color(0xFFE59A1F)
) {
    // 10 updates per second (32 steps per 3.2 s cycle) instead of every display frame: the sand
    // still visibly drains and the glass turns, but the screen is not repainted 60+ times a
    // second, which kept slow GPUs busy and delayed touch input. Pauses in the background,
    // because withFrameNanos only resumes while the window is drawing.
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(100)
            withFrameNanos { }
            step = (step + 1) % HOURGLASS_STEPS
        }
    }
    val t = step / HOURGLASS_STEPS.toFloat()
    Canvas(
        modifier = Modifier
            .size(size)
            // Own drawing layer: each animation frame repaints only this small icon, not the screen.
            .graphicsLayer()
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        val s = this.size.minDimension
        val flipStart = 0.82f
        val progress = (t / flipStart).coerceAtMost(1f)          // 0 → 1 while the sand runs
        val angle = if (t < flipStart) 0f else (t - flipStart) / (1f - flipStart) * 180f
        rotate(angle, pivot = center) {
            val x0 = (this.size.width - s) / 2
            val y0 = (this.size.height - s) / 2
            fun p(x: Float, y: Float) = Offset(x0 + x * s, y0 + y * s)
            val glass = Path().apply {
                moveTo(p(0.25f, 0.15f).x, p(0.25f, 0.15f).y)
                lineTo(p(0.75f, 0.15f).x, p(0.75f, 0.15f).y)
                lineTo(p(0.54f, 0.5f).x, p(0.54f, 0.5f).y)
                lineTo(p(0.75f, 0.85f).x, p(0.75f, 0.85f).y)
                lineTo(p(0.25f, 0.85f).x, p(0.25f, 0.85f).y)
                lineTo(p(0.46f, 0.5f).x, p(0.46f, 0.5f).y)
                close()
            }
            drawPath(glass, color = sandColor.copy(alpha = 0.12f))
            // Upper sand: shrinking triangle resting on the neck.
            val topH = (1f - progress) * 0.3f
            if (topH > 0.01f) {
                val y = 0.48f - topH
                val hw = topH * (0.23f / 0.33f)
                drawPath(Path().apply {
                    moveTo(p(0.5f - hw, y).x, p(0.5f - hw, y).y)
                    lineTo(p(0.5f + hw, y).x, p(0.5f + hw, y).y)
                    lineTo(p(0.5f, 0.48f).x, p(0.5f, 0.48f).y)
                    close()
                }, color = sandColor)
            }
            // Lower sand: growing mound.
            val pile = progress * 0.24f
            if (pile > 0.01f) {
                drawPath(Path().apply {
                    moveTo(p(0.3f, 0.83f).x, p(0.3f, 0.83f).y)
                    lineTo(p(0.7f, 0.83f).x, p(0.7f, 0.83f).y)
                    lineTo(p(0.5f, 0.83f - pile).x, p(0.5f, 0.83f - pile).y)
                    close()
                }, color = sandColor)
            }
            if (t < flipStart) {
                drawLine(sandColor, p(0.5f, 0.5f), p(0.5f, 0.83f - pile), strokeWidth = s * 0.035f)
            }
            drawPath(glass, color = frameColor, style = Stroke(width = s * 0.06f, join = StrokeJoin.Round))
            drawRoundRect(frameColor, topLeft = p(0.17f, 0.06f), size = Size(0.66f * s, 0.09f * s), cornerRadius = CornerRadius(s * 0.04f))
            drawRoundRect(frameColor, topLeft = p(0.17f, 0.85f), size = Size(0.66f * s, 0.09f * s), cornerRadius = CornerRadius(s * 0.04f))
        }
    }
}

/**
 * Decorative "Choghadiya" wordmark for the home bar and the menu header: bold serif italic in
 * a cream-to-gold gradient with a soft shadow and a red-gold swash underline. Works for every
 * script, because it only styles the localized app name.
 */
@Composable
fun BrandTitle(
    text: String,
    modifier: Modifier = Modifier,
    textSize: Dp = 23.dp,
    onLightBackground: Boolean = false
) {
    // Logo text: fixed size, so it never gets cut off at large system font sizes.
    val fontSize = with(LocalDensity.current) { textSize.toSp() }
    val textBrush = if (onLightBackground) {
        Brush.verticalGradient(listOf(Color(0xFF6B3508), Color(0xFF421E02)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFCEF), Color(0xFFFFE3A3)))
    }
    val textShadow = if (onLightBackground) {
        Shadow(color = Color(0x285A2E08), offset = Offset(1f, 1.5f), blurRadius = 2f)
    } else {
        Shadow(color = Color(0x66000000), offset = Offset(1.5f, 2f), blurRadius = 3f)
    }
    androidx.compose.foundation.text.BasicText(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        // Narrow phones / long names (e.g. Tamil, Santali): shrink to fit instead of cutting the name.
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
            minFontSize = fontSize * 0.6f,
            maxFontSize = fontSize,
            stepSize = 0.5.sp
        ),
        style = TextStyle(
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = 0.4.sp,
            brush = textBrush,
            shadow = textShadow
        ),
        modifier = modifier
            .padding(bottom = 5.dp)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Tapered brush stroke: thin at both ends, about 3 dp thick in the middle.
                val swash = Path().apply {
                    moveTo(w * 0.03f, h - 0.5.dp.toPx())
                    quadraticTo(w * 0.45f, h + 7.5.dp.toPx(), w * 0.99f, h - 3.dp.toPx())
                    quadraticTo(w * 0.47f, h + 1.5.dp.toPx(), w * 0.03f, h - 0.5.dp.toPx())
                    close()
                }
                drawPath(swash, brush = Brush.horizontalGradient(listOf(Color(0xFFC62828), Color(0xFFE53935), Color(0xFFFFC04D))))
            }
    )
}

private val Gold = Color(0xFFFFD54F)

private const val HOURGLASS_STEPS = 32

/** Material icon filled with a diagonal colour gradient (used for menu and settings icons). */
@Composable
fun GradientIcon(
    imageVector: ImageVector,
    colors: List<Color>,
    size: Dp = 26.dp,
    contentDescription: String? = null
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val brush = Brush.linearGradient(colors, start = Offset.Zero, end = Offset(this.size.width, this.size.height))
                onDrawWithContent {
                    drawContent()
                    drawRect(brush, blendMode = BlendMode.SrcAtop)
                }
            }
    )
}

/** Colour pairs for the gradient icons, chosen to suit each feature. */
object IconGradients {
    val settings = listOf(Color(0xFF5C6BC0), Color(0xFF1E88E5))
    val today = listOf(Color(0xFF43A047), Color(0xFF9CCC65))
    val chooseDate = listOf(Color(0xFF8E24AA), Color(0xFFE91E63))
    val city = listOf(Color(0xFFE53935), Color(0xFFFF9800))
    val share = listOf(Color(0xFF00897B), Color(0xFF7E57C2))
    val exit = listOf(Color(0xFF6D4C41), Color(0xFFC62828))
    val language = listOf(Color(0xFF1E88E5), Color(0xFF26C6DA))
    val theme = listOf(Color(0xFFAB47BC), Color(0xFFFF7043))
    val clock = listOf(Color(0xFF8D6E63), Color(0xFFFFA000))
    val sunrise = listOf(Color(0xFFFFB300), Color(0xFFE64A19))
    val citySearch = listOf(Color(0xFF43A047), Color(0xFF1E88E5))
    val addCity = listOf(Color(0xFFFF7043), Color(0xFFD32F2F))
}

/** Small pill label, e.g. "Rahu Kaal", "Kaal Vela", "Now". */
@Composable
fun StatusChip(
    text: String,
    color: Color,
    icon: ImageVector? = null,
    filled: Boolean = false
) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .then(if (filled) Modifier.background(color, shape) else Modifier.border(1.dp, color, shape))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (filled) Color.White else color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (filled) Color.White else color,
            maxLines = 1
        )
    }
}

@Composable
fun NowChip() = StatusChip(
    text = stringResource(R.string.chip_now),
    color = AppTheme.palette.accent,
    icon = Icons.Rounded.HourglassTop,
    filled = true
)

@Composable
fun AvoidChip(text: String) = StatusChip(text = text, color = AppTheme.palette.warning, icon = Icons.Rounded.Block)

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = AppTheme.palette.accent,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 6.dp)
    )
}

@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = AppTheme.palette.accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AppTheme.palette.textPrimary)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        when {
            trailing != null -> trailing()
            onClick != null -> Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = AppTheme.palette.textSecondary
            )
        }
    }
}

/** Radio-button list dialog used by the settings screen. */
@Composable
fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedIdx = options.indexOfFirst { it.first == selected }
    val initialIndex = if (selectedIdx >= 8) (selectedIdx - 4).coerceAtLeast(0) else 0
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .selectableGroup()
                    .heightIn(max = 420.dp)
            ) {
                items(options, key = { it.first.toString() }) { (value, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = value == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(value) }
                            )
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (value == selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) } }
    )
}
