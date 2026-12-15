package com.spotifry.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spotifry.music.ui.theme.isDark

/** Fill (top, bottom), rim (top, rest) and icon colour of one glass look. */
internal class GlassLook(val fillTop: Color, val fillBottom: Color, val under: Color, val rimTop: Color, val rim: Color, val ink: Color)

private val White = Color.White

/** Over a cover or photo, in both themes: a dark layer under the glass keeps the white icon readable on a near-white cover. */
internal val GlassOnPhoto = GlassLook(White.copy(alpha = .1f), White.copy(alpha = .02f), Color.Black.copy(alpha = .3f), White.copy(alpha = .28f), White.copy(alpha = .1f), White)

/** On the page itself: light glass on a light page, faint white glass on a dark one; [strong] is thicker glass for Play, so it still leads. */
@Composable
internal fun glassOnPage(strong: Boolean = false): GlassLook {
    val ink = MaterialTheme.colorScheme.onBackground.let { if (isDark()) White else it }
    return when {
        isDark() && strong -> GlassLook(White.copy(alpha = .18f), White.copy(alpha = .08f), Color.Transparent, White.copy(alpha = .3f), White.copy(alpha = .12f), ink)
        isDark() -> GlassLook(White.copy(alpha = .1f), White.copy(alpha = .04f), Color.Transparent, White.copy(alpha = .22f), White.copy(alpha = .08f), ink)
        strong -> GlassLook(White.copy(alpha = .9f), White.copy(alpha = .65f), Color.Transparent, White, Color.Black.copy(alpha = .09f), ink)
        else -> GlassLook(White.copy(alpha = .8f), White.copy(alpha = .5f), Color.Transparent, White, Color.Black.copy(alpha = .07f), ink)
    }
}

/** The glass alone, for a card or a button that draws a smaller circle inside a bigger touch area. */
internal fun Modifier.glass(look: GlassLook, shape: Shape = CircleShape): Modifier = clip(shape)
    .background(look.under)
    .background(Brush.verticalGradient(listOf(look.fillTop, look.fillBottom)))
    .border(1.dp, Brush.verticalGradient(0f to look.rimTop, .35f to look.rim, 1f to look.rim), shape)

/** A round see-through button with a thin rim, brighter at the top, like the home screen widget's. No blur behind it. */
@Composable
internal fun GlassButton(onClick: () -> Unit, enabled: Boolean, size: Dp, look: GlassLook, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    Box(
        modifier.size(size).glass(look)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        Alignment.Center,
    ) { CompositionLocalProvider(LocalContentColor provides if (enabled) look.ink else look.ink.copy(alpha = .4f)) { icon() } }
}
