package com.spotifry.desktop

import com.spotifry.music.data.source.isLocal
import com.spotifry.music.data.source.isRadio
import com.spotifry.music.data.source.toStation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.Lyrics
import kotlinx.coroutines.launch
import com.spotifry.music.data.indexAt
import com.spotifry.music.player.MusicPlayer
import com.spotifry.music.player.PlayerUiState
import com.spotifry.music.player.RepeatMode

/** Where the choice to show or hide the side panel is kept. */
const val SIDE_PANEL_KEY = "desktop_side_panel"

/**
 * The ground under the right column, from the window's top edge to its bottom: a shade darker than the window, lit from
 * the top in the playing cover's colour. The top bar's controls sit on it.
 */
@Composable
fun PanelSurface(base: Color, glow: Color, width: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier.width(width).fillMaxHeight().edgeLine()
        .background(if (Palette.dark) androidx.compose.ui.graphics.lerp(base, Color.Black, .22f) else androidx.compose.ui.graphics.lerp(base, Color.White, .45f))
        .drawBehind {
            val h = 460.dp.toPx()
            drawRect(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    0f to glow.copy(alpha = if (Palette.dark) .55f else .38f), .45f to glow.copy(alpha = if (Palette.dark) .18f else .12f), .75f to Color.Transparent,
                    center = androidx.compose.ui.geometry.Offset(size.width * .7f, -h * .1f), radius = size.width * 1.2f,
                ),
                size = androidx.compose.ui.geometry.Size(size.width, h),
            )
        },
) { content() }

/**
 * What plays, on the right, top down: the cover and name, then the lyrics and what comes next, each under a quiet
 * heading. The controls are in the bar below and in the top bar's set above.
 */
@Composable
fun SidePanel(services: Services, state: PlayerUiState, width: Dp, height: Dp, onFullLyrics: () -> Unit, modifier: Modifier = Modifier) {
    val song = state.current
    Column(modifier.testTag("side-panel").width(width).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = TOP_BAR + 16.dp, bottom = 130.dp, start = 24.dp, end = 24.dp)) {
        if (song == null) {
            Box(Modifier.size(112.dp).clip(RoundedCornerShape(10.dp)).background(Palette.ink.copy(alpha = 0.07f)).border(1.dp, Palette.ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Note, null, Modifier.size(34.dp), tint = Palette.ink.copy(alpha = 0.34f))
            }
            Text("Nothing playing", fontFamily = Heading, fontSize = 22.sp, color = Palette.ink, modifier = Modifier.padding(top = 18.dp))
            Text("Pick a song and it shows up here.", color = Palette.ink2, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 6.dp))
            return@Column
        }
        val name: @Composable (androidx.compose.ui.unit.TextUnit) -> Unit = { size ->
            Column {
                Text(song.title, fontFamily = Heading, fontSize = size, lineHeight = size * 1.15f, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = Palette.ink)
                Text(song.artist, color = Palette.ink2, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                state.quality?.let { QualityPill(it, song.id, Modifier.padding(top = 10.dp)) }
            }
        }
        // a short window puts a small cover beside the name, so the lyrics and what is next stay in view
        if (height < 960.dp) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SongCover(song, 112.dp, RoundedCornerShape(10.dp), large = true)
            Box(Modifier.weight(1f)) { name(21.sp) }
        } else Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            SongCover(song, width - 48.dp, RoundedCornerShape(12.dp), large = true)
            name(24.sp)
        }
        if (song.isRadio) PanelSection("On air", { Text("LIVE", color = Palette.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Palette.accent.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 4.dp)) }) {
            Text(state.onAir ?: "Live radio", fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, color = Palette.ink, maxLines = 2)
            Text(song.title, fontSize = 14.sp, color = Palette.ink2, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
        } else {
            MiniLyrics(services, song, onFullLyrics)
            UpNext(services, state)
        }
    }
}

/** A part of the panel: a hairline above, a quiet heading with its one action on the right, then what it holds. */
@Composable
private fun PanelSection(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val hair = Palette.ink.copy(alpha = 0.08f)
    Column(Modifier.padding(top = 26.dp).fillMaxWidth().drawBehind { drawLine(hair, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(22.dp).padding(bottom = 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.ink2, modifier = Modifier.weight(1f))
            action?.invoke()
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** The line before, the line being sung and the line after, under "Lyrics", with a way to the full lyrics when there are any. */
@Composable
private fun MiniLyrics(services: Services, song: com.spotifry.music.data.source.Song, onFullLyrics: () -> Unit) {
    val lyrics = lyricsFor(services, song)
    val position by services.player.position.collectAsState()
    val shift by services.library.settings.lyricsShift.collectAsState()
    val found = (lyrics as? LyricsState.Found)?.lyrics
    val lines: List<Pair<String, Boolean>>? = when (found) {
        is Lyrics.Timed -> found.lines.indexAt(position + (shift[song.id] ?: 0)).let { i ->
            (i - 1..i + 1).map { k -> (found.lines.getOrNull(k)?.text?.ifBlank { "♪" } ?: "") to (k == i) }
        }
        is Lyrics.Plain -> found.lines.filter { it.isNotBlank() }.take(3).map { it to false }
        null -> null
    }
    PanelSection("Lyrics", if (lines == null) null else { {
        Text("Full lyrics ›", color = Palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).press(onClick = onFullLyrics).padding(horizontal = 8.dp, vertical = 4.dp))
    } }) {
        if (lines == null) Text(if (lyrics == LyricsState.Loading) "Looking for lyrics…" else "No lyrics for this song", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Palette.ink2)
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lines.forEach { (text, now) -> Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, color = if (now) Palette.ink else Palette.ink.copy(alpha = 0.34f), maxLines = 2) }
        }
    }
}

@Composable
private fun UpNext(services: Services, state: PlayerUiState) {
    val upcoming = state.upNextIndices().filter { it != state.currentIndex }.take(3)
    PanelSection("Up next") {
        if (upcoming.isEmpty()) Text("Nothing after this song.", color = Palette.ink2, fontSize = 13.sp)
        upcoming.forEach { i ->
            val s = state.queue.getOrNull(i) ?: return@forEach
            val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val hot by src.collectIsHoveredAsState()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).press(src) { services.player.skipTo(i) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Cover(s.thumbnailUrl ?: s.localThumbPath, 44.dp, RoundedCornerShape(7.dp))
                    // hovered: a play mark over the cover
                    if (hot) Icon(Icons.Play, "Play ${s.title}", Modifier.size(18.dp), tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(s.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = Palette.ink)
                    Artist(s, 12.5.sp)
                }
            }
        }
    }
}

/** One round icon button in the bar, with its name shown on hover. */
@Composable
private fun BarIcon(icon: ImageVector, name: String, tint: Color, pad: Dp = 6.dp, onClick: () -> Unit) =
    Tip(name) { Icon(icon, name, Modifier.size(34.dp).clip(CircleShape).press(onClick = onClick).padding(pad), tint = tint) }

/** The player along the bottom: song on the left, controls and seek in the middle, save, more, queue and volume on the right. */
@Composable
fun PlayerBar(
    services: Services, state: PlayerUiState, haze: dev.chrisbanes.haze.HazeState, queueOpen: Boolean, onQueue: () -> Unit, onToggle: () -> Unit,
    /** The side panel: shown, and whether this page can have it at all. */
    panelOn: Boolean, panelAllowed: Boolean, onPanel: () -> Unit, onEqualizer: () -> Unit,
    /** A click on the bar away from its buttons: Now playing. */
    onOpen: () -> Unit, modifier: Modifier = Modifier,
) {
    val player = services.player
    val song = state.current ?: return
    Row(
        // the bar takes every click on it, so none falls through to the page behind
        modifier.testTag("player-bar").fillMaxWidth().height(84.dp).clip(RoundedCornerShape(18.dp)).press(tint = false, onClick = onOpen)
            // real glass: what scrolls behind the bar is blurred, then tinted
            .hazeEffect(haze) {
                style = HazeStyle(backgroundColor = Palette.bg, tint = HazeTint((if (Palette.dark) Color.Black else Color.White).copy(alpha = if (Palette.dark) 0.4f else 0.5f)), blurRadius = 28.dp)
            }
            .border(1.dp, Palette.ink.copy(alpha = 0.1f), RoundedCornerShape(18.dp)).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SongCover(song, 56.dp, RoundedCornerShape(8.dp))
            Column {
                Text(song.title, fontFamily = Display, fontSize = 17.sp, maxLines = 1, color = Palette.ink)
                Text(if (rememberSlow(state.loading)) SLOW_TEXT else if (song.isRadio) state.onAir ?: song.artist else song.artist, fontSize = 13.sp, maxLines = 1, color = Palette.ink2)
            }
        }
        Column(Modifier.weight(1.6f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                // steps through off, Shuffle, Smart shuffle, as on the phone
                if (!song.isRadio) BarIcon(if (state.smart) Icons.SmartShuffle else Icons.Shuffle, when { state.smart -> "Smart shuffle on"; state.shuffle -> "Shuffle on"; else -> "Shuffle off" }, if (state.shuffle) Palette.accent else Palette.ink2) { player.cycleShuffle() }
                if (!song.isRadio) BarIcon(Icons.Prev, "Previous", Palette.ink, 4.dp) { player.previous() }
                Tip(if (state.wantsPlay) "Pause" else "Play") {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Palette.ink).press(onClick = onToggle), contentAlignment = Alignment.Center) {
                        PlayGlyph(state, 26.dp, Palette.bg)
                    }
                }
                if (!song.isRadio) BarIcon(Icons.Next, "Next", Palette.ink, 4.dp) { player.next() }
                if (!song.isRadio) BarIcon(if (state.repeatMode == RepeatMode.ONE) Icons.RepeatOne else Icons.Repeat, when (state.repeatMode) { RepeatMode.ALL -> "Repeat all"; RepeatMode.ONE -> "Repeat this song"; else -> "Repeat off" }, if (state.repeatMode != RepeatMode.OFF) Palette.accent else Palette.ink2) { player.cycleRepeat() }
            }
            if (song.isRadio) Box(Modifier.fillMaxWidth().height(20.dp), Alignment.Center) { Text("LIVE", color = Palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) } else BarSeek(player, state)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            val lib = services.library
            val scope = rememberCoroutineScope()
            val savedSongs by lib.db.songs().observeSaved().collectAsState(emptyList())
            val saved = savedSongs.any { it.id == song.id }
            if (song.isRadio) {
                val stars by lib.radioFavourites.stations.collectAsState()
                StarButton(stars.any { "radio:${it.uuid}" == song.id }, song.title) { lib.radioFavourites.toggle(song.toStation()) }
            } else if (!song.isLocal) BarIcon(if (saved) Icons.Check else Icons.Download, if (saved) "Saved on this computer" else "Save on this computer", if (saved) Palette.accent else Palette.ink2, 7.dp) {
                scope.launch { if (saved) lib.downloads.remove(song.id) else lib.downloads.save(song) }
            }
            var menu by remember { mutableStateOf(false) }
            if (!song.isRadio) Box {
                BarIcon(Icons.More, "More", Palette.ink2) { menu = true }
                if (menu) SongMenu(services, song, { menu = false }) {}
            }
            BarIcon(Icons.Queue, "Queue", if (queueOpen) Palette.accent else Palette.ink2, 6.dp, onQueue)
            BarIcon(Icons.Equalizer, "Equalizer", Palette.ink2, 7.dp, onEqualizer)
            val panelTip = panelTip(panelOn, panelAllowed)
            Tip(panelTip) {
                Icon(if (panelOn && panelAllowed) Icons.PanelOn else Icons.Panel, panelTip, Modifier.size(34.dp).clip(CircleShape).press(enabled = panelAllowed, onClick = onPanel).padding(7.dp),
                    tint = if (!panelAllowed) Palette.ink2.copy(alpha = 0.35f) else if (panelOn) Palette.accent else Palette.ink2)
            }
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Volume, "Volume", Modifier.size(20.dp), tint = Palette.ink2)
            var volume by remember { mutableStateOf(100f) }
            // in Discord each listener sets the bot's volume for themselves
            if (discordChannel(services) != null) Tip("Set the bot's volume in Discord") { Track(100f, 100f, Palette.ink2.copy(alpha = 0.35f), {}, {}, Modifier.padding(start = 8.dp).width(110.dp)) }
            else Track(volume, 100f, Palette.ink2, { volume = it; services.setVolume(it.toInt()) }, {}, Modifier.padding(start = 8.dp).width(110.dp))
        }
    }
}

/** Seek bar with the time on each side, in one line. */
@Composable
private fun BarSeek(player: MusicPlayer, s: PlayerUiState) {
    val position by player.position.collectAsState()
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = s.durationMs.toFloat().coerceAtLeast(1f)
    val shown = (dragging ?: position.toFloat()).coerceIn(0f, max)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TimeText(clock(shown.toLong()), Palette.ink.copy(alpha = 0.5f), 12.sp)
        Track(shown, max, Palette.accent, { dragging = it }, { dragging?.let { player.seekTo(it.toLong()) }; dragging = null }, Modifier.weight(1f))
        // the only sign a song is trimmed: scissors before its length
        if (s.trim?.isWhole == false) Tip("Trimmed") { Icon(Icons.Cut, "Trimmed", Modifier.size(13.dp), tint = Palette.ink.copy(alpha = 0.5f)) }
        TimeText(clock(s.durationMs), Palette.ink.copy(alpha = 0.5f), 12.sp)
    }
}
