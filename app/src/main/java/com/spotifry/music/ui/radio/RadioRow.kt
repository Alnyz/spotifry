package com.spotifry.music.ui.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import com.spotifry.music.ui.home.HomeTile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.ui.Icons
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.spotifry.music.data.source.RadioStation
import com.spotifry.music.ui.components.Cover
import com.spotifry.music.ui.components.rememberStill
import com.spotifry.music.ui.theme.isDark

/**
 * Home's way into the Radio page: a tile. With a [station] played before, its logo and name and a play button that starts it
 * again; while it plays ([live]), moving bars and a pause button. With none, a plain tile about what Radio is.
 */
@Composable
fun RadioRow(onOpen: () -> Unit, modifier: Modifier = Modifier, station: RadioStation? = null, live: Boolean = false, onPlay: () -> Unit = {}) {
    val scheme = MaterialTheme.colorScheme
    if (station == null) {
        HomeTile(
            { Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(scheme.primary.copy(alpha = .18f)), Alignment.Center) { Icon(Icons.Radio, null, Modifier.size(32.dp), tint = scheme.primary) } },
            "Radio", AnnotatedString("Live stations and nonstop music"), onOpen, modifier,
        )
        return
    }
    val dark = isDark()
    val tag = station.tags.split(',').firstOrNull { it.isNotBlank() }?.trim()?.replaceFirstChar { it.uppercase() }
    HomeTile(
        { Cover("radio:${station.uuid}", station.logo, null, 64.dp, radius = 18.dp, label = station.name) },
        station.name,
        AnnotatedString(if (live) "Live on Radio" else listOfNotNull("Radio", tag).joinToString(" · ")),
        onOpen, modifier,
        end = {
            val fill = if (live) scheme.primary else if (dark) Color.White else Color(0xFF15181C)
            val ink = if (live) scheme.onPrimary else if (dark) Color(0xFF15181C) else Color.White
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(fill)
                    .clickable(onClickLabel = if (live) "Pause ${station.name}" else "Play ${station.name}", role = Role.Button, onClick = onPlay),
                Alignment.Center,
            ) { Icon(if (live) Icons.Pause else Icons.Play, null, Modifier.size(22.dp), tint = ink) }
        },
        lineStart = if (live) ({ LiveBars(scheme.primary) }) else null,
    )
}

/** Four small bars rising and falling, for a station on air; still, at uneven heights, when animations are off. */
@Composable
private fun LiveBars(color: Color) {
    val still = rememberStill()
    val t = if (still) null else rememberInfiniteTransition(label = "bars").animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "t")
    val rest = floatArrayOf(.55f, 1f, .4f, .75f)
    val speed = floatArrayOf(2.6f, 3.9f, 3.1f, 2.3f)
    Canvas(Modifier.size(width = 18.dp, height = 12.dp)) {
        val w = 3.dp.toPx(); val gap = (size.width - w * 4) / 3
        for (i in 0 until 4) {
            val k = t?.let { .25f + .75f * (.5f + .5f * kotlin.math.sin((it.value * speed[i] + i * .37f) * 2f * Math.PI.toFloat())) } ?: rest[i]
            val h = size.height * k
            drawRoundRect(color, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(w / 2))
        }
    }
}
