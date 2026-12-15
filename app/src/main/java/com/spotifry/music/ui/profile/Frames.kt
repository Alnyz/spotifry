package com.spotifry.music.ui.profile

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.spotifry.music.data.FrameId
import com.spotifry.music.ui.components.rememberStill
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

// Ported 1:1 from the approved mockup (design/profile-card/frames): all numbers are in its units, photo = circle r 50 at 0,0.

/**
 * Draws [frame] around a round photo of [photoRadius] at [center]. [time] is seconds of motion; 0 is the still pose.
 * Everything is drawn over the photo, as in the mockup; nothing lands inside r 50 except the edge of a few rings.
 */
fun DrawScope.drawFrame(frame: FrameId, center: Offset, photoRadius: Float, accent: Color, ink: Color, pageColor: Color, time: Float) {
    if (frame == FrameId.NONE) {
        // the plain 4 dp ring, as a band outside the photo so it can be drawn over it like the others
        val w = 4.dp.toPx()
        drawCircle(pageColor, photoRadius + w / 2, center, style = Stroke(w))
        return
    }
    val k = photoRadius / 50f
    fun line(w: Float, cap: StrokeCap = StrokeCap.Butt, join: StrokeJoin = StrokeJoin.Miter) = Stroke(max(w, 1 / k), cap = cap, join = join)
    val on = time > 0f
    withTransform({ translate(center.x, center.y); scale(k, k, Offset.Zero) }) {
        when (frame) {
            FrameId.NONE -> Unit
            FrameId.SUNSET -> drawCircle(SUNSET, 52.75f, Offset.Zero, style = line(6.5f))
            FrameId.DOUBLE -> {
                drawCircle(ink, 50.8f, Offset.Zero, style = line(2.6f))
                drawCircle(ink, 56f, Offset.Zero, alpha = .7f, style = line(1.8f))
            }
            FrameId.GOLD -> {
                drawCircle(GOLD, 52.75f, Offset.Zero, style = line(6.5f))
                drawCircle(Color.Black, 56.2f, Offset.Zero, alpha = .3f, style = line(.8f))
                arc(Color.White.copy(alpha = .55f), 52.75f, -62f, -22f, line(2f, StrokeCap.Round))
            }
            FrameId.HALO -> {
                val p = if (on) EaseInOut.transform(phase(time, 3.6f)) else 0f
                val s = if (on) .97f + .05f * p else 1f
                scale(s, s, Offset.Zero) { drawCircle(glow(accent), 66f, Offset.Zero, alpha = if (on) .35f + .65f * p else 1f) }
                drawCircle(accent, 51f, Offset.Zero, style = line(3f))
            }
            FrameId.HEADPHONES -> shadowed {
                drawPath(BAND, GOLD, style = line(6.5f, StrokeCap.Round))
                drawPath(BAND_EDGE, ENAMEL, alpha = .55f, style = line(1.6f))
                for (x in floatArrayOf(-55f, 55f)) {
                    drawRoundRect(GOLD, Offset(x - 8f, -7f), Size(16f, 30f), CornerRadius(8f))
                    drawRoundRect(Color(0xFFE8743B), Offset(x - 5.2f, -4f), Size(10.4f, 24f), CornerRadius(5.2f))
                    drawLine(Color.White, Offset(x - 2.6f, 1f), Offset(x - 2.6f, 9f), max(1.8f, 1 / k), StrokeCap.Round, alpha = .45f)
                }
            }
            FrameId.NOTES -> {
                drawCircle(GOLD, 51.2f, Offset.Zero, style = line(3.4f))
                shadowed {
                    drawPath(NOTES, GOLD)
                    drawPath(NOTES, GOLD, style = line(3.2f, join = StrokeJoin.Round))
                    drawPath(NOTES, Color(0xFF2F7D78))
                    drawPath(NOTE_SHINE, Color.White, alpha = .45f, style = line(1.4f, StrokeCap.Round))
                }
            }
            FrameId.VINYL -> {
                drawCircle(Color(0xFF141519), 53.75f, Offset.Zero, style = line(8.5f))
                for (r in floatArrayOf(52f, 54.2f, 56.3f)) drawCircle(Color(0xFF2E3037), r, Offset.Zero, style = line(.7f))
                drawCircle(Color(0xFF454850), 57.7f, Offset.Zero, style = line(.8f))
                rotate(if (on) time / 9f % 1f * 360f else 0f, Offset.Zero) { drawPath(GROOVE_SHINE, Color.White, alpha = .2f) }
                shadowed {
                    drawPath(ARM, GOLD, style = line(3f, StrokeCap.Round, StrokeJoin.Round))
                    drawPath(HEADSHELL, GOLD)
                    drawPath(HEADSHELL, GOLD, style = line(1.2f, join = StrokeJoin.Round))
                    drawCircle(GOLD, 6.2f, Offset(55f, -55f))
                    drawCircle(ENAMEL, 2.4f, Offset(55f, -55f))
                }
            }
            FrameId.WAVES -> {
                drawCircle(accent, 51f, Offset.Zero, style = line(3f))
                for (c in floatArrayOf(-52f, 52f)) listOf(58f to 11f, 65f to 20f).forEachIndexed { i, (r, w) ->
                    faded(if (on) wave(time, i * .35f) else 1f) {
                        arc(Color.Black.copy(alpha = .2f), r, c - w, c + w, line(5.4f, StrokeCap.Round))
                        arc(accent, r, c - w, c + w, line(3.4f, StrokeCap.Round))
                    }
                }
            }
            FrameId.FIRE -> {
                clipPath(FIRE_MASK) {
                    for (f in FLAMES) {
                        val tongue: DrawScope.() -> Unit = { f.layers.forEachIndexed { j, path -> drawPath(path, FLAME_COLORS[j]) } }
                        if (!on) tongue(this)
                        else {
                            val p = phase(time, f.seconds, f.delay)
                            val m = flick(keys(p, FLICK_AT, FLICK_SY), keys(p, FLICK_AT, FLICK_SKEW), f.origin)
                            withTransform({ transform(m) }, tongue)
                        }
                    }
                }
                drawCircle(FIRE_RING, 51.1f, Offset.Zero, style = line(3.2f))
            }
            FrameId.NIGHT -> {
                drawCircle(NIGHT_RING, 51f, Offset.Zero, style = line(3f))
                shadowed {
                    drawPath(MOON_EDGE, ENAMEL, alpha = .55f)
                    drawPath(MOON, CREAM)
                    for ((path, delay) in STARS) {
                        val p = if (on) EaseInOut.transform(phase(time, 3.2f, delay)) else 1f
                        val s = .75f + .25f * p
                        faded(.35f + .65f * p) {
                            scale(s, s, path.getBounds().center) {
                                drawPath(path, ENAMEL, alpha = .55f, style = line(1f))
                                drawPath(path, CREAM)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Puts [frame] round the photo this modifies, without changing its size or clipping. [moving] frames animate unless
 * the system's animations are off.
 */
@Composable
fun Modifier.photoFrame(frame: FrameId, moving: Boolean, pageColor: Color): Modifier {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val ink = if (scheme.background.luminance() < .5f) Color.White else scheme.onBackground
    val still = rememberStill()
    // shortcut: the clock restarts every hour (one small jump); the parts' periods share no short common multiple
    val time = if (moving && frame.moves && !still) rememberInfiniteTransition(label = "frame")
        .animateFloat(0f, 3600f, infiniteRepeatable(tween(3_600_000, easing = LinearEasing)), label = "frame time") else null
    return drawWithContent {
        drawContent()
        drawFrame(frame, center, size.minDimension / 2, accent, ink, pageColor, time?.value ?: 0f)
    }
}

// --- colours and shapes ---

private val GOLD = Brush.linearGradient(
    0f to Color(0xFFFBEBC0), .45f to Color(0xFFD2AA55), .7f to Color(0xFFA27A2E), 1f to Color(0xFFE7C77A),
    start = Offset(-50f, -60f), end = Offset(50f, 60f),
)
private val SUNSET = Brush.linearGradient(
    0f to Color(0xFFFFD27A), .5f to Color(0xFFFF8A3D), 1f to Color(0xFFD9467A), start = Offset(-58f, -58f), end = Offset(58f, 58f),
)
private val FIRE_RING = Brush.linearGradient(listOf(Color(0xFFE8643A), Color(0xFF9E2A20)), Offset(0f, -56f), Offset(0f, 56f))
private val NIGHT_RING = Brush.linearGradient(listOf(Color(0xFFCFDBF7), Color(0xFF4E5E9E)), Offset(-50f, -50f), Offset(50f, 50f))
private val ENAMEL = Color(0xFF1E1F24)
private val CREAM = Color(0xFFF6E4B0)
private val FLAME_COLORS = listOf(Color(0xFF9E2A20), Color(0xFFE0573A), Color(0xFFF5C16E))
private val BOX = Rect(-90f, -90f, 90f, 90f)

private fun glow(accent: Color) = Brush.radialGradient(
    0f to accent.copy(alpha = 0f), .74f to accent.copy(alpha = 0f), .81f to accent.copy(alpha = .75f),
    .9f to accent.copy(alpha = .22f), 1f to accent.copy(alpha = 0f), center = Offset.Zero, radius = 66f,
)

private fun svg(d: String) = PathParser().parsePathString(d).toPath()
private fun f(n: Double) = "%.2f".format(Locale.ROOT, n)
private fun f2(n: Double) = Math.round(n * 100) / 100.0

/** Point [r] out at [deg] clockwise from the top. */
private fun pol(r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset((r * sin(a)).toFloat(), (-r * cos(a)).toFloat())
}
private fun Offset.svg() = "${f(x.toDouble())} ${f(y.toDouble())}"

private val BAND by lazy { svg("M-54 -2A54 54 0 0 1 54 -2") }
private val BAND_EDGE by lazy { svg("M-50 -22A54 54 0 0 1 50 -22") }
private val ARM by lazy { svg("M55 -55L53 -38L45.5 -30") }
private val HEADSHELL by lazy { svg("M44.6 -35.1L49.9 -29.6L45.4 -24.9L40.1 -30.4Z") }
private val NOTE_SHINE by lazy { svg("M24.6 -50.6Q25.6 -53.4 28.6 -54.2M44.4 -31.4Q45.4 -34.2 48.4 -35") }
private val NOTES by lazy {
    svg(notePair(doubleArrayOf(28.5, -49.4), doubleArrayOf(48.3, -30.2), -63.5) + noteSingle(doubleArrayOf(-36.6, -43.7), -58.0))
}

private fun wedge(a1: Float, a2: Float) =
    "M${pol(57.6f, a1).svg()}A57.6 57.6 0 0 1 ${pol(57.6f, a2).svg()}L${pol(50.6f, a2).svg()}A50.6 50.6 0 0 0 ${pol(50.6f, a1).svg()}Z"
private val GROOVE_SHINE by lazy { svg(wedge(20f, 62f) + wedge(200f, 242f)) }

private fun crescent(c: Offset, r: Float, cut: Offset, cutR: Float) =
    Path.combine(PathOperation.Difference, Path().apply { addOval(Rect(c, r)) }, Path().apply { addOval(Rect(cut, cutR)) })
private val MOON_EDGE by lazy { crescent(Offset(-45f, -45f), 12.3f, Offset(-39.5f, -49.5f), 9.2f) }
private val MOON by lazy { crescent(Offset(-45f, -45f), 11.5f, Offset(-39.5f, -49.5f), 10f) }

private fun star(cx: Float, cy: Float, r: Float) = Path().apply {
    for (i in 0 until 10) {
        val p = pol(if (i % 2 == 1) r * .45f else r, i * 36f)
        if (i == 0) moveTo(cx + p.x, cy + p.y) else lineTo(cx + p.x, cy + p.y)
    }
    close()
}
private val STARS by lazy { listOf(star(36f, -52f, 6f) to 0f, star(56f, -30f, 4f) to -1.1f, star(-60f, -12f, 3.6f) to -2.2f, star(12f, -61f, 2.6f) to -.6f) }

private fun DrawScope.arc(color: Color, r: Float, from: Float, to: Float, style: Stroke) =
    drawArc(color, from - 90f, to - from, false, Offset(-r, -r), Size(2 * r, 2 * r), style = style)

/** The mockup's drop shadow (dy 1.6, black at .45) without the blur: the group again, flattened to black, underneath. */
private fun DrawScope.shadowed(block: DrawScope.() -> Unit) {
    drawContext.canvas.saveLayer(BOX, Paint().apply { alpha = .45f; colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn) })
    translate(0f, 1.6f, block)
    drawContext.canvas.restore()
    block()
}

/** CSS opacity on a group: the parts fade together, so overlaps don't show through. */
private fun DrawScope.faded(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha >= 1f) return block()
    drawContext.canvas.saveLayer(BOX, Paint().apply { this.alpha = alpha })
    block()
    drawContext.canvas.restore()
}

// --- notes: each is one closed outline, the head joined to the stem ---

private const val STEM = 2.8

private fun ell(c: DoubleArray, rx: Double, ry: Double, rot: Double, t: Double): DoubleArray {
    val p = Math.toRadians(rot)
    return doubleArrayOf(c[0] + rx * cos(t) * cos(p) - ry * sin(t) * sin(p), c[1] + rx * cos(t) * sin(p) + ry * sin(t) * cos(p))
}

/** Upper point where the vertical line x = [x] crosses the tilted ellipse, as "x,y". */
private fun cross(c: DoubleArray, rx: Double, ry: Double, rot: Double, x: Double): String {
    var best = Double.NaN
    val step = 2 * PI / 4000
    for (i in 0 until 4000) {
        val a = ell(c, rx, ry, rot, i * step)
        val b = ell(c, rx, ry, rot, i * step + step)
        if ((a[0] - x) * (b[0] - x) <= 0) {
            val dx = (b[0] - a[0]).takeIf { it != 0.0 } ?: 1e-9
            val y = a[1] + (b[1] - a[1]) * (x - a[0]) / dx
            if (best.isNaN() || y < best) best = y
        }
    }
    return "${f(f2(x))},${f(f2(best))}"
}

/** Down the stem's right edge, round the head the long way, up its left edge. */
private fun headLoop(c: DoubleArray, l: Double, r: Double, k: Double = 1.0): String {
    val rx = 6 * k
    val ry = 4.6 * k
    return "L${cross(c, rx, ry, -22.0, r)}A${f(f2(rx))} ${f(f2(ry))} -22 1 1 ${cross(c, rx, ry, -22.0, l)}"
}

private fun notePair(h1: DoubleArray, h2: DoubleArray, top1: Double): String {
    val l1 = f2(h1[0] + 2.6)
    val r1 = f2(l1 + STEM)
    val l2 = f2(h2[0] + 2.6)
    val r2 = f2(l2 + STEM)
    val b = 4.8
    fun y(x: Double) = f2(top1 + (x - l1) * .84)
    return "M${f(l1)} ${f(top1)}L${f(r2)} ${f(y(r2))}${headLoop(h2, l2, r2)}L${f(l2)} ${f(f2(y(l2) + b))}L${f(r1)} ${f(f2(y(r1) + b))}${headLoop(h1, l1, r1)}Z"
}

private fun noteSingle(h: DoubleArray, top: Double): String {
    val l = f2(h[0] + 2.2)
    val r = f2(l + 2.5)
    return "M${f(l)} ${f(top)}L${f(r)} ${f(top)}C${f(r + 5)} ${f(top + 2)} ${f(r + 7.5)} ${f(top + 5)} ${f(r + 6.5)} ${f(top + 11.5)}" +
        "C${f(r + 5)} ${f(top + 8)} ${f(r + 2.8)} ${f(top + 6.6)} ${f(r)} ${f(top + 6)}${headLoop(h, l, r, .84)}Z"
}

// --- fire: the Week in a row badge flame, base at 0,0 pointing up, placed by plain maths ---

private val FLAME = listOf(
    floatArrayOf(0f, -52f), floatArrayOf(8f, -42f, 19f, -34f, 19f, -19f), floatArrayOf(19f, -8.5f, 10.5f, 0f, 0f, 0f),
    floatArrayOf(-10.5f, 0f, -19f, -8.5f, -19f, -19f), floatArrayOf(-19f, -28f, -14f, -35f, -9f, -41f),
    floatArrayOf(-8f, -35f, -5f, -32f, -2f, -31f), floatArrayOf(-3f, -38f, -3f, -45f, 0f, -52f),
)

/** The flame's points, leaning [lean] degrees, scaled, lifted, at [p]: a start point then three per cubic. */
private fun flame(p: Offset, lean: Float, sx: Float, sy: Float, lift: Float): List<Offset> {
    val a = Math.toRadians(lean.toDouble())
    val ca = cos(a).toFloat()
    val sa = sin(a).toFloat()
    return FLAME.flatMap { s ->
        s.toList().chunked(2) { (x0, y0) ->
            val x = x0 * sx
            val y = y0 * sy + lift
            Offset(p.x + x * ca - y * sa, p.y + x * sa + y * ca)
        }
    }
}

private fun cubicPath(pts: List<Offset>) = Path().apply {
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size step 3) cubicTo(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, pts[i + 2].x, pts[i + 2].y)
    close()
}

/** Bottom centre of the tight box round the curves: the CSS transform-origin 50% 100% of the flame's fill-box. */
private fun bottomCentre(shapes: List<List<Offset>>): Offset {
    var minX = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (pts in shapes) for (i in 1 until pts.size step 3) for (j in 0..24) {
        val t = j / 24f
        val u = 1 - t
        val q = pts[i - 1] * (u * u * u) + pts[i] * (3 * u * u * t) + pts[i + 1] * (3 * u * t * t) + pts[i + 2] * (t * t * t)
        minX = min(minX, q.x)
        maxX = max(maxX, q.x)
        maxY = max(maxY, q.y)
    }
    return Offset((minX + maxX) / 2, maxY)
}

private class Tongue(val layers: List<Path>, val origin: Offset, val seconds: Float, val delay: Float)

// [angle on the ring, width, height, lean, seconds]
private val TONGUES = listOf(
    floatArrayOf(-104f, -.5f, .34f, -30f, 2.3f), floatArrayOf(-78f, .62f, .46f, -22f, 1.9f), floatArrayOf(-46f, .95f, .7f, -12f, 2.6f),
    floatArrayOf(-14f, -.62f, .42f, -4f, 2.1f), floatArrayOf(16f, .48f, .3f, 6f, 2.4f),
)
private val FLAMES by lazy {
    TONGUES.mapIndexed { i, (a, sx, sy, lean, s) ->
        val shapes = listOf(0f to 1f, -6f to .8f, -15f to .5f).map { (dy, k) -> flame(pol(46f, a), lean, sx * k, sy * k, dy * sy) }
        Tongue(shapes.map(::cubicPath), bottomCentre(shapes), s, -(i * .7f))
    }
}
private val FIRE_MASK by lazy {
    Path.combine(PathOperation.Difference, Path().apply { addRect(Rect(-66f, -80f, 66f, 66f)) }, Path().apply { addOval(Rect(Offset.Zero, 50.5f)) })
}

// --- motion, timed as in frames.css ---

/** Progress through an alternating CSS animation of [seconds], started [delay] seconds in (negative = already running). */
private fun phase(time: Float, seconds: Float, delay: Float = 0f): Float {
    val u = (time - delay) / seconds
    val n = floor(u)
    return if (n.toInt() % 2 == 0) u - n else 1 - (u - n)
}

/** CSS keyframes: ease-in-out runs inside each step, not across the whole animation. */
private fun keys(p: Float, at: FloatArray, v: FloatArray): Float {
    var i = 0
    while (i < at.size - 2 && p > at[i + 1]) i++
    return v[i] + (v[i + 1] - v[i]) * EaseInOut.transform(((p - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f))
}

private val WAVE_AT = floatArrayOf(0f, .3f, .6f, 1f)
private val WAVE_ALPHA = floatArrayOf(.6f, 1f, .75f, .6f)

/** One arc's opacity: 2.4 s loop, not alternating; before its [delay] it shows as still. */
private fun wave(time: Float, delay: Float) = if (time < delay) 1f else keys((time - delay) / 2.4f % 1f, WAVE_AT, WAVE_ALPHA)

private val FLICK_AT = floatArrayOf(0f, .3f, .55f, .8f, 1f)
private val FLICK_SY = floatArrayOf(.9f, 1.05f, .86f, 1f, .93f)
private val FLICK_SKEW = floatArrayOf(-2f, 3f, -1f, 2f, -3f)

/** CSS `scaleY(sy) skewX(deg)` about [o]. */
private fun flick(sy: Float, deg: Float, o: Offset) = Matrix().apply {
    val t = tan(Math.toRadians(deg.toDouble())).toFloat()
    values[Matrix.SkewX] = t
    values[Matrix.ScaleY] = sy
    values[Matrix.TranslateX] = -t * o.y
    values[Matrix.TranslateY] = o.y * (1 - sy)
}
