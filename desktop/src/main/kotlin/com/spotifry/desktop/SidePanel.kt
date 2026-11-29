package com.spotifry.desktop

import com.spotifry.music.data.source.isLocal
import com.spotifry.music.data.source.isRadio
import com.spotifry.music.data.source.toStation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
 * What plays, on the right, top down: the cover, name, three lines of lyrics and the next three songs. The controls are in
 * the bar below; × hides the panel.
 */
@Composable
fun SidePanel(services: Services, state: PlayerUiState, width: Dp, height: Dp, onClose: () -> Unit, onFullLyrics: () -> Unit, modifier: Modifier = Modifier) {
    val song = state.current
    val side = if (width < 380.dp) 24.dp else 28.dp
    Column(
        modifier.testTag("side-panel").width(width).fillMaxHeight().edgeLine().background(if (Palette.dark) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.45f))
            .verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = 120.dp, start = side, end = side),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Kicker("Playing", Modifier.weight(1f))
            Tip("Hide lyrics and up next") {
                Icon(Icons.Close, "Hide side panel", Modifier.size(36.dp).clip(CircleShape).press(onClick = onClose).padding(8.dp), tint = Palette.ink2)
            }
        }
        if (song == null) {
            Text("Nothing playing", fontFamily = Heading, fontSize = 24.sp, color = Palette.ink)
            Text("Pick a song and it shows up here.", color = Palette.ink2, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            return@Column
        }
        // the cover gives way when the window is short, so lyrics and what is up next stay in view
        SongCover(song, (height * 0.3f).coerceIn(150.dp, width - side * 2), RoundedCornerShape(14.dp), large = true)
        Text(song.title, fontFamily = Display, fontSize = 24.sp, lineHeight = 28.sp, maxLines = 2, color = Palette.ink, modifier = Modifier.padding(top = 16.dp))
        Text(song.artist, color = Palette.accent, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
        state.quality?.let { QualityPill(it, song.id, Modifier.padding(top = 12.dp)) }
        if (song.isRadio) OnAirLine(state.onAir, Modifier.padding(top = 12.dp), 16.sp)
        else {
            MiniLyrics(services, song, onFullLyrics, Modifier.padding(top = 18.dp).fillMaxWidth())
            UpNext(services, state, Modifier.padding(top = 26.dp))
        }
    }
}

/** The line before, the line being sung and the line after; then a way to the full lyrics, when there are any. */
@Composable
private fun MiniLyrics(services: Services, song: com.spotifry.music.data.source.Song, onFullLyrics: () -> Unit, modifier: Modifier) {
    val lyrics = lyricsFor(services, song)
    val position by services.player.position.collectAsState()
    val shift by services.library.settings.lyricsShift.collectAsState()
    val found = (lyrics as? LyricsState.Found)?.lyrics
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val lines: List<Pair<String, Boolean>>? = when (found) {
            is Lyrics.Timed -> found.lines.indexAt(position + (shift[song.id] ?: 0)).let { i ->
                (i - 1..i + 1).map { k -> (found.lines.getOrNull(k)?.text?.ifBlank { "♪" } ?: "") to (k == i) }
            }
            is Lyrics.Plain -> found.lines.filter { it.isNotBlank() }.take(3).map { it to false }
            null -> null
        }
        if (lines == null) {
            Text(if (lyrics == LyricsState.Loading) "Looking for lyrics…" else "No lyrics for this song", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Palette.ink2)
            return@Column
        }
        lines.forEach { (text, now) -> Text(text, fontFamily = Display, fontSize = 17.sp, lineHeight = 23.sp, color = if (now) Palette.ink else Palette.ink.copy(alpha = 0.38f), maxLines = 2) }
        Text("View full lyrics ›", color = Palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(6.dp)).press(onClick = onFullLyrics).padding(vertical = 4.dp))
    }
}

@Composable
private fun UpNext(services: Services, state: PlayerUiState, modifier: Modifier) {
    val upcoming = state.upNextIndices().filter { it != state.currentIndex }.take(3)
    Column(modifier) {
        Kicker("Up next", Modifier.padding(bottom = 6.dp))
        if (upcoming.isEmpty()) Text("Nothing after this song.", color = Palette.ink2, fontSize = 13.sp)
        upcoming.forEach { i ->
            val s = state.queue.getOrNull(i) ?: return@forEach
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).press { services.player.skipTo(i) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Cover(s.thumbnailUrl ?: s.localThumbPath, 42.dp, RoundedCornerShape(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.title, fontFamily = Display, fontSize = 15.sp, maxLines = 1, color = Palette.ink)
                    Artist(s, 12.sp)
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
            val panelTip = if (!panelAllowed) "No side panel on this page" else if (panelOn) "Hide lyrics and up next" else "Show lyrics and up next"
            Tip(panelTip) {
                Icon(Icons.Panel, panelTip, Modifier.size(34.dp).clip(CircleShape).press(enabled = panelAllowed, onClick = onPanel).padding(7.dp),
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
