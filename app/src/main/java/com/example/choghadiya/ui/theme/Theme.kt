package com.example.choghadiya.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.sin
import com.example.choghadiya.model.ThemeMode

val LocalAppPalette = staticCompositionLocalOf { LightPalette }

/** Shortcut: `AppTheme.palette.header` etc. */
object AppTheme {
    val palette: AppPalette
        @Composable @ReadOnlyComposable get() = LocalAppPalette.current
}

/** True for the Classic (parchment) theme. */
val AppPalette.isClassic: Boolean get() = !isDark && header == LightPalette.header && background == LightPalette.background

/**
 * Classic theme: parchment that is light in the middle and darker towards the edges, with a
 * faint paper grain. Other themes use their flat background colour.
 */
@Composable
fun Modifier.parchmentBackground(): Modifier {
    val palette = AppTheme.palette
    if (!palette.isClassic) return background(palette.background)
    return drawWithCache {
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        if (width <= 0 || height <= 0) return@drawWithCache onDrawBehind { }
        // Performance: the parchment, grain and watermark are painted ONCE into a half-resolution
        // image (soft artwork, so the scaling is invisible) and that image is reused for every
        // frame. Redrawing thousands of shapes per frame made the window miss its first frame
        // (app "not responding" at start-up) and wasted battery while the timer animates.
        val bw = (width * CACHE_SCALE).roundToInt().coerceAtLeast(1)
        val bh = (height * CACHE_SCALE).roundToInt().coerceAtLeast(1)
        val image = ImageBitmap(bw, bh)
        CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(bw.toFloat(), bh.toFloat())) {
            drawClassicArtwork()
        }
        onDrawBehind {
            drawImage(image, dstSize = IntSize(width, height), filterQuality = FilterQuality.Low)
        }
    }
}

private const val CACHE_SCALE = 0.5f

/** Draws the Classic parchment, paper grain, background pattern and mandala at this size. */
private fun DrawScope.drawClassicArtwork() {
    val brush = Brush.radialGradient(
        colorStops = arrayOf(0f to Color(0xFFFBF0C6), 0.55f to Color(0xFFF5DE98), 1f to Color(0xFFE6BF6C)),
        center = Offset(size.width / 2, size.height * 0.42f),
        radius = maxOf(size.width, size.height) * 0.78f
    )
    val grain = paperGrain(size, pixelsPerDot = 900f * CACHE_SCALE * CACHE_SCALE)
    val mark = mandalaWatermark(size)
    val pattern = backgroundPattern(size, mark.center, mark.radius)
    drawRect(brush)
    drawPoints(grain.first, PointMode.Points, Color(0x14774A12), strokeWidth = 2.2f * CACHE_SCALE)
    drawPoints(grain.second, PointMode.Points, Color(0x1FFFFFFF), strokeWidth = 2.6f * CACHE_SCALE)
    pattern.draw(this)
    mark.draw(this)
}

/**
 * Full-background watermark pattern for the Classic theme: a lattice of small 8-petal rosettes
 * with tiny diamonds between them, and quarter-mandala ornaments in the four corners. Each motif
 * is drawn twice – a light highlight slightly offset, then the darker ink – so it looks embossed.
 */
private class BackgroundPattern(
    val rosettes: Path,
    val rosetteCores: Path,
    val diamonds: Path,
    val corners: Path,
    val cornerDots: Path,
    val stroke: Float
) {
    private val ink = Color(0xFF9C5418)
    private val light = Color(0xFFFFFBEA)

    fun draw(scope: DrawScope) = with(scope) {
        val o = stroke * 1.1f
        translate(o, o) {
            drawPath(rosettes, light.copy(alpha = 0.35f), style = Stroke(width = stroke))
            drawPath(corners, light.copy(alpha = 0.4f), style = Stroke(width = stroke * 1.3f))
        }
        drawPath(rosettes, ink.copy(alpha = 0.055f), style = Stroke(width = stroke))
        drawPath(rosetteCores, ink.copy(alpha = 0.07f))
        drawPath(diamonds, light.copy(alpha = 0.45f))
        drawPath(corners, ink.copy(alpha = 0.075f), style = Stroke(width = stroke * 1.3f))
        drawPath(cornerDots, ink.copy(alpha = 0.08f))
    }
}

private fun backgroundPattern(size: Size, center: Offset, mandalaRadius: Float): BackgroundPattern {
    val short = minOf(size.width, size.height)
    val step = short / 5.2f
    val petal = step * 0.17f
    val stroke = short * 0.0026f
    val rosettes = Path()
    val cores = Path()
    val diamonds = Path()
    fun at(c: Offset, radius: Float, deg: Double) = Offset(
        c.x + radius * cos(Math.toRadians(deg)).toFloat(),
        c.y + radius * sin(Math.toRadians(deg)).toFloat()
    )
    fun diamond(path: Path, c: Offset, s: Float) {
        path.moveTo(c.x, c.y - s); path.lineTo(c.x + s, c.y); path.lineTo(c.x, c.y + s); path.lineTo(c.x - s, c.y); path.close()
    }
    var row = 0
    var y = step * 0.5f
    while (y < size.height + step) {
        var x = if (row % 2 == 0) step * 0.5f else step
        while (x < size.width + step) {
            val c = Offset(x, y)
            val clearOfMandala = (c - center).getDistance() > mandalaRadius * 1.08f
            if (clearOfMandala) {
                for (i in 0 until 8) {
                    val a = i * 45.0
                    val tip = at(c, petal, a)
                    val l = at(c, petal * 0.55f, a - 28)
                    val r = at(c, petal * 0.55f, a + 28)
                    rosettes.moveTo(c.x, c.y)
                    rosettes.quadraticTo(l.x, l.y, tip.x, tip.y)
                    rosettes.quadraticTo(r.x, r.y, c.x, c.y)
                }
                cores.addOval(androidx.compose.ui.geometry.Rect(c, petal * 0.16f))
            }
            val mid = Offset(x + step * 0.5f, y)
            if ((mid - center).getDistance() > mandalaRadius * 1.04f) diamond(diamonds, mid, step * 0.035f)
            x += step
        }
        y += step * 0.5f
        row++
    }

    // Quarter-mandala ornaments in the four corners.
    val corners = Path()
    val cornerDots = Path()
    val cr = short * 0.26f
    val origins = listOf(
        Offset(0f, 0f) to 0.0, Offset(size.width, 0f) to 90.0,
        Offset(size.width, size.height) to 180.0, Offset(0f, size.height) to 270.0
    )
    for ((o, start) in origins) {
        for (k in listOf(0.55f, 0.78f, 1f)) {
            val rad = cr * k
            corners.arcTo(androidx.compose.ui.geometry.Rect(o, rad), start.toFloat(), 90f, forceMoveTo = true)
        }
        for (i in 0..6) {
            val a = start + 7.5 + i * 12.5
            val base1 = at(o, cr * 0.55f, a - 5)
            val base2 = at(o, cr * 0.55f, a + 5)
            val tip = at(o, cr * 0.76f, a)
            val c1 = at(o, cr * 0.7f, a - 6)
            val c2 = at(o, cr * 0.7f, a + 6)
            corners.moveTo(base1.x, base1.y)
            corners.quadraticTo(c1.x, c1.y, tip.x, tip.y)
            corners.quadraticTo(c2.x, c2.y, base2.x, base2.y)
            val dot = at(o, cr * 0.89f, a)
            cornerDots.addOval(androidx.compose.ui.geometry.Rect(dot, short * 0.006f))
        }
        for (i in 0..3) {
            val inner = at(o, cr * 0.18f, start + 12 + i * 22)
            val outer = at(o, cr * 0.46f, start + 12 + i * 22)
            val ctl = at(o, cr * 0.36f, start + 22 + i * 22)
            corners.moveTo(inner.x, inner.y)
            corners.quadraticTo(ctl.x, ctl.y, outer.x, outer.y)
        }
    }
    return BackgroundPattern(rosettes, cores, diamonds, corners, cornerDots, stroke)
}

/**
 * Faint watermark for the Classic theme, built from the logo's motifs: a double ring with
 * 8 markers (the 8 Choghadiya), a 16-petal lotus and a diya in the middle.
 */
private class Watermark(
    val center: Offset,
    val radius: Float,
    val lotus: Path,
    val markers: Path,
    val diya: Path
) {
    private val ink = Color(0xFF9C5418)

    private val light = Color(0xFFFFFBEA)

    fun draw(scope: DrawScope) = with(scope) {
        val w = radius * 0.012f
        // Light highlight slightly offset, then the darker ink: an embossed, two-tone look.
        translate(w * 1.3f, w * 1.3f) {
            drawCircle(light.copy(alpha = 0.45f), radius, center, style = Stroke(width = w * 2.2f))
            drawCircle(light.copy(alpha = 0.35f), radius * 0.93f, center, style = Stroke(width = w))
            drawPath(lotus, light.copy(alpha = 0.4f), style = Stroke(width = w * 1.4f))
            drawPath(diya, light.copy(alpha = 0.35f))
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(light.copy(alpha = 0.35f), Color.Transparent), center = center, radius = radius * 0.42f),
            radius = radius * 0.42f,
            center = center
        )
        drawCircle(ink.copy(alpha = 0.07f), radius, center, style = Stroke(width = w * 2.2f))
        drawCircle(ink.copy(alpha = 0.05f), radius * 0.93f, center, style = Stroke(width = w))
        drawPath(markers, ink.copy(alpha = 0.07f))
        drawPath(lotus, ink.copy(alpha = 0.055f), style = Stroke(width = w * 1.4f))
        drawCircle(ink.copy(alpha = 0.045f), radius * 0.36f, center, style = Stroke(width = w))
        drawPath(diya, ink.copy(alpha = 0.06f))
    }
}

private fun mandalaWatermark(size: Size): Watermark {
    val c = Offset(size.width / 2, size.height * 0.5f)
    val r = minOf(size.width, size.height) * 0.42f
    fun polar(radius: Float, deg: Double) = Offset(
        c.x + radius * cos(Math.toRadians(deg)).toFloat(),
        c.y + radius * sin(Math.toRadians(deg)).toFloat()
    )
    val lotus = Path()
    for (i in 0 until 16) {
        val a = i * 22.5 - 90.0
        val base1 = polar(r * 0.42f, a - 10)
        val base2 = polar(r * 0.42f, a + 10)
        val tip = polar(r * 0.82f, a)
        val ctrl1 = polar(r * 0.7f, a - 11)
        val ctrl2 = polar(r * 0.7f, a + 11)
        lotus.moveTo(base1.x, base1.y)
        lotus.quadraticTo(ctrl1.x, ctrl1.y, tip.x, tip.y)
        lotus.quadraticTo(ctrl2.x, ctrl2.y, base2.x, base2.y)
    }
    val markers = Path()
    for (k in 0 until 8) {
        val a = k * 45.0 - 90.0
        val s = if (k % 2 == 0) r * 0.055f else r * 0.04f
        val p = polar(r, a)
        markers.moveTo(p.x, p.y - s); markers.lineTo(p.x + s, p.y)
        markers.lineTo(p.x, p.y + s); markers.lineTo(p.x - s, p.y); markers.close()
    }
    // Diya: flame above a shallow bowl.
    val u = r * 0.0058f
    fun q(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
    val diya = Path().apply {
        val f0 = q(0f, -42f); val fl = q(-11f, -10f); val fb = q(0f, 2f); val fr = q(11f, -10f)
        moveTo(f0.x, f0.y)
        quadraticTo(q(-13f, -22f).x, q(-13f, -22f).y, fl.x, fl.y)
        quadraticTo(q(-8f, 2f).x, q(-8f, 2f).y, fb.x, fb.y)
        quadraticTo(q(8f, 2f).x, q(8f, 2f).y, fr.x, fr.y)
        quadraticTo(q(13f, -22f).x, q(13f, -22f).y, f0.x, f0.y)
        close()
        val b1 = q(-30f, 8f); val b2 = q(30f, 8f)
        moveTo(b1.x, b1.y); lineTo(b2.x, b2.y)
        quadraticTo(q(26f, 32f).x, q(26f, 32f).y, q(0f, 32f).x, q(0f, 32f).y)
        quadraticTo(q(-26f, 32f).x, q(-26f, 32f).y, b1.x, b1.y)
        close()
        val s1 = q(-9f, 34f); moveTo(s1.x, s1.y); lineTo(q(9f, 34f).x, q(9f, 34f).y)
        lineTo(q(13f, 41f).x, q(13f, 41f).y); lineTo(q(-13f, 41f).x, q(-13f, 41f).y); close()
    }
    return Watermark(c, r, lotus, markers, diya)
}

/** Header (top bar, menu header): warm brown gradient for Classic, flat theme colour otherwise. */
@Composable
@ReadOnlyComposable
fun headerBrush(): Brush {
    val palette = AppTheme.palette
    return if (palette.isClassic) {
        Brush.verticalGradient(listOf(Color(0xFFC99A4E), Color(0xFFB07A31), Color(0xFF946024)))
    } else {
        SolidColor(palette.header)
    }
}

/** Deterministic speckles (dark, light) giving the parchment a subtle paper texture. */
private fun paperGrain(size: Size, pixelsPerDot: Float): Pair<List<Offset>, List<Offset>> {
    val random = java.util.Random(1987L)
    val count = ((size.width * size.height) / pixelsPerDot).toInt().coerceIn(0, 1500)
    val dark = List(count) { Offset(random.nextFloat() * size.width, random.nextFloat() * size.height) }
    val light = List(count / 2) { Offset(random.nextFloat() * size.width, random.nextFloat() * size.height) }
    return dark to light
}

@Composable
fun ChoghadiyaTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val p = when (themeMode) {
        ThemeMode.LIGHT -> LightPalette
        ThemeMode.RED -> RedPalette
        ThemeMode.GREEN -> GreenPalette
        ThemeMode.BLUE -> BluePalette
        ThemeMode.DARK -> DarkPalette
        ThemeMode.SYSTEM -> if (systemDark) DarkPalette else LightPalette
    }
    val dark = p.isDark
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.accent, onPrimary = p.background,
            primaryContainer = p.bar, onPrimaryContainer = p.onHeader,
            secondary = p.accent, onSecondary = p.onHeader,
            background = p.background, onBackground = p.textPrimary,
            surface = p.surface, onSurface = p.textPrimary,
            surfaceVariant = p.border, onSurfaceVariant = p.textSecondary,
            surfaceContainer = p.surface, surfaceContainerHigh = p.surface,
            surfaceContainerHighest = p.surface, surfaceContainerLow = p.background,
            secondaryContainer = p.currentRow, onSecondaryContainer = p.textPrimary,
            outline = p.textSecondary, outlineVariant = p.border, error = p.warning
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = p.onHeader,
            primaryContainer = p.bar, onPrimaryContainer = p.onHeader,
            secondary = p.accent, onSecondary = p.onHeader,
            background = p.background, onBackground = p.textPrimary,
            surface = p.surface, onSurface = p.textPrimary,
            surfaceVariant = p.border, onSurfaceVariant = p.textSecondary,
            surfaceContainer = p.surface, surfaceContainerHigh = p.surface,
            surfaceContainerHighest = p.surface, surfaceContainerLow = p.background,
            secondaryContainer = p.currentRow, onSecondaryContainer = p.textPrimary,
            outline = p.textSecondary, outlineVariant = p.border, error = p.warning
        )
    }
    CompositionLocalProvider(LocalAppPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
