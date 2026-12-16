package com.spotifry.music.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.spotifry.music.data.BadgeId
import com.spotifry.music.data.Tier
import com.spotifry.music.Routes
import com.spotifry.music.ui.components.rememberStill
import com.spotifry.music.ui.home.Bodoni
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A badge show may start only when nothing else owns the screen: the splash, the first-open screens, a shared playlist
 * being opened, the "your Spotifried is ready" card (it goes first, once a year), or the Spotifried story itself.
 */
fun badgeShowMayStart(splash: Boolean, covered: Boolean, incoming: Boolean, recapCard: Boolean, route: String?): Boolean =
    !splash && !covered && !incoming && !recapCard && route != Routes.SPOTIFRIED

/**
 * Opens the Spotifried card once nothing is in its way: it waits out a badge show on screen instead of giving up, and gives up
 * only when [blocked] (another page or screen) or when it is not [due]. [open] is called at most once, and only when the card opens.
 */
suspend fun openRecapWhenFree(badgeShowing: () -> Boolean, blocked: () -> Boolean, due: suspend () -> Boolean, open: () -> Unit) {
    while (true) {
        var waited = false
        while (badgeShowing()) { waited = true; delay(200) }
        if (waited) delay(500)
        if (blocked() || !due()) return
        if (badgeShowing()) continue
        if (blocked()) return
        open()
        return
    }
}

private const val HIT = 900L
private const val SLAM = 2400L
private const val MAX_PARTICLES = 120

private fun ease(x: Float) = 1f - (1f - x.coerceIn(0f, 1f)).pow(3)
private fun prog(t: Long, from: Long, dur: Long) = ((t - from).toFloat() / dur).coerceIn(0f, 1f)

private class Particle(
    val kind: Int, var x: Float, var y: Float, var vx: Float, var vy: Float, val s: Float, val life: Float, val color: Color,
    val g: Float = 0f, val drag: Float = 0f, var r: Float = 0f, val vr: Float = 0f, val ph: Float = 0f,
) { var age = 0f }

private const val SHARD = 0
private const val SPARK = 1
private const val GLOW = 2
private const val DUST = 3

/** Where a pin flies in from, in dp from where it lands (the mockup's numbers). */
private class Flight(val start: Long, val fx: Float, val fy: Float, val cx: Float, val cy: Float, val rot: Float) {
    fun at(t: Long): FloatArray? {
        if (t < start) return null
        val k = ((t - start).toFloat() / (HIT - start)).coerceAtMost(1f)
        val q = k.pow(2.3f); val u = 1 - q
        return floatArrayOf(u * u * fx + 2 * u * q * cx, u * u * fy + 2 * u * q * cy, 0.1f * (1.25f / 0.1f).pow(q), rot * (1 - k).pow(1.4f), k)
    }
}

/**
 * The full-screen "badge earned" show. One id is one badge's show; several are the "N new badges" show for history earned
 * before the update. While a song plays, [onMuffle] dims it at the black cut and opens it again at the hit; it is always
 * called with false before the show goes away, however it goes. [count] is "1 of 2" when shows follow one another.
 */
@Composable
fun BadgeShow(badges: List<BadgeId>, onDone: () -> Unit, modifier: Modifier = Modifier, onMuffle: (Boolean) -> Unit = {}, count: String? = null) {
    val still = rememberStill()
    val multi = badges.size > 1
    val one = badges.first()
    val tier = badges.maxOf { it.tier }
    val legendary = tier == Tier.LEGENDARY && !multi
    val hidden = one.hidden && !multi
    val accent = MaterialTheme.colorScheme.primary
    val c = when (tier) { Tier.COMMON -> accent; Tier.RARE -> Color(0xFFD6DEE8); Tier.LEGENDARY -> Color(0xFFE6C273) }
    val pal = when (tier) {
        Tier.COMMON -> listOf(accent, lerp(accent, Color.White, .3f), lerp(accent, Color.White, .6f), lerp(accent, Color.White, .9f))
        Tier.RARE -> listOf(Color(0xFFF4F6F9), Color(0xFFD5DBE2), Color(0xFFA9B1BC), Color(0xFF8C96A3), Color.White)
        Tier.LEGENDARY -> listOf(Color(0xFFFBEBC0), Color(0xFFE7C77A), Color(0xFFD2AA55), Color(0xFFA27A2E), Color(0xFFFFF4D6))
    }
    val haptics = LocalHapticFeedback.current
    val muffle by rememberUpdatedState(onMuffle)
    val done by rememberUpdatedState(onDone)
    var t by remember { mutableLongStateOf(0L) }
    var closingAt by remember { mutableStateOf<Long?>(null) }
    val particles = remember { ArrayList<Particle>() }
    val rnd = remember { Random(badges.hashCode()) }
    val pinSize = if (multi) 118.dp else when (tier) { Tier.COMMON -> 190.dp; Tier.RARE -> 210.dp; Tier.LEGENDARY -> 230.dp }
    val shown = if (multi) badges.take(3) else badges
    val flights = remember(shown.size) {
        if (shown.size == 1) listOf(Flight(150, 240f, -640f, -190f, -230f, 900f))
        else shown.indices.map { i -> val side = i - (shown.size - 1) / 2f
            Flight(150L + i * 110, side * 260 + 40, -620 + abs(side) * 90, side * 40 - 140, -230f, 540f * if (i % 2 == 1) -1 else 1) }
    }
    val close = { if (closingAt == null) closingAt = t }

    DisposableEffect(Unit) { onDispose { muffle(false) } }
    // leaving the app ends the show, and with it any muffle
    val life = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(life) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { muffle(false); done() } }
        life.addObserver(obs)
        onDispose { life.removeObserver(obs) }
    }
    BackHandler { close() }

    val density = LocalDensity.current.density
    BoxWithConstraints(modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { close() }) {
        val w = maxWidth.value; val h = maxHeight.value
        val cy = h * 0.415f
        val cx = w / 2

        fun burst(x: Float, y: Float, n: Int, power: Float, colours: List<Color> = pal) {
            repeat(n) { i ->
                if (particles.size >= MAX_PARTICLES) return
                val a = rnd.nextFloat() * 2 * PI.toFloat(); val sp = power * (0.3f + 0.7f * rnd.nextFloat()); val col = colours[rnd.nextInt(colours.size)]
                particles += when (i % 4) {
                    0, 3 -> Particle(SHARD, x, y, cos(a) * sp * .8f, sin(a) * sp * .8f - 120, 3 + rnd.nextFloat() * 6, 1.1f + rnd.nextFloat() * .9f, col, 900f, 1.4f, rnd.nextFloat() * 6, -12 + rnd.nextFloat() * 24)
                    1 -> Particle(SPARK, x, y, cos(a) * sp * 1.5f, sin(a) * sp * 1.5f, 1.2f + rnd.nextFloat() * 1.6f, .45f + rnd.nextFloat() * .45f, col, 260f, 2.6f)
                    else -> Particle(GLOW, x, y, cos(a) * sp * .4f, sin(a) * sp * .4f, 8 + rnd.nextFloat() * 14, .6f + rnd.nextFloat() * .7f, col, 40f, 2.8f)
                }
            }
        }

        LaunchedEffect(Unit) {
            val start = withFrameMillis { it }
            var last = start
            var dustAcc = 0f
            val fired = HashSet<String>()
            fun once(key: String, at: Long, block: () -> Unit) { if (t >= at && fired.add(key)) block() }
            val dustRate = when (tier) { Tier.COMMON -> 7f; Tier.RARE -> 12f; Tier.LEGENDARY -> 26f }
            val burstN = when (tier) { Tier.COMMON -> 60; Tier.RARE -> 80; Tier.LEGENDARY -> 100 }
            while (true) {
                val now = withFrameMillis { it }
                t = now - start
                val dt = ((now - last) / 1000f).coerceAtMost(.05f); last = now
                closingAt?.let { if (t - it >= 500) { muffle(false); done(); return@LaunchedEffect } }
                if (still) { once("hit", 550) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }; continue }
                once("cut", 0) { muffle(true) }
                once("hit", HIT) {
                    muffle(false)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    burst(cx, cy, if (multi) burstN + 20 else burstN, if (legendary) 1350f else 1100f)
                    if (hidden) burst(cx, cy, 16, 700f, listOf(Color(0xFF16243B), Color(0xFF1E3557), Color(0xFFD2AA55)))
                }
                if (legendary) {
                    once("dip", 2200) { muffle(true) }
                    once("slam", SLAM) {
                        muffle(false)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        burst(cx, cy + 10, burstN / 2, 950f)
                    }
                }
                // the trail behind each flying pin
                for ((i, f) in flights.withIndex()) {
                    val p = f.at(t) ?: continue
                    if (p[4] >= 1f || particles.size >= MAX_PARTICLES) continue
                    val ox = if (shown.size == 1) 0f else (i - (shown.size - 1) / 2f) * 124f
                    val ax = cx + ox + p[0]; val ay = cy + p[1]
                    particles += Particle(GLOW, ax + (rnd.nextFloat() - .5f) * 16 * p[2], ay + (rnd.nextFloat() - .5f) * 16 * p[2], (rnd.nextFloat() - .5f) * 60, (rnd.nextFloat() - .5f) * 60,
                        14 + 40 * p[2], .35f, pal[rnd.nextInt(pal.size)], drag = 1f)
                }
                if (t > HIT && closingAt == null) {
                    dustAcc += dt * dustRate
                    while (dustAcc >= 1 && particles.size < MAX_PARTICLES) {
                        dustAcc--
                        particles += Particle(DUST, rnd.nextFloat() * w, -20 + rnd.nextFloat() * 320, -8 + rnd.nextFloat() * 16, 25 + rnd.nextFloat() * 45,
                            3 + rnd.nextFloat() * (if (legendary) 6 else 4), 3 + rnd.nextFloat() * 3, pal[rnd.nextInt(pal.size)], ph = rnd.nextFloat() * 6)
                    }
                    if (dustAcc > 1) dustAcc = 0f
                }
                val it = particles.iterator()
                while (it.hasNext()) {
                    val p = it.next(); p.age += dt
                    if (p.age >= p.life) { it.remove(); continue }
                    val damp = exp(-p.drag * dt)
                    p.vx *= damp; p.vy = p.vy * damp + p.g * dt; p.x += p.vx * dt; p.y += p.vy * dt; p.r += p.vr * dt
                }
            }
        }

        // t is read only inside layer and draw blocks below, so a frame redraws without rebuilding the screen
        fun closeK() = closingAt?.let { prog(t, it, 260) } ?: 0f
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = closingAt?.let { 1 - prog(t, it + 120, 360) } ?: prog(t, 0, 150) }.background(Brush.radialGradient(listOf(Color(0xFF14151B), Color.Black), Offset(cx * density, cy * density), h * density * 0.72f)))

        // the world: glow, rays, rings, pins, particles and words, shaken at the hit
        Box(Modifier.fillMaxSize().graphicsLayer {
            val shake = if (still) Offset.Zero else shakeAt(t, HIT, if (legendary) 16f else if (tier == Tier.RARE) 11f else 8f) +
                (if (legendary) shakeAt(t, SLAM, 9f) else Offset.Zero)
            val closeK = closeK()
            alpha = 1 - closeK; scaleX = 1 - .08f * closeK; scaleY = 1 - .08f * closeK
            translationX = shake.x * density; translationY = shake.y * density
        }) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(cx.dp.toPx(), cy.dp.toPx())
                val glowA = if (still) .8f * prog(t, 150, 500) else if (t < HIT) 0f else 1f - .15f * prog(t, HIT, 700)
                if (glowA > 0f) drawCircle(Brush.radialGradient(0f to c.copy(alpha = .45f), .32f to c.copy(alpha = .12f), .62f to Color.Transparent, center = center, radius = 280.dp.toPx()),
                    280.dp.toPx(), center, alpha = glowA)
                if (!still && t >= HIT) {
                    val raysA = prog(t, HIT, 900)
                    rays(center, 550.dp.toPx(), c, 16, 3.5f, .17f, (t / 28000f) * 360f, raysA, .46f)
                    if (legendary) rays(center, 550.dp.toPx(), c, 8, 10f, .30f, 12f - (t / 46000f) * 360f, raysA, .62f)
                    ring(center, t - HIT, 760, 7f, 1f, c)
                    if (legendary || tier == Tier.RARE) ring(center, t - HIT - 170, 900, 5.5f, .9f, c)
                    if (legendary) { ring(center, t - SLAM, 760, 3.9f, .55f, c); ring(center, t - SLAM - 170, 900, 3f, .5f, c) }
                }
            }

            shown.forEachIndexed { i, id ->
                val ox = if (shown.size == 1) 0f else (i - (shown.size - 1) / 2f) * 124f
                Box(Modifier.offset((cx + ox).dp - pinSize / 2, cy.dp - pinSize / 2).size(pinSize).graphicsLayer {
                    val f = if (still) null else flights[i].at(t)
                    val squash = if (still) floatArrayOf(1f, 1f, 0f) else squashAt(t, legendary)
                    val settled = !still && t > HIT + 700
                    val tiltT = (t - HIT - 700) / 3400f
                    val swing = if (settled) (1 - cos(PI.toFloat() * (tiltT % 2f).let { if (it > 1) 2 - it else it })) / 2 else .5f
                    alpha = if (still) prog(t, 150, 400) else if (f == null) 0f else 1f
                    if (f != null && f[4] < 1f) {
                        translationX = f[0] * density; translationY = f[1] * density; scaleX = f[2]; scaleY = f[2]; rotationZ = f[3]
                    } else {
                        scaleX = squash[0]; scaleY = squash[1]; translationY = squash[2] * density
                    }
                    if (settled) { rotationY = -18 + 36 * swing; rotationX = 7 - 12 * swing; cameraDistance = 12 * density }
                }) {
                    if (hidden && !still) HiddenPin(id, { t }, pinSize) else BadgePinGloss(id, pinSize) { if (!still && t > HIT + 700) ((t - HIT - 1000) % 3800) / 3800f * 2.6f else -1f }
                }
                if (multi) Text(id.title, Modifier.offset((cx + ox - 60).dp, (cy + 75).dp).width(120.dp).graphicsLayer { alpha = if (still) prog(t, 500, 400) else prog(t, 1650L + i * 90, 400) },
                    color = Color.White.copy(alpha = .82f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
            }

            if (!still) Canvas(Modifier.fillMaxSize().testTag("badgeParticles")) {
                drawParticles(particles, t) // reading t redraws every frame
            }

            // the words
            val tierAt = if (still) 500L else if (legendary) 2450L else if (hidden) 2850L else 1750L
            val riddleShown by remember { derivedStateOf { hidden && !still && t < 2660 } }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).offset(y = (h * if (multi) .553f else .581f).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                KickCaps(if (multi) "From your listening so far" else if (hidden) "Hidden badge found" else "Badge earned", c) { prog(t, if (still) 300 else 1250, 600) }
                Text(
                    if (multi) "${badges.size} new badges" else if (riddleShown) "“${one.riddle}”" else one.title,
                    Modifier.padding(top = 12.dp).graphicsLayer {
                        val nameK = ease(prog(t, if (still) 400 else 1450, 480))
                        alpha = nameK; val s = if (still) 1f else 1.35f - .35f * nameK; scaleX = s; scaleY = s
                        rotationX = if (!hidden || still) 0f else if (t < 2500) 0f else if (t < 2660) 90f * prog(t, 2500, 160) else -90f * (1 - ease(prog(t, 2660, 300)))
                        cameraDistance = 12 * density
                    },
                    color = Color.White, fontFamily = Bodoni, fontWeight = if (riddleShown) FontWeight.Medium else FontWeight.SemiBold,
                    fontSize = if (riddleShown) 27.sp else 46.sp, lineHeight = if (riddleShown) 34.sp else 50.sp, textAlign = TextAlign.Center,
                )
                fun tierK() = ease(prog(t, tierAt, 420))
                Row(Modifier.padding(top = 18.dp).graphicsLayer { val tierK = tierK(); alpha = tierK; translationY = (1 - tierK) * 8 * density }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    fun lineK() = ease(prog(t, tierAt + 80, 600))
                    Box(Modifier.width(48.dp).height(1.5.dp).graphicsLayer { scaleX = lineK(); transformOrigin = TransformOrigin(1f, .5f) }
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, c))))
                    Caps(if (multi) tierCounts(badges) else tier.label, Modifier,
                        if (tier == Tier.LEGENDARY) Color(0xFFFBEBC0) else if (tier == Tier.RARE) Color(0xFFE4E8ED) else Color.White.copy(alpha = .78f), 13.sp, .2.em)
                    Box(Modifier.width(48.dp).height(1.5.dp).graphicsLayer { scaleX = lineK(); transformOrigin = TransformOrigin(0f, .5f) }
                        .background(Brush.horizontalGradient(listOf(c, Color.Transparent))))
                }
                if (badges.size > 3) Text("Also " + badges.drop(3).joinToString(", ") { it.title }, Modifier.padding(top = 14.dp).graphicsLayer { alpha = tierK() },
                    color = Color.White.copy(alpha = .78f), fontSize = 14.sp, textAlign = TextAlign.Center)
            }
        }

        if (!still) Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = if (t < HIT) 0f else (1 - ease(prog(t, HIT, if (legendary) 620 else 420))) + if (legendary && t >= SLAM) .55f * (1 - ease(prog(t, SLAM, 620))) else 0f
        }.background(Brush.radialGradient(0f to Color.White, .38f to Color.White.copy(alpha = .92f), 1f to c.copy(alpha = .55f), center = Offset(cx * density, cy * density), radius = h * density * .6f)))

        count?.let {
            Text(it, Modifier.align(Alignment.TopCenter).padding(top = 56.dp).graphicsLayer { alpha = prog(t, if (still) 200 else 1250, 300) * (1 - closeK()) }
                .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color.White.copy(alpha = .86f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        val hintAt = if (still) 1200L else if (legendary || hidden) 3600L else 3100L
        Text("Tap to continue", Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp).graphicsLayer { alpha = prog(t, hintAt, 600) * (1 - closeK()) },
            color = Color.White.copy(alpha = .66f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** "1 Rare · 2 Common", rarest first. */
internal fun tierCounts(badges: List<BadgeId>) =
    badges.groupingBy { it.tier }.eachCount().entries.sortedByDescending { it.key }.joinToString(" · ") { "${it.value} ${it.key.label}" }

/** The line above the name, drawing in as its letters close up; only this rebuilds while they move. */
@Composable
private fun KickCaps(text: String, color: Color, k: () -> Float) {
    val kick by remember { derivedStateOf { k() } }
    Caps(text, Modifier.graphicsLayer { alpha = kick }, color, 12.5.sp, (0.7f - 0.46f * kick).em)
}

/** Small spaced-out capitals. */
@Composable
private fun Caps(text: String, modifier: Modifier, color: Color, fontSize: androidx.compose.ui.unit.TextUnit, letterSpacing: androidx.compose.ui.unit.TextUnit) =
    Text(text.uppercase(), modifier, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold, letterSpacing = letterSpacing, textAlign = TextAlign.Center)

/** A slow light passing over the pin, kept inside its shape. [at] runs 0 to 2.6 across and back off; below 0, none. */
@Composable
private fun BadgePinGloss(id: BadgeId, size: Dp, at: () -> Float) {
    Box(Modifier.size(size).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val at = at()
        if (at in 0f..1f) {
            val x = -this.size.width + at * 2 * this.size.width
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .75f), Color.Transparent), Offset(x + this.size.width * .4f, 0f), Offset(x + this.size.width * .6f, this.size.height * .2f)),
                blendMode = BlendMode.SrcAtop)
        }
    }) { BadgePin(id, true, size) }
}

/** The "?" pin cracks in two at the hit and the real pin comes out of it. */
@Composable
private fun HiddenPin(id: BadgeId, t: () -> Long, size: Dp) {
    val cracking by remember { derivedStateOf { t() < HIT + 700 } }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val t = t(); val real = if (t < HIT + 60) 0f else prog(t, HIT + 60, 520)
            val realScale = if (real < .6f) .5f + (1.14f - .5f) * (real / .6f) else 1.14f - .14f * ((real - .6f) / .4f)
            alpha = (real / .6f).coerceAtMost(1f); scaleX = realScale; scaleY = realScale
        }) { BadgePin(id, true, size) }
        if (cracking) for (left in listOf(true, false)) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val crack = prog(t(), HIT, 700); val k = 1 - (1 - crack).pow(2)
                alpha = 1 - crack
                translationX = (if (left) -110f else 110f) * k * density; translationY = (if (left) 40f else 50f) * k * density
                rotationZ = (if (left) -38f else 34f) * k
                clip = true; shape = if (left) CrackLeft else CrackRight
            }) { HiddenQ() }
        }
    }
}

@Composable
private fun HiddenQ() {
    val context = androidx.compose.ui.platform.LocalContext.current
    @Suppress("DiscouragedApi")
    val res = context.resources.getIdentifier("badge_hidden${if (com.spotifry.music.ui.theme.isDark()) "" else "_light"}", "drawable", context.packageName)
    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(res), null, Modifier.fillMaxSize())
}

private val CRACK = listOf(.53f to 0f, .45f to .22f, .57f to .41f, .45f to .61f, .55f to .80f, .48f to 1f)
private val CrackLeft = GenericShape { s, _ -> moveTo(0f, 0f); CRACK.forEach { (x, y) -> lineTo(x * s.width, y * s.height) }; lineTo(0f, s.height); close() }
private val CrackRight = GenericShape { s, _ -> moveTo(s.width, 0f); CRACK.forEach { (x, y) -> lineTo(x * s.width, y * s.height) }; lineTo(s.width, s.height); close() }

/** A decaying shake for 440 ms from [at], in dp. */
private fun shakeAt(t: Long, at: Long, amp: Float): Offset {
    val k = (t - at) / 440f
    if (k < 0f || k >= 1f) return Offset.Zero
    val d = amp * (1 - k)
    return Offset(d * sin(t * 0.9f), d * cos(t * 1.3f))
}

/** The pin's squash at the hit, and Legendary's hop and second slam: scaleX, scaleY, translateY in dp. */
private fun squashAt(t: Long, legendary: Boolean): FloatArray {
    if (legendary && t in 1950L until 2380L) {
        val k = (t - 1950) / 430f
        val up = if (k < .7f) k / .7f else 1 - (k - .7f) / .3f
        return floatArrayOf(1 + .1f * up, 1 + .1f * up, -30 * up)
    }
    val from = if (legendary && t >= 2380) 2380L else HIT
    val k = (t - from) / 520f
    if (k < 0f || k >= 1f) return floatArrayOf(1f, 1f, 0f)
    fun seg(a: Float, b: Float, x: Float) = a + (b - a) * x
    return when {
        k < .3f -> floatArrayOf(seg(1.25f, .86f, k / .3f), seg(1.25f, .9f, k / .3f), 0f)
        k < .65f -> floatArrayOf(seg(.86f, 1.06f, (k - .3f) / .35f), seg(.9f, 1.06f, (k - .3f) / .35f), 0f)
        else -> floatArrayOf(seg(1.06f, 1f, (k - .65f) / .35f), seg(1.06f, 1f, (k - .65f) / .35f), 0f)
    }
}

private fun DrawScope.rays(center: Offset, radius: Float, c: Color, n: Int, sweep: Float, a: Float, turn: Float, alpha: Float, reach: Float) {
    val brush = Brush.radialGradient(.06f to c.copy(alpha = a), .22f to c.copy(alpha = a * .45f), reach to Color.Transparent, center = center, radius = radius)
    rotate(turn, center) {
        for (i in 0 until n) drawArc(brush, i * 360f / n, sweep, true, Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2), alpha = alpha)
    }
}

private fun DrawScope.ring(center: Offset, since: Long, dur: Long, grow: Float, a: Float, c: Color) {
    if (since < 0 || since >= dur) return
    val k = 1 - (1 - since / dur.toFloat()).pow(3)
    val r = 80.dp.toPx() * (.3f + (grow - .3f) * k)
    drawCircle(c, r, center, alpha = a * (1 - k) * .45f, style = Stroke(26.dp.toPx() * (1 - k * .6f)))
    drawCircle(c, r, center, alpha = a * (1 - k), style = Stroke((6 - 5 * k).dp.toPx()))
}

private fun DrawScope.drawParticles(ps: List<Particle>, t: Long) {
    val d = density
    for (p in ps) {
        val a = 1 - p.age / p.life
        val x = p.x * d; val y = p.y * d
        when (p.kind) {
            SHARD -> rotate(p.r * 57.3f, Offset(x, y)) {
                val s = p.s * d
                drawPath(Path().apply { moveTo(x - s, y - s * .55f); lineTo(x + s, y); lineTo(x - s * .4f, y + s * .7f); close() }, p.color, (a * 1.6f).coerceAtMost(1f))
            }
            SPARK -> drawLine(p.color, Offset(x, y), Offset(x - p.vx * .035f * d, y - p.vy * .035f * d), p.s * d, StrokeCap.Round, alpha = a, blendMode = BlendMode.Plus)
            else -> {
                val sway = if (p.kind == DUST) sin(t / 600f + p.ph) * 14 * d else 0f
                val alpha = if (p.kind == DUST) (p.age * 2).coerceAtMost(1f) * a * .8f else a
                val r = p.s * d
                drawCircle(Brush.radialGradient(0f to Color.White, .18f to p.color, .45f to p.color.copy(alpha = .33f), 1f to Color.Transparent, center = Offset(x + sway, y), radius = r),
                    r, Offset(x + sway, y), alpha = alpha, blendMode = BlendMode.Plus)
            }
        }
    }
}
