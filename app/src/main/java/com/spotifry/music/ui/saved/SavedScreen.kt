package com.spotifry.music.ui.saved

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import com.spotifry.music.data.AUDIO_PERMISSION
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.spotifry.music.data.RestoreStatus
import com.spotifry.music.ui.settings.switchColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifry.music.data.source.Song
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.EmptyState
import com.spotifry.music.ui.components.ScreenHeader
import com.spotifry.music.ui.components.SongRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp

@Composable
fun SavedScreen(vm: SavedViewModel, onFindSong: () -> Unit, onMore: (Song) -> Unit, bottomInset: Dp, modifier: Modifier = Modifier, onSaving: () -> Unit = {}) {
    val view by vm.view.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(vm.allowed()) }
    // Android asks its own question; a no leaves the card in place
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it; if (it) vm.refreshPhone() }
    // showing a list that has phone files reads them again, so new ones show up
    LaunchedEffect(view.filter) { if (view.filter != SavedFilter.Offline && view.filter != SavedFilter.NotCopied) { allowed = vm.allowed(); vm.refreshPhone() } }
    // back from Android's settings with access given
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { val now = vm.allowed(); if (now != allowed) { allowed = now; vm.refreshPhone() } }
    val left by vm.restoreLeft.collectAsStateWithLifecycle()
    val queue = vm.restore
    val pending by vm.downloads.pending.collectAsStateWithLifecycle()
    val failed by vm.downloads.failed.collectAsStateWithLifecycle()
    val done by vm.downloads.doneSinceIdle.collectAsStateWithLifecycle()
    // saved songs with no copy in the Music folder yet; looked at again after every copy
    val context = androidx.compose.ui.platform.LocalContext.current
    val savedNow by vm.saved.collectAsStateWithLifecycle()
    val copies by com.spotifry.music.data.exportTick.collectAsStateWithLifecycle()
    // null until looked at: the Not copied list shows nothing rather than a wrong "Everything is copied"
    var uncopied by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(savedNow, copies) {
        uncopied = if (!com.spotifry.music.data.canExport) emptySet() else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            savedNow.filter { e -> e.filePath?.let { !com.spotifry.music.data.isExported(context, it, e.title, e.artist) } == true }.map { it.id }.toSet()
        }
    }
    SavedContent(
        view, vm::pick, onFindSong, vm::play, onMore, modifier, bottomInset, onShuffle = vm::shuffle, uncopied = uncopied, counts = counts,
        phoneAllowed = allowed, onAllow = { ask.launch(AUDIO_PERMISSION) },
        savingStrip = if (pending.isEmpty() && failed.isEmpty()) null else ({ SavingStrip(pending.size, done, failed.size, onSaving) }),
        restoreCard = if (queue == null || left == 0) null else ({
            val status by queue.status.collectAsStateWithLifecycle()
            RestoreCard(left, status, queue::start, queue::stop, queue::forget)
        }),
    )
}

/** After a restore: the songs that were saved on the old phone, waiting to be downloaded again, a few GB at most only if asked. */
@Composable
internal fun RestoreCard(left: Int, status: RestoreStatus, onDownload: (wifiOnly: Boolean) -> Unit, onStop: () -> Unit, onForget: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var wifiOnly by rememberSaveable { mutableStateOf(true) }
    val songs = "$left ${if (left == 1) "song" else "songs"}"
    val (title, body) = when (status) {
        RestoreStatus.Running -> "Downloading your saved songs" to "$songs left. You can keep listening."
        RestoreStatus.NeedsWifi -> "$songs waiting for Wi-Fi" to "Connect to Wi-Fi, or turn off Wi-Fi only."
        is RestoreStatus.Failed -> "${status.count} ${if (status.count == 1) "song" else "songs"} didn't download" to "Check your connection, then try again."
        RestoreStatus.Idle -> "$songs ${if (left == 1) "was" else "were"} saved on your old phone" to "Their music files didn't come with the backup."
    }
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surface).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        Text(body, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        if (status == RestoreStatus.Running) {
            Row(Modifier.fillMaxWidth(), Arrangement.End) { TextButton(onStop) { Text("Stop") } }
            return@Column
        }
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).toggleable(wifiOnly, role = Role.Switch) { wifiOnly = it },
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Text("Wi-Fi only", style = MaterialTheme.typography.bodyMedium)
            Switch(wifiOnly, null, colors = switchColors())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button({ onDownload(wifiOnly) }) { Text("Download $songs") }
            Spacer(Modifier.weight(1f))
            TextButton(onForget) { Text("Forget them", color = scheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun SavedContent(
    view: SavedView, onFilter: (SavedFilter) -> Unit, onFindSong: () -> Unit, onPlay: (List<Song>, Int) -> Unit, onMore: (Song) -> Unit,
    modifier: Modifier = Modifier, bottomInset: Dp = 0.dp,
    onShuffle: (List<Song>) -> Unit = {}, phoneAllowed: Boolean = true, onAllow: () -> Unit = {},
    restoreCard: (@Composable () -> Unit)? = null,
    /** Above the restore card: how far the songs being saved are. */
    savingStrip: (@Composable () -> Unit)? = null,
    uncopied: Set<String>? = emptySet(),
    /** Songs per filter for the menu; Not copied comes from [uncopied]. */
    counts: Map<SavedFilter, Int> = emptyMap(),
) {
    val rows = if (view.filter != SavedFilter.NotCopied) view.rows else uncopied?.let { u -> view.rows.filter { it.song.id in u } }.orEmpty()
    val looking = view.filter == SavedFilter.NotCopied && uncopied == null
    val songs = remember(rows) { rows.map { it.song } }
    val asking = view.filter == SavedFilter.Phone && !phoneAllowed
    val rowPad = Modifier.padding(start = 20.dp, end = 8.dp)
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomInset + 16.dp)) {
        item { ScreenHeader("Saved") }
        item {
            val shown = counts + (SavedFilter.NotCopied to (uncopied?.size ?: 0)) + (view.filter to rows.size)
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                FilterMenu(view.filter, shown, onFilter)
                Spacer(Modifier.weight(1f))
                if (!looking && !asking && rows.isNotEmpty()) {
                    val scheme = MaterialTheme.colorScheme
                    TextButton({ onShuffle(songs) }, Modifier.height(40.dp), colors = ButtonDefaults.textButtonColors(contentColor = scheme.onSurface), contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Icon(Icons.Shuffle, null, Modifier.size(20.dp))
                        Text("Shuffle", Modifier.padding(start = 6.dp), style = calmText)
                    }
                    Box(Modifier.size(48.dp).clip(CircleShape).background(scheme.primary).clickable(role = Role.Button) { onPlay(songs, 0) }.semantics { contentDescription = "Play" }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Play, null, Modifier.size(24.dp), tint = scheme.onPrimary)
                    }
                }
            }
        }
        val savedList = view.filter == SavedFilter.All || view.filter == SavedFilter.Offline
        if (savingStrip != null && savedList) item { savingStrip() }
        if (restoreCard != null && savedList) item { restoreCard() }
        when {
            looking -> {}
            asking -> item { AskCard(onAllow) }
            rows.isEmpty() -> item { Empty(view.filter, phoneAllowed, onFindSong) }
            else -> {
                item { Spacer(Modifier.height(4.dp)) }
                itemsIndexed(rows, key = { _, r -> r.song.id }) { i, r ->
                    SongRow(r.song, r.saved, { onPlay(songs, i) }, { onMore(r.song) }, rowPad, localCover = r.song.localThumbPath, subtitleExtra = if (uncopied?.contains(r.song.id) == true) "not in Music folder yet" else null)
                }
            }
        }
    }
}

private val calmText = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

/** "All · 34 ▾": the picked filter and its count; opens a menu of every filter with its count. */
@Composable
private fun FilterMenu(picked: SavedFilter, counts: Map<SavedFilter, Int>, onFilter: (SavedFilter) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.height(40.dp).clip(CircleShape).background(scheme.surfaceContainerHigh).clickable(onClickLabel = "Choose what to show") { open = true }.padding(start = 16.dp, end = 12.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
        ) {
            Text("${picked.label} · ${counts[picked] ?: 0}", style = calmText, color = scheme.onSurface, maxLines = 1)
            Icon(Icons.Down, null, Modifier.size(20.dp), tint = scheme.onSurface)
        }
        DropdownMenu(open, { open = false }, Modifier.width(220.dp).selectableGroup(), offset = DpOffset(0.dp, 6.dp), shape = RoundedCornerShape(20.dp), containerColor = scheme.surfaceContainerHigh) {
            SavedFilter.entries.filter { it != SavedFilter.NotCopied || com.spotifry.music.data.canExport }.forEach { f ->
                val on = f == picked
                Row(
                    Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) scheme.onSurface.copy(alpha = .08f) else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { open = false; onFilter(f) }.padding(horizontal = 14.dp),
                    Arrangement.SpaceBetween, Alignment.CenterVertically,
                ) {
                    Text(f.label, style = calmText.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Medium), color = scheme.onSurface)
                    Text("${counts[f] ?: 0}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Empty(filter: SavedFilter, phoneAllowed: Boolean, onFindSong: () -> Unit) = when (filter) {
    SavedFilter.All -> EmptyState("Nothing here yet", if (phoneAllowed) "Save a song from search, or add music files to this phone, and it shows up here." else "Save a song from search, or allow music on this phone, and it shows up here.", "Find a song to save", onFindSong)
    SavedFilter.Offline -> EmptyState("Nothing saved yet", "Open any song and tap “Save on this phone”. It will play here without internet.", "Find a song to save", onFindSong)
    SavedFilter.Phone -> EmptyState("No music files found", "Songs you copy or download to this phone, like MP3s, show up here.")
    SavedFilter.Lately -> EmptyState("Nothing played lately", "Saved songs and music from this phone that you play show up here, newest first.")
    SavedFilter.NotCopied -> EmptyState("Everything is copied", "Every saved song has a copy in your Music folder.")
}

/** First visit to "On this phone": what it does, and the button that makes Android ask. */
@Composable
private fun AskCard(onAllow: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(scheme.surface).padding(horizontal = 20.dp, vertical = 22.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(Icons.Note, null, Modifier.size(28.dp), tint = scheme.primary)
        }
        Text("Play the music on your phone", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            "Songs you already have, like MP3s you copied over or downloaded elsewhere, show up here and in search, next to YouTube songs.",
            style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Button(onAllow, Modifier.padding(top = 10.dp).fillMaxWidth().defaultMinSize(minHeight = 48.dp), shape = CircleShape) { Text("Allow access to music") }
    }
}
