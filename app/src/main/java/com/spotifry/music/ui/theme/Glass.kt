package com.spotifry.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** Dark tint over the blurred backdrop. Alphas are chosen so text stays above 4.5:1 (see GlassContrastTest). */
object GlassTint {
    val dark = darkColors.background.copy(alpha = 0.84f)
    val light = lightColors.background.copy(alpha = 0.86f)
}

/** WCAG 2 contrast ratio between two opaque colors. */
fun contrastRatio(fg: Color, bg: Color): Double {
    val a = fg.luminance().toDouble() + 0.05
    val b = bg.luminance().toDouble() + 0.05
    return maxOf(a, b) / minOf(a, b)
}

/**
 * The glass look. Used on exactly two components: the mini player and the Now playing controls panel.
 * Blurs whatever [state]'s hazeSource draws behind it; on devices that cannot blur it shows the plain tint.
 */
@Composable
fun Modifier.glass(state: HazeState, shape: Shape): Modifier {
    val dark = isDark()
    // the page's own background, so pure black gets a black glass, not the grey one
    val base = androidx.compose.material3.MaterialTheme.colorScheme.background
    val tint = base.copy(alpha = if (dark) GlassTint.dark.alpha else GlassTint.light.alpha)
    val edge = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    return this.clip(shape)
        .hazeEffect(state) { style = HazeStyle(backgroundColor = base, tint = HazeTint(tint), blurRadius = 22.dp) }
        .border(1.dp, edge, shape)
}

/**
 * A card on a page whose background is already a blurred picture (Home): the page's `surface` let partly through, so the
 * cover colour shows behind the card, and a 1 dp edge. No blur of its own: what is behind it is blurred already.
 */
@Composable
fun Modifier.cardGlass(shape: Shape): Modifier {
    val dark = isDark()
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val edge = if (dark) Color.White.copy(alpha = 0.09f) else Color(0xFF15181C).copy(alpha = 0.07f)
    return this.clip(shape).background(scheme.surface.copy(alpha = if (dark) 0.55f else 0.62f)).border(1.dp, edge, shape)
}

/** Performance mode is on: no live blur anywhere, flat fills instead. */
val LocalPerformance = androidx.compose.runtime.staticCompositionLocalOf { false }

/** The page's blur for the floating bars, given by the app shell; null (tests, previews) draws them nearly solid instead. */
val LocalBarHaze = androidx.compose.runtime.staticCompositionLocalOf<HazeState?> { null }

/**
 * The floating bar's look: the page behind it blurred hard, under the page's `surface` at about 70 %, so colour comes
 * through but no text can be read; a 1 dp edge and a soft shadow. Without a blur source, `surface` at 92 %.
 */
@Composable
fun Modifier.barGlass(shape: Shape): Modifier {
    val dark = isDark()
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    val edge = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF15181C).copy(alpha = 0.08f)
    val shade = if (dark) Color.Black.copy(alpha = 0.45f) else Color(0xFF15181C).copy(alpha = 0.10f)
    val haze = LocalBarHaze.current
    val base = this.shadow(if (dark) 14.dp else 12.dp, shape, ambientColor = shade, spotColor = shade).clip(shape)
    val fill = if (haze == null) base.background(scheme.surface.copy(alpha = 0.92f))
    else base.hazeEffect(haze) { style = HazeStyle(backgroundColor = scheme.background, tint = HazeTint(scheme.surface.copy(alpha = if (dark) 0.70f else 0.74f)), blurRadius = 28.dp) }
    return fill.border(1.dp, edge, shape)
}
