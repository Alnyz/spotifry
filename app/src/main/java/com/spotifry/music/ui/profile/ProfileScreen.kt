package com.spotifry.music.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.NameStyle
import com.spotifry.music.data.Shown
import com.spotifry.music.data.longDuration
import com.spotifry.music.data.source.Song
import com.spotifry.music.player.clockText
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.CoverArt
import com.spotifry.music.ui.components.CoverBackdrop
import com.spotifry.music.ui.components.GlassButton
import com.spotifry.music.ui.components.GlassOnPhoto
import com.spotifry.music.ui.components.fadeOutBottom
import com.spotifry.music.ui.components.glass
import com.spotifry.music.ui.components.glassOnPage
import com.spotifry.music.ui.components.tintOf
import com.spotifry.music.ui.components.veilColors
import com.spotifry.music.ui.home.Bodoni
import com.spotifry.music.ui.names.StyledName
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun num(n: Int) = String.format(Locale.US, "%,d", n)

/**
 * The full profile, built like an album page: the banner across the top and blurred behind the page, the photo over its
 * lower edge, name, title, badges, Share and bio, then cards of what you play. Only the listener ever sees it.
 */
@Composable
fun ProfileScreen(
    state: ProfileState, nowPlaying: Song?, isPlaying: Boolean, position: () -> Long, durationMs: Long,
    banner: ImageBitmap?, photo: ImageBitmap?,
    onBack: () -> Unit, onEdit: () -> Unit, onShare: () -> Unit, onBadges: () -> Unit, onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    /** The listening page, from Top artists and On repeat. */
    onListening: () -> Unit = {},
    bottomInset: Dp = 0.dp,
    onPlayPause: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val statusH = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val art = rememberPageArt(banner, state)
    val cover = remember(art) { art?.let { tintOf(it.asAndroidBitmap()) } }
    val list = rememberLazyListState()
    // once the photo has scrolled away, a band of the page colour keeps the clock readable
    val shade by animateFloatAsState(if (list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 400) 1f else 0f, label = "status shade")
    val veilTop = veilColors(cover ?: scheme.primary).first
    val ink = if (scheme.background.luminance() < .5f) Color.White else scheme.onBackground
    val sub = ink.copy(alpha = .74f)
    val named = state.name.isNotEmpty()
    val earned = state.earned
    Box(modifier.fillMaxSize()) {
        // no banner: the page is coloured from the cover of the song played most
        CoverBackdrop(art, cover ?: scheme.primary, Modifier.matchParentSize())
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
            item { Box {
                com.spotifry.music.ui.theme.WhiteStatusIcons()
                Box(Modifier.fillMaxWidth().height(212.dp)) {
                    if (banner != null) Image(banner, null, Modifier.matchParentSize().fadeOutBottom(.55f), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .32f), .3f to Color.Transparent)))
                    GlassButton(onBack, true, 48.dp, GlassOnPhoto, Modifier.padding(start = 12.dp, top = statusH + 4.dp)) { Icon(Icons.Back, "Back", Modifier.size(22.dp)) }
                }
                // the 112 dp photo overlaps the banner by 66 dp; its frame (with none, a 4 dp ring of the page colour) is drawn
                // over it, and the 20 dp side padding leaves room for the widest frame
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 212.dp - 66.dp)) {
                    Box(Modifier.size(112.dp).graphicsLayer().photoFrame(state.frame, moving = true, pageColor = veilTop.copy(alpha = .85f)).clip(CircleShape)
                        .background(if (named) scheme.primary else scheme.surfaceContainerHigh), Alignment.Center) {
                        when {
                            photo != null -> Image(photo, "Your photo", Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                            named -> Text(state.name.first().uppercase(), color = scheme.onPrimary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                            else -> Icon(Icons.Person, null, Modifier.size(60.dp), tint = scheme.onSurfaceVariant)
                        }
                    }
                    StyledName(if (named) state.name else "Your profile", Shown.Text(NameStyle.CLASSIC), null, ink, ink, 44.sp, Modifier.padding(top = 14.dp))
                    val since = state.since
                    val line = when {
                        !named && state.photo.isEmpty() -> "Add a name, a photo and a banner"
                        state.title != null && since != null -> "${state.title} · since ${since.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))}"
                        else -> null
                    }
                    if (line != null) Text(line, Modifier.padding(top = 6.dp), color = sub, fontSize = 15.sp)
                    if (earned.isNotEmpty()) Row(
                        Modifier.padding(top = 14.dp).heightIn(min = 44.dp).clickable(role = Role.Button, onClick = onBadges)
                            .semantics(mergeDescendants = true) { contentDescription = "${earned.size} ${if (earned.size == 1) "badge" else "badges"}. See all" },
                        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
                    ) {
                        earned.take(4).forEach { BadgePin(it.id, true, 28.dp) }
                        if (earned.size > 4) Box(Modifier.height(24.dp).widthIn(min = 34.dp).glass(glassOnPage(), CircleShape).padding(horizontal = 10.dp), Alignment.Center) {
                            Text("+${earned.size - 4}", color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Row(Modifier.height(48.dp).clip(CircleShape).background(ink).clickable(role = Role.Button, onClick = onShare).padding(start = 18.dp, end = 22.dp),
                            Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            val on = if (ink == Color.White) lerpBlack(veilTop) else Color.White
                            Icon(Icons.Share, null, Modifier.size(20.dp), tint = on)
                            Text("Share", color = on, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        GlassButton(onEdit, true, 48.dp, glassOnPage()) { Icon(Icons.Edit, "Edit profile", Modifier.size(22.dp)) }
                        GlassButton(onListening, true, 48.dp, glassOnPage()) { Icon(Icons.Chart, "Your listening", Modifier.size(22.dp)) }
                    }
                    if (state.bio.isNotEmpty()) Text(state.bio, Modifier.padding(top = 18.dp).widthIn(max = 340.dp), color = ink, fontSize = 16.sp, lineHeight = 23.sp)
                }
            } }
            item { Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 22.dp), Arrangement.spacedBy(12.dp)) {
                if (nowPlaying != null) Card(Modifier.clickable(onClick = onOpenNowPlaying)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPlaying) Row(Modifier.padding(end = 8.dp).height(12.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
                            listOf(6, 12, 8).forEach { Box(Modifier.width(3.dp).height(it.dp).clip(RoundedCornerShape(2.dp)).background(ink)) }
                        }
                        Text("Now playing", color = sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                        CoverArt(nowPlaying.id, nowPlaying.thumbnailUrl, nowPlaying.localThumbPath, Modifier.size(64.dp), RoundedCornerShape(10.dp), large = false)
                        Column(Modifier.weight(1f)) {
                            Text(nowPlaying.title, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(nowPlaying.artist, color = sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        GlassButton(onPlayPause, true, 44.dp, glassOnPage()) {
                            Icon(if (isPlaying) Icons.Pause else Icons.Play, if (isPlaying) "Pause" else "Play", Modifier.size(22.dp))
                        }
                    }
                    if (durationMs > 0) Progress(position, durationMs, ink, sub)
                }

                Card {
                    state.since?.let { Header("Since ${it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))}", sub) }
                    val nums = listOf(state.plays to "plays", state.songs to "songs", state.artists to "artists", state.daysPlayed to "days played")
                    nums.chunked(2).forEach { pair ->
                        Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (n, label) ->
                                Column(Modifier.weight(1f)) {
                                    Text(num(n), color = ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                                    Text(label, color = sub, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    if (state.longestRun > 0) {
                        HorizontalDivider(Modifier.padding(top = 16.dp), color = ink.copy(alpha = .1f))
                        val days = if (state.longestRun == 1) "1 day in a row" else "${state.longestRun} days in a row"
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color = ink, fontWeight = FontWeight.SemiBold)) { append(days) }
                            append(", your longest.")
                        }, Modifier.padding(top = 14.dp), color = sub, fontSize = 14.sp)
                    }
                }

                if (state.topArtists.isNotEmpty()) Card {
                    Header("Top artists", sub, ink, onListening)
                    state.topArtists.take(3).forEachIndexed { i, a ->
                        if (i > 0) HorizontalDivider(color = ink.copy(alpha = .1f))
                        Row(Modifier.heightIn(min = 48.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            Text("${i + 1}", Modifier.width(18.dp), color = sub, fontFamily = Bodoni, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                            Text(a.name, Modifier.weight(1f), color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(longDuration(a.minutes), color = sub, fontSize = 14.sp)
                        }
                    }
                }

                if (state.topSongs.isNotEmpty()) Card {
                    Header("On repeat", sub, ink, onListening)
                    state.topSongs.take(6).chunked(3).forEach { row ->
                        Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) {
                            row.forEach { t ->
                                Column(Modifier.weight(1f)) {
                                    CoverArt(t.song.id, t.song.thumbnailUrl, t.song.thumbPath, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(14.dp), large = false)
                                    Text(t.song.title, Modifier.padding(top = 8.dp), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (t.plays == 1) "1 play" else "${num(t.plays)} plays", color = sub, fontSize = 12.sp)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }

                Card {
                    Header("Badges · ${earned.size} of ${state.badges.size}", sub, ink, onBadges)
                    if (earned.isNotEmpty()) Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
                        earned.take(4).forEach { b ->
                            Column(Modifier.weight(1f).clickable(onClick = onBadges), horizontalAlignment = Alignment.CenterHorizontally) {
                                BadgePin(b.id, true, 48.dp)
                                Text(b.id.title, Modifier.padding(top = 8.dp), color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp,
                                    textAlign = TextAlign.Center)
                            }
                        }
                        repeat(4 - minOf(4, earned.size)) { Spacer(Modifier.weight(1f)) }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    Icon(Icons.Lock, null, Modifier.size(15.dp), tint = sub)
                    Text("Only you see this. It stays on your phone.", color = sub, fontSize = 13.sp)
                }
            } }
        }
        Box(Modifier.fillMaxWidth().height(statusH + 20.dp).graphicsLayer { alpha = shade }.background(Brush.verticalGradient(0f to veilTop, .6f to veilTop.copy(alpha = .85f), 1f to veilTop.copy(alpha = 0f))))
    }
}

/** The dark text on the white Share pill: the page colour, darkened. */
private fun lerpBlack(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.Black, .3f)

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().glass(glassOnPage(), RoundedCornerShape(22.dp)).then(modifier).padding(16.dp), content = content)

/** A card's small heading; with [onAll], an "All" link on the right. */
@Composable
private fun Header(text: String, sub: Color, ink: Color = sub, onAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (onAll != null) Row(Modifier.offset(x = 6.dp).wrapContentHeight(unbounded = true).height(44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onAll).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("All", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Chevron, null, Modifier.size(18.dp), tint = ink)
        }
    }
}

/** The song's progress and times; reads [position] here only, so its ticks redraw just this bar. */
@Composable
private fun Progress(position: () -> Long, durationMs: Long, ink: Color, sub: Color) {
    val at = position()
    Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = .18f))) {
        val f = if (durationMs > 0) (at.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(ink))
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.SpaceBetween) {
        Text(clockText(at), color = sub, fontSize = 12.sp)
        Text(clockText(durationMs), color = sub, fontSize = 12.sp)
    }
}
