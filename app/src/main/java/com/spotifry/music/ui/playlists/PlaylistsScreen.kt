package com.spotifry.music.ui.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.spotifry.music.ui.components.animationsOff
import com.spotifry.music.ui.theme.isDark
import kotlinx.coroutines.delay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifry.music.data.db.PlaylistWithCounts
import com.spotifry.music.data.db.SongEntity
import com.spotifry.music.data.source.Song
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.ScreenHeader
import com.spotifry.music.ui.components.EmptyState
import com.spotifry.music.ui.components.countsLabel
import com.spotifry.music.ui.components.PlaylistTile
import com.spotifry.music.ui.components.PlayButtons
import com.spotifry.music.ui.components.Pill
import com.spotifry.music.ui.components.SongRow

@Composable
fun PlaylistsScreen(vm: PlaylistsViewModel, importVm: ImportViewModel, onOpen: (Long) -> Unit, onSearch: (String) -> Unit, bottomInset: Dp, modifier: Modifier = Modifier, onShared: (com.spotifry.music.data.ShareText.Shared) -> Unit = {}, openLink: suspend (String) -> com.spotifry.music.data.ShareText.Shared? = { null }) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    val covers by vm.covers.collectAsStateWithLifecycle()
    val importing by importVm.state.collectAsStateWithLifecycle()
    val left by importVm.leftover.collectAsStateWithLifecycle()
    PlaylistsContent(playlists, onOpen, { creating = true }, modifier, bottomInset, covers, onImport = importVm::open, notFound = left?.missing?.size ?: 0, onReview = importVm::review)
    ImportSheet(
        importing, (importing as? ImportState.Done)?.let { covers[it.playlistId] }.orEmpty(), importVm::start,
        onOpen = { importVm.close(); onOpen(it) }, onSearch = { importVm.searchFor(it); onSearch("${it.title} ${it.artist}") },
        onRetry = importVm::retry, onClose = importVm::close, onCancel = importVm::cancel,
        onShared = { importVm.close(); onShared(it) }, openLink = openLink,
    )
    if (creating) NameDialog("New playlist", "Create", "", { creating = false }) { vm.create(it); creating = false }
}

@Composable
fun PlaylistsContent(playlists: List<PlaylistWithCounts>, onOpen: (Long) -> Unit, onNew: () -> Unit, modifier: Modifier = Modifier, bottomInset: Dp = 0.dp, covers: Map<Long, List<SongEntity>> = emptyMap(), onImport: () -> Unit = {}, notFound: Int = 0, onReview: () -> Unit = {}) {
    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            GridCells.Fixed(2), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomInset + 72.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    ScreenHeader("Playlists", Modifier.offset(x = (-20).dp), subtitle = if (playlists.isEmpty()) null else "${playlists.size} ${if (playlists.size == 1) "playlist" else "playlists"}")
                    if (notFound > 0) Pill(null, "$notFound not found from the import · search them", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, onReview, Modifier.padding(top = 16.dp, bottom = 4.dp))
                }
            }
            // the + is the one way to make a playlist, so the empty state does not repeat it
            if (playlists.isEmpty()) item(span = { GridItemSpan(2) }) { EmptyState("No playlists yet", "Tap +, then add songs from the three dots next to any song.") }
            items(playlists, key = { it.id }) { PlaylistTile(it, covers[it.id].orEmpty(), { onOpen(it.id) }) }
        }
        AddMenu(onNew, onImport, bottomInset.coerceAtLeast(16.dp))
    }
}

/** The + in the corner: opens to New playlist and Import a playlist, rising straight up over a dimmed page. */
@Composable
private fun BoxScope.AddMenu(onNew: () -> Unit, onImport: () -> Unit, bottom: Dp) {
    val scheme = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val still = remember { animationsOff(context) }
    BackHandler(open) { open = false }
    val turn by animateFloatAsState(if (open) 135f else 0f, if (still) snap() else spring(.55f, 500f), label = "plus turn")
    val shade by animateFloatAsState(if (open) 1f else 0f, tween(if (open) 200 else 160), label = "scrim")
    if (shade > 0f) Box(
        Modifier.matchParentSize().testTag("add scrim").graphicsLayer { alpha = shade }
            .background(if (isDark()) Color(0xFF060709).copy(alpha = .55f) else scheme.background.copy(alpha = .6f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close") { open = false },
    )
    listOf(Triple(Icons.PlaylistAdd, "New playlist", onNew), Triple(Icons.Download, "Import a playlist", onImport)).forEachIndexed { i, (icon, name, run) ->
        val rise = 64.dp * (i + 1)
        val shown = remember { Animatable(0f) }
        LaunchedEffect(open) {
            if (open) { delay(45L * i); shown.animateTo(1f, if (still) tween(120) else spring(.62f, 420f)) }
            else shown.animateTo(0f, tween(if (still) 120 else 160))
        }
        if (open || shown.value > 0f) Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = bottom + rise + 4.dp)
                .graphicsLayer {
                    val p = shown.value
                    alpha = p.coerceIn(0f, 1f)
                    if (!still) { val s = .4f + .6f * p; scaleX = s; scaleY = s; translationY = (1f - p) * rise.toPx(); transformOrigin = TransformOrigin(1f, .5f) }
                }
                .clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { open = false; run() }
                .semantics(mergeDescendants = true) {},
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            val edge = BorderStroke(1.dp, scheme.onSurface.copy(alpha = .08f))
            Text(
                name, Modifier.height(36.dp).clip(CircleShape).background(scheme.surfaceContainerHigh).border(edge, CircleShape).wrapContentHeight().padding(horizontal = 14.dp),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), color = scheme.onSurface,
            )
            Box(Modifier.size(48.dp).clip(CircleShape).background(scheme.surfaceContainerHigh).border(edge, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = scheme.onSurface)
            }
        }
    }
    FloatingActionButton(
        onClick = { open = !open },
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottom).size(56.dp),
        shape = CircleShape, containerColor = scheme.primary, contentColor = scheme.onPrimary,
    ) { Icon(Icons.Plus, if (open) "Close" else "Add a playlist", Modifier.size(26.dp).rotate(turn)) }
}

@Composable
fun NameDialog(title: String, confirm: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true, label = { Text("Name") }, shape = RoundedCornerShape(16.dp)) },
        confirmButton = { TextButton({ onConfirm(text) }, enabled = text.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
