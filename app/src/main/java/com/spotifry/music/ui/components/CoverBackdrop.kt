package com.spotifry.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.spotifry.music.ui.theme.isDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [c]'s hue, light: its saturation times [keep] at brightness [value], so a light page still carries the cover's colour. */
internal fun pale(c: Color, keep: Float, value: Float): Color {
    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1] * keep, value)))
}

/** [c] with its hue turned by [deg]: the cover gives one colour, the lyrics page and Home make its neighbours. */
internal fun hueShift(c: Color, deg: Float): Color {
    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    hsv[0] = (hsv[0] + deg + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** The veil over a blurred cover, top and bottom, from the cover's colour: deep on a dark page, pale on a light one, near-black in pure black. */
@Composable
internal fun veilColors(cover: Color): Pair<Color, Color> = when {
    isDark() && MaterialTheme.colorScheme.background == Color.Black -> Color(0xFF0B0B0C) to Color(0xFF050506)
    isDark() -> cover to lerp(cover, Color.Black, .6f)
    else -> pale(cover, .3f, .91f) to pale(cover, .15f, .955f)
}

/** The cover blurred and stretched to fill, under a veil from [top] to [bottom], so no edge can show; before it loads, the veil alone. */
internal fun DrawScope.drawCoverBackdrop(blur: ImageBitmap?, top: Color, bottom: Color) {
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    blur ?: return
    val scale = maxOf(size.width / blur.width, size.height / blur.height)
    val w = blur.width * scale; val h = blur.height * scale
    drawImage(blur, dstOffset = IntOffset(((size.width - w) / 2).toInt(), ((size.height - h) / 2).toInt()), dstSize = IntSize(w.toInt(), h.toInt()), filterQuality = FilterQuality.High)
    drawRect(Brush.verticalGradient(listOf(top.copy(alpha = .8f), bottom.copy(alpha = .92f))))
}

/** A page's still background, as on Now playing: [picture] blurred under a veil of [cover]'s colour (a quiet grey until it loads). */
@Composable
internal fun CoverBackdrop(picture: ImageBitmap?, cover: Color?, modifier: Modifier = Modifier) {
    val blur by produceState<ImageBitmap?>(null, picture) { value = picture?.let { withContext(Dispatchers.Default) { blurOf(it.asAndroidBitmap()).asImageBitmap() } } }
    val c by animateColorAsState(cover ?: Color(0xFF2A2E35), tween(500), label = "page colour")
    val (top, bottom) = veilColors(c)
    Box(modifier.drawBehind { drawCoverBackdrop(blur, top, bottom) })
}

/** Fades this picture out over its lower part, from [from] down, into whatever is drawn behind it. */
internal fun Modifier.fadeOutBottom(from: Float = .45f): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(from to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
    }
