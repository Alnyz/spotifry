package com.spotifry.music.ui.home

import com.spotifry.music.ui.splashTarget
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import com.spotifry.music.data.TimeMix
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.Cover
import com.spotifry.music.ui.theme.isDark
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.ui.theme.cardGlass

/** A wide tile for one of Home's ways in (Your rotation, Radio): a 64 dp [art] box, then the title and a line. The accent glows in its top right corner. */
@Composable
fun HomeTile(art: @Composable () -> Unit, title: String, line: AnnotatedString, onClick: () -> Unit, modifier: Modifier = Modifier, end: (@Composable () -> Unit)? = null, lineStart: (@Composable () -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.heightIn(min = 156.dp).cardGlass(RoundedCornerShape(22.dp))
            .drawBehind { drawRect(Brush.radialGradient(listOf(scheme.primary.copy(alpha = .22f), Color.Transparent), Offset(size.width, 0f), size.width * .75f)) }
            .clickable(onClickLabel = "Open $title", role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 16.dp),
    ) {
        // [end] (a play button) sits top right, level with the art, in the glow's corner
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Box(Modifier.size(64.dp), Alignment.Center) { art() }
            end?.let { Box(Modifier.padding(top = 8.dp)) { it() } }
        }
        Spacer(Modifier.weight(1f))
        Text(title, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight(650)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (line.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            lineStart?.let { it(); Spacer(Modifier.width(7.dp)) }
            Text(line, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = scheme.onSurfaceVariant, maxLines = if (end == null) 2 else 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun HomeTile(art: @Composable () -> Unit, title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    HomeTile(art, title, AnnotatedString(line), onClick, modifier)

/** Two tiles of equal width and height, or [left] alone at full width when [right] is null. Each gets the weight and height to fill its half. */
@Composable
fun TilePair(left: @Composable (Modifier) -> Unit, right: (@Composable (Modifier) -> Unit)?, modifier: Modifier = Modifier) {
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).then(modifier).fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val half = Modifier.weight(1f).fillMaxHeight()
        left(half.splashTarget("tile0"))
        right?.invoke(half.splashTarget("tile1"))
    }
}

/** A 115 degree gradient like CSS: its line runs corner to corner of the box. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.slant(vararg stops: Pair<Float, Color>): Brush {
    val a = Math.toRadians(115.0)
    val dx = sin(a).toFloat(); val dy = -cos(a).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2
    val c = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(*stops, start = Offset(c.x - dx * half, c.y - dy * half), end = Offset(c.x + dx * half, c.y + dy * half))
}

/** Which look a time of day gets: Morning, Afternoon and Evening have their own, anything else is Night. */
internal fun bannerLook(kind: String) = if (kind in listOf("Morning", "Afternoon", "Evening")) kind else "Night"

/** One time of day as a 100 dp band: its own look per time of day, stars on the night one; words on the left, three tilted covers and a play button on the right. */
@Composable
fun TimeBanner(mix: TimeMix, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val dusk = mix.kind == "Evening"
    val morning = mix.kind == "Morning"
    val afternoon = mix.kind == "Afternoon"
    val night = bannerLook(mix.kind) == "Night"
    val dark = isDark()
    val text = when (bannerLook(mix.kind)) {
        "Morning" -> if (dark) Color.White else Color(0xFF2A1E10)
        "Afternoon" -> if (dark) Color.White else Color(0xFF0F2A36)
        else -> if (dark) Color.White else if (dusk) Color(0xFF22152A) else Color(0xFF161838)
    }
    // (position, size) of the stars on the night band
    val stars = if (dark) listOf(Triple(.62f, .22f, .5f), Triple(.48f, .70f, .5f), Triple(.74f, .54f, .75f), Triple(.88f, .16f, .5f)) else listOf(Triple(.62f, .22f, .5f), Triple(.74f, .54f, .75f))
    val starAlpha = if (dark) listOf(.7f, .45f, .55f, .5f) else listOf(.35f, .3f)
    val starColor = if (dark) Color.White else Color(0xFF262A66)
    Row(
        modifier.padding(horizontal = 20.dp).fillMaxWidth().height(100.dp).clip(RoundedCornerShape(22.dp))
            .drawBehind {
                val stops = when {
                    dusk && dark -> arrayOf(0f to Color(0xFF8A3F14), .55f to Color(0xFF6B2A3E), 1f to Color(0xFF3E1A3C))
                    dusk -> arrayOf(0f to Color(0xFFFAD3B4), .55f to Color(0xFFF1C3CF), 1f to Color(0xFFE4C2DD))
                    morning && dark -> arrayOf(0f to Color(0xFF9A6A1E), .55f to Color(0xFF6E4424), 1f to Color(0xFF2E2016))
                    morning -> arrayOf(0f to Color(0xFFFBE3B0), .55f to Color(0xFFF6D2A8), 1f to Color(0xFFEFC9B8))
                    afternoon && dark -> arrayOf(0f to Color(0xFF1F6A7A), .55f to Color(0xFF174A5E), 1f to Color(0xFF0D2230))
                    afternoon -> arrayOf(0f to Color(0xFFCDEBF2), .55f to Color(0xFFBFE0EC), 1f to Color(0xFFB3D3E6))
                    dark -> arrayOf(0f to Color(0xFF262A66), .55f to Color(0xFF15183A), 1f to Color(0xFF0B0C17))
                    else -> arrayOf(0f to Color(0xFFD6D9F4), .55f to Color(0xFFC6C9EC), 1f to Color(0xFFB9BCE0))
                }
                drawRect(slant(*stops))
                if (night) stars.forEachIndexed { i, (x, y, r) -> drawCircle(starColor.copy(alpha = starAlpha[i]), r.dp.toPx(), Offset(size.width * x, size.height * y)) }
            }
            .clickable(onClickLabel = "Play ${mix.title}", role = Role.Button, onClick = onPlay)
            .padding(start = 18.dp, end = 14.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(mix.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight(650)), color = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(mix.line, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = text.copy(alpha = if (dark) .8f else .78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.width(100.dp).height(72.dp)) {
            val rim = if (dark) Color.White.copy(alpha = .18f) else Color.White.copy(alpha = .7f)
            val shadow = if (dark) Color.Black.copy(alpha = .35f) else Color(0xFF15181C).copy(alpha = .18f)
            val shape = RoundedCornerShape(10.dp)
            mix.songs.take(3).forEachIndexed { i, s ->
                Cover(
                    s.id, s.thumbnailUrl, s.thumbPath, 54.dp,
                    Modifier.offset(x = (i * 23).dp, y = 8.dp).graphicsLayer { rotationZ = floatArrayOf(-10f, -1f, 9f)[i] }
                        .shadow(6.dp, shape, ambientColor = shadow, spotColor = shadow).border(1.5.dp, rim, shape),
                    radius = 10.dp,
                )
            }
        }
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (dark) Color.White else Color(0xFF15181C)), Alignment.Center) {
            Icon(Icons.Play, "Play ${mix.title}", Modifier.size(22.dp), tint = if (dark) Color(0xFF15181C) else Color.White)
        }
    }
}
