package com.spotifry.music.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.lerp
import com.spotifry.music.ui.components.blurOf
import com.spotifry.music.ui.components.drawCoverBackdrop
import com.spotifry.music.ui.components.hueShift
import com.spotifry.music.ui.components.veilColors
import dev.chrisbanes.haze.HazeState
import com.spotifry.music.ui.theme.cardGlass
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.spotifry.music.ui.components.GlassOnPhoto
import com.spotifry.music.ui.components.LocalImageClient
import com.spotifry.music.ui.components.coverBitmap
import com.spotifry.music.ui.components.glass
import com.spotifry.music.ui.components.glassOnPage
import com.spotifry.music.ui.components.tintOf
import com.spotifry.music.ui.theme.isDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spotifry.music.data.db.PlaylistWithCounts
import com.spotifry.music.data.hourKind
import com.spotifry.music.data.TimeMix
import com.spotifry.music.data.pickTimeMixes
import com.spotifry.music.data.db.SongEntity
import com.spotifry.music.data.source.Song
import com.spotifry.music.player.PlayerUiState
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.CoverArt
import com.spotifry.music.ui.components.ErrorRow
import com.spotifry.music.ui.components.CardRowShape
import com.spotifry.music.ui.components.FADE_MS
import com.spotifry.music.ui.components.fadeIn
import kotlinx.coroutines.delay
import com.spotifry.music.ui.components.LoadingBox
import com.spotifry.music.ui.components.LoadingShapes
import com.spotifry.music.ui.components.PlaylistTile
import com.spotifry.music.ui.components.SectionTitle
import com.spotifry.music.ui.splashTarget
import java.time.LocalTime

@Composable
fun HomeScreen(
    vm: HomeViewModel, onMore: (Song) -> Unit, bottomInset: Dp,
    modifier: Modifier = Modifier, onOpenSettings: () -> Unit = {},
    /** The year of the Spotifried story that is ready, shown as a small button beside Settings; null for none. */
    recapYear: Int? = null, onRecap: () -> Unit = {},
    listening: @Composable () -> Unit = {}, top: @Composable () -> Unit = {},
    artists: ArtistsHome = ArtistsHome(), onOpenArtist: (com.spotifry.music.data.PickedArtist) -> Unit = {}, onPickArtists: () -> Unit = {},
    player: PlayerUiState = PlayerUiState(), onToggle: () -> Unit = {}, onPause: () -> Unit = {}, onOpenPlayer: () -> Unit = {},
    playlists: List<PlaylistWithCounts> = emptyList(), libraryRead: Boolean = true, covers: Map<Long, List<SongEntity>> = emptyMap(),
    onOpenPlaylist: (Long) -> Unit = {}, onPlayPlaylist: (PlaylistWithCounts) -> Unit = {},
    onSearch: () -> Unit = {}, onImport: () -> Unit = {}, onMood: (Mood) -> Unit = {},
    onForYouMore: (Song) -> Unit = onMore,
    photo: ImageBitmap? = null, onOpenProfile: () -> Unit = {},
) {
    val recent by vm.recentOrNull.collectAsStateWithLifecycle()
    val forYou by vm.forYou.collectAsStateWithLifecycle()
    // Home is on screen: For you may rebuild, and holds a new list back once its row has been touched
    DisposableEffect(vm) { vm.homeVisible(true); onDispose { vm.homeVisible(false) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.homeVisible(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { vm.homeVisible(false) }
    val saved by vm.savedIds.collectAsStateWithLifecycle()
    val savedRead by vm.savedRead.collectAsStateWithLifecycle()
    val most by vm.mostPlayed.collectAsStateWithLifecycle()
    val mixes by vm.timeMixes.collectAsStateWithLifecycle()
    HomeContent(
        recent = recent.orEmpty(), loading = recent == null || !savedRead || !libraryRead, savedIds = saved, mostPlayed = most.orEmpty(), mostRead = most != null, timeMixes = pickTimeMixes(mixes, LocalTime.now().hour),
        onPlay = vm::play, onMore = onMore, modifier = modifier, bottomInset = bottomInset,
        onOpenSettings = onOpenSettings, recapYear = recapYear, onRecap = onRecap, listening = listening, top = top,
        artists = artists, onOpenArtist = onOpenArtist, onPickArtists = onPickArtists,
        player = player, onToggle = onToggle, onPause = onPause, onOpenPlayer = onOpenPlayer, playlists = playlists, covers = covers,
        onOpenPlaylist = onOpenPlaylist, onPlayPlaylist = onPlayPlaylist, onSearch = onSearch, onImport = onImport, onMood = onMood,
        forYou = forYou, onForYouMore = onForYouMore, onForYouTouched = vm::forYouTouched, photo = photo, onOpenProfile = onOpenProfile,
    )
}

@Composable
fun HomeContent(
    recent: List<SongEntity>, savedIds: Set<String>,
    onPlay: (List<Song>, Int, String) -> Unit, onMore: (Song) -> Unit,
    modifier: Modifier = Modifier, bottomInset: Dp = 0.dp,
    mostPlayed: List<SongEntity> = emptyList(), mostRead: Boolean = true, onOpenSettings: () -> Unit = {}, recapYear: Int? = null, onRecap: () -> Unit = {},
    /** The history, saved songs or playlists aren't read yet, so nothing can be said about this person. */
    loading: Boolean = false,
    /** Shown under the greeting: the update card when there is one. */
    top: @Composable () -> Unit = {},
    /** Shown under the hero: the ways into Your rotation and Radio. */
    listening: @Composable () -> Unit = {},
    /** The artists picked on first launch, and their songs. */
    artists: ArtistsHome = ArtistsHome(), onOpenArtist: (com.spotifry.music.data.PickedArtist) -> Unit = {}, onPickArtists: () -> Unit = {},
    player: PlayerUiState = PlayerUiState(), onToggle: () -> Unit = {}, onPause: () -> Unit = {}, onOpenPlayer: () -> Unit = {},
    playlists: List<PlaylistWithCounts> = emptyList(), covers: Map<Long, List<SongEntity>> = emptyMap(),
    onOpenPlaylist: (Long) -> Unit = {}, onPlayPlaylist: (PlaylistWithCounts) -> Unit = {},
    onSearch: () -> Unit = {}, onImport: () -> Unit = {}, onMood: (Mood) -> Unit = {},
    /** Mixes of the songs most played at a time of day, already picked for the hour. */
    timeMixes: List<TimeMix> = emptyList(),
    /** For you: null while it's read for the first time, empty when there is none. */
    forYou: List<Song>? = emptyList(), onForYouMore: (Song) -> Unit = onMore, onForYouTouched: () -> Unit = {},
    /** The profile photo from Settings; null shows the person icon. */
    photo: ImageBitmap? = null, onOpenProfile: () -> Unit = {},
) {
    val songs = recent.map { it.toSong() }
    // a song that has run to its end is back to being the last one played
    val inPlayer = player.current?.takeUnless { player.ended }
    val heroSong = inPlayer ?: songs.firstOrNull()
    val otherSongs = recent.withIndex().filter { it.value.id != heroSong?.id }
    val otherLists = playlists.sortedByDescending { it.id }
    val client = LocalImageClient.current
    val files = LocalContext.current.contentResolver
    val art by produceState<ImageBitmap?>(null, heroSong?.id, client) {
        value = heroSong?.let { withContext(Dispatchers.IO) { coverBitmap(client, it.thumbnailUrl, it.localThumbPath, files) }?.asImageBitmap() }
    }
    val cover = remember(art) { art?.let { tintOf(it.asAndroidBitmap()) } }
    val mixSong = recent.firstOrNull()
    val mixArt by produceState<ImageBitmap?>(null, mixSong?.id, client) {
        value = mixSong?.let { withContext(Dispatchers.IO) { coverBitmap(client, it.thumbnailUrl, it.thumbPath, files) }?.asImageBitmap() }
    }
    val mixWash = remember(mixArt) { mixArt?.let { tintOf(it.asAndroidBitmap()) } }
    val blur by produceState<ImageBitmap?>(null, art) { value = art?.let { withContext(Dispatchers.Default) { blurOf(it.asAndroidBitmap()).asImageBitmap() } } }
    val page = rememberLazyListState()
    val strip = remember { HazeState() }
    // shapes were up and the real shelves are replacing them: the rows fade in once, then nothing animates
    val shapes = loading || artists.loading || !mostRead
    var hadShapes by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(shapes) { if (shapes) hadShapes = true else { delay(FADE_MS + 100L); settled = true } }
    val fade = hadShapes && !settled
    Box(modifier.fillMaxSize()) {
    val performance = com.spotifry.music.ui.theme.LocalPerformance.current
    Box(Modifier.fillMaxSize().then(if (performance) Modifier else Modifier.hazeSource(strip))) {
    HomeBackdrop(blur, cover, heroSong != null)
    LazyColumn(Modifier.fillMaxSize(), state = page, contentPadding = PaddingValues(bottom = bottomInset + 20.dp)) {
        item { TopRow(photo, onOpenProfile, recapYear, onRecap, onOpenSettings) }
        item { Greeting(if (loading || heroSong != null) "Pick up where you left off" else "Let's find your first song", Modifier.splashTarget("greeting")) }
        item { top() }
        when {
            heroSong != null -> item {
                val status = when {
                    inPlayer == null -> HeroStatus.LAST_PLAYED
                    player.isPlaying -> HeroStatus.ACTIVE
                    player.failed -> HeroStatus.FAILED
                    player.wantsPlay && player.buffering -> HeroStatus.ACTIVE
                    else -> HeroStatus.PAUSED
                }
                val again = { onPlay(songs, 0, "Recently played") }
                val control = when (status) { HeroStatus.LAST_PLAYED -> again; HeroStatus.ACTIVE -> onPause; else -> onToggle }
                LazyRow(Modifier.padding(top = 22.dp).fadeIn(fade), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item(key = "pick-" + heroSong.id) {
                        RecentCard(
                            heroSong.id, heroSong.title, if (status == HeroStatus.FAILED) "Couldn't play" else heroSong.artist, heroSong.thumbnailUrl, heroSong.localThumbPath,
                            if (inPlayer == null) again else onOpenPlayer, { onMore(heroSong) }, "card0",
                            openLabel = if (inPlayer == null) "Play again" else "Open Now playing",
                            playing = status == HeroStatus.ACTIVE, grey = status == HeroStatus.PAUSED,
                        ) { OnPicControl(status, control) }
                    }
                    itemsIndexed(otherSongs, key = { _, it -> it.value.id }) { at, (i, s) ->
                        RecentCard(s.id, s.title, s.artist, s.thumbnailUrl, s.thumbPath, { onPlay(songs, i, "Recently played") }, { onMore(songs[i]) }, if (at < 2) "card${at + 1}" else null)
                    }
                }
            }
            loading -> item { CardRowShape(140.dp, 9.dp, Modifier.padding(top = 22.dp), splashKey = "card", gap = 12.dp, radius = 18.dp) }
            // nothing played and nothing picked: says what to do. Playlists lead their own shelf below, artists' songs stay in From your artists
            !artists.loading && artists.songs.isEmpty() && artists.artists.isEmpty() && playlists.none { it.songCount > 0 } -> item { StartCard(onSearch, onImport, onPickArtists) }
        }
        item { listening() }
        // reads not finished: each shelf is a shape of its real size in its real place, and goes if its read comes back empty
        if (loading) {
            item { LoadingShapes { SectionHead("A mix that starts with your last song", "Keep listening"); LoadingBox(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(148.dp), RoundedCornerShape(24.dp)) } }
            item { CardRowShape(132.dp, 8.dp, head = { SectionHead("Made by you", "Your playlists") }) }
            if (forYou == null) item { CardRowShape(140.dp, 9.dp, head = FOR_YOU_HEAD) }
            mostPlayedShape()
            artistItems(artists, onOpenArtist, { list, i -> onPlay(list, i, "From your artists") }, onPickArtists)
            // the moods depend on how much was played, so they wait for the read
            return@LazyColumn
        }
        if (songs.isNotEmpty()) {
            item { SectionHead("A mix that starts with your last song", "Keep listening") }
            item {
                val s = recent[0]
                // one song queued alone: when it ends, the player adds similar songs, so this plays as a mix
                MixCard({ CoverArt(s.id, s.thumbnailUrl, s.thumbPath, it, RoundedCornerShape(16.dp)) }, "Mix from ${s.title}", "Plays it, then similar songs", Modifier.fadeIn(fade), mixWash) {
                    onPlay(listOf(songs[0]), 0, "Mix from ${songs[0].title}")
                }
            }
        }
        if (otherLists.isNotEmpty()) {
            item { SectionHead("Made by you", "Your playlists") }
            item {
                LazyRow(Modifier.fadeIn(fade), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(otherLists, key = { it.id }) { p -> PlaylistTile(p, covers[p.id].orEmpty(), { onOpenPlaylist(p.id) }, Modifier.width(132.dp), large = false) }
                }
            }
        }
        if (timeMixes.isNotEmpty()) {
            item { SectionHead("Made from when you listen", "Your times of day") }
            itemsIndexed(timeMixes, key = { _, it -> "time-" + it.kind }) { i, m ->
                TimeBanner(m, { onPlay(m.songs.map { it.toSong() }, 0, m.title) }, Modifier.fadeIn(fade).padding(top = if (i > 0) 12.dp else 0.dp))
            }
        }
        if (forYou == null) item { CardRowShape(140.dp, 9.dp, head = FOR_YOU_HEAD) }
        else if (forYou.isNotEmpty()) {
            item { FOR_YOU_HEAD() }
            item {
                val row = rememberLazyListState()
                LaunchedEffect(row) { snapshotFlow { row.isScrollInProgress }.collect { if (it) onForYouTouched() } }
                LazyRow(Modifier.fadeIn(fade), state = row, contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(forYou, key = { _, s -> "fy-" + s.id }) { i, s ->
                        RecentCard(s.id, s.title, s.artist, s.thumbnailUrl, s.localThumbPath, { onForYouTouched(); onPlay(forYou, i, "Recommendation") }, { onForYouTouched(); onForYouMore(s) })
                    }
                }
            }
        }
        if (!mostRead) mostPlayedShape()
        // five or nothing: a top list of two isn't a top list yet
        else if (mostPlayed.size >= 5) {
            item { SectionHead("Played the most, all time", "Most played") }
            val top = mostPlayed.map { it.toSong() }
            item { Box(Modifier.fadeIn(fade)) { MostPlayedGrid(mostPlayed.take(2 * MOST_ROWS), savedIds, { onPlay(top, it, "Most played") }, { onMore(top[it]) }) } }
        }
        artistItems(artists, onOpenArtist, { list, i -> onPlay(list, i, "From your artists") }, onPickArtists, fade)
        // the start card already offers this when no artists are picked
        if (recent.isEmpty() && playlists.isEmpty() && artists.artists.isNotEmpty()) item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface)) {
                ImportWay(onImport)
            }
        }
        // built into the app, so they cost nothing until tapped; once there's history, Search has them
        if (recent.size < MOODS_UNTIL_PLAYED) {
            item { SectionHead("Built in, ready to play", "Moods and genres", { HeadLink("See all", onSearch) }) }
            moodTiles(MOODS.take(if (recent.isEmpty() && artists.songs.isEmpty()) 6 else 4), onMood)
        }
    }
    }
    StatusBlur(strip, page, performance)
    }
}

private val FOR_YOU_HEAD: @Composable () -> Unit = { SectionHead("New songs close to what you play", "For you") }

private fun LazyListScope.mostPlayedShape() {
    item { LoadingShapes { SectionHead("Played the most, all time", "Most played"); Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp)) { repeat(2) { Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { repeat(MOST_ROWS) { LoadingBox(Modifier.fillMaxWidth().height(56.dp), RoundedCornerShape(12.dp)) } } } } } }
}

/** Past this many songs in the history, Home has enough of your own to show. */
private const val MOODS_UNTIL_PLAYED = 5

/** "Good evening." for [hour], the full stop in [accent]; the splash writes the same words. */
fun greetingText(hour: Int, accent: Color) = buildAnnotatedString {
    val part = hourKind(hour).lowercase()
    append("Good $part"); withStyle(SpanStyle(color = accent)) { append(".") }
}

/** Photo, then the year button and Settings on the right. 48 dp tall; the photo and both buttons are 48 dp to tap. */
@Composable
private fun TopRow(photo: ImageBitmap?, onOpenProfile: () -> Unit, recapYear: Int?, onRecap: () -> Unit, onOpenSettings: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // the raw height: the Scaffold has already consumed the status bar inset, so windowInsetsPadding would add nothing
    val density = androidx.compose.ui.platform.LocalDensity.current
    val statusH = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    Row(Modifier.fillMaxWidth().padding(top = statusH + 8.dp).height(48.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            // the ring is drawn outside the photo, before the clip: a 2 dp gap, then 1.5 dp of accent
            Modifier.size(48.dp)
                .then(if (photo != null) Modifier.drawBehind { drawCircle(scheme.primary.copy(alpha = .8f), (22 + 2 + .75f).dp.toPx(), style = Stroke(1.5.dp.toPx())) } else Modifier)
                .clip(CircleShape).clickable(onClickLabel = "Profile", role = Role.Button, onClick = onOpenProfile),
            Alignment.Center,
        ) {
            if (photo != null) Image(photo, "Profile", Modifier.size(44.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            else Box(Modifier.size(44.dp).clip(CircleShape).background(scheme.surfaceVariant), Alignment.Center) { Icon(Icons.Person, "Profile", Modifier.size(24.dp), tint = scheme.onSurfaceVariant) }
        }
        Spacer(Modifier.weight(1f))
        recapYear?.let { com.spotifry.music.ui.spotifried.RecapYearButton(it, onRecap); Spacer(Modifier.width(8.dp)) }
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = "Settings", role = Role.Button, onClick = onOpenSettings), Alignment.Center) {
            Box(Modifier.size(44.dp).glass(glassOnPage()), Alignment.Center) { Icon(Icons.Settings, "Settings", Modifier.size(22.dp), tint = glassOnPage().ink) }
        }
    }
}

/**
 * Home's still background, as on the lyrics page but not moving: the hero song's cover blurred to fill the screen under a veil
 * of its colour, three soft patches of its neighbouring hues, and the plain background rising from the bottom so the lower
 * shelves read easily and the bars down there meet it without an edge. A new song fades in over half a second.
 * With no song yet, a soft glow of the accent.
 */
@Composable
private fun HomeBackdrop(blur: ImageBitmap?, cover: Color?, hasSong: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val ground = scheme.background
    if (!hasSong) {
        val accent = scheme.primary.copy(alpha = if (isDark()) .34f else .23f)
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Brush.radialGradient(listOf(accent, Color.Transparent), Offset(size.width * .3f, size.height * .1f), size.width * .8f)) })
        return
    }
    val dark = isDark()
    val c by animateColorAsState(cover ?: Color(0xFF2A2E35), tween(500), label = "home colour")
    val (top, bottom) = veilColors(c)
    val blobs = remember(top, dark) { listOf(hueShift(top, -40f), hueShift(top, 40f), lerp(top, if (dark) Color.Black else Color.White, .55f)) }
    // drawn once into its own layer and reused while the page scrolls over it; redrawn only when the song or colour changes
    Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }) {
    Crossfade(blur, Modifier.fillMaxSize(), tween(500), label = "home cover") { b -> Box(Modifier.fillMaxSize().drawBehind { drawCoverBackdrop(b, top, bottom) }) }
    Box(Modifier.fillMaxSize().drawBehind {
        // where the lyrics page's patches start their drift, held still
        blobs.forEachIndexed { i, col ->
            val ph = i * 2.1f
            val at = Offset(size.width * (.5f + .4f * kotlin.math.cos(ph)), size.height * (.5f + .4f * kotlin.math.sin(ph * .8f + i)))
            drawRect(Brush.radialGradient(listOf(col.copy(alpha = .6f), Color.Transparent), at, size.maxDimension * .6f))
        }
        drawRect(Brush.verticalGradient(.4f to Color.Transparent, 1f to ground))
    })
    }
}

/**
 * Once the page scrolls, a light blur behind the status bar, so rows passing under the clock and icons go soft
 * instead of fighting them. Nothing at the top of the page, where the backdrop reaches the edge as it is.
 */
@Composable
private fun StatusBlur(strip: HazeState, page: androidx.compose.foundation.lazy.LazyListState, flat: Boolean) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val statusPx = WindowInsets.statusBars.getTop(density).toFloat()
    val reach = statusPx + with(density) { 16.dp.toPx() }
    val k by remember(reach) { derivedStateOf { if (page.firstVisibleItemIndex > 0) 1f else (page.firstVisibleItemScrollOffset / reach).coerceIn(0f, 1f) } }
    if (k == 0f || statusPx == 0f) return
    val ground = MaterialTheme.colorScheme.background
    // performance mode: a plain shade of the page colour instead of the blur
    if (flat) {
        Box(Modifier.fillMaxWidth().height(with(density) { reach.toDp() }).then(Modifier.graphicsLayer { alpha = k })
            .background(Brush.verticalGradient(0f to ground.copy(alpha = .9f), statusPx / reach to ground.copy(alpha = .75f), 1f to Color.Transparent)))
        return
    }
    Box(
        Modifier.fillMaxWidth().height(with(density) { reach.toDp() }).hazeEffect(strip) {
            backgroundColor = ground
            blurRadius = 10.dp
            tints = listOf(HazeTint(ground.copy(alpha = .28f)))
            mask = Brush.verticalGradient(0f to Color.Black, statusPx / reach to Color.Black, 1f to Color.Transparent)
            alpha = k
        },
    )
}

/** The greeting's first line; the splash writes it in this same style so the two meet exactly. */
internal fun greetingStyle(base: androidx.compose.ui.text.TextStyle) = base.copy(fontSize = 30.sp, lineHeight = 37.sp, letterSpacing = (-.45).sp, fontWeight = FontWeight(650))

@Composable
private fun Greeting(line2: String, modifier: Modifier = Modifier) {
    val style = greetingStyle(MaterialTheme.typography.displaySmall)
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
        Text(greetingText(LocalTime.now().hour, MaterialTheme.colorScheme.primary), Modifier.fillMaxWidth().then(modifier), style = style)
        Text(line2, style = style.copy(fontSize = 23.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium), maxLines = 2, color = MaterialTheme.colorScheme.onBackground.copy(alpha = .52f))
    }
}

/** A grey kicker over the section's title; [end] is its "Edit" or "See all" link. */
@Composable
internal fun SectionHead(kicker: String?, title: String, end: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 34.dp, bottom = 14.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            kicker?.let { Text(it, Modifier.padding(bottom = 3.dp), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight(650), letterSpacing = (-.22).sp))
        }
        end?.invoke()
    }
}

@Composable
internal fun HeadLink(text: String, onClick: () -> Unit, onClickLabel: String? = null) {
    // 48 dp tall, pulled down so its words sit level with the title
    Text(
        text, Modifier.offset(x = 12.dp, y = 11.dp).heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = onClickLabel, onClick = onClick, role = Role.Button).padding(horizontal = 12.dp).wrapContentHeight(Alignment.CenterVertically),
        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
    )
}

/** [ACTIVE] is playing, or loading with the intent to play: either way the button must be able to stop it. */
private enum class HeroStatus { ACTIVE, PAUSED, FAILED, LAST_PLAYED }

/** The round control on the first cover: glass while it waits, accent while it plays. */
@Composable
private fun BoxScope.OnPicControl(status: HeroStatus, onControl: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val on = status == HeroStatus.ACTIVE
    val label = when (status) { HeroStatus.FAILED -> "Try again"; HeroStatus.ACTIVE -> "Pause"; else -> "Play" }
    Box(
        Modifier.align(Alignment.BottomEnd).padding(6.dp).size(48.dp).clip(CircleShape)
            .then(if (on) Modifier.background(scheme.primary) else Modifier.glass(GlassOnPhoto))
            .clickable(onClickLabel = label, role = Role.Button, onClick = onControl),
        Alignment.Center,
    ) { Icon(if (on) Icons.Pause else Icons.Play, label, Modifier.size(22.dp), tint = if (on) scheme.onPrimary else Color.White) }
}

/** The picture goes grey, so a paused song looks switched off at a glance. Drawn once; nothing here moves. */
private fun Modifier.greyed() = drawWithCache {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.45f) }) }
    onDrawWithContent { drawIntoCanvas { it.saveLayer(size.toRect(), paint); drawContent(); it.restore() } }
}

/** Nothing played, no artists, no playlists: says so, and what to do. */
@Composable
private fun StartCard(onSearch: () -> Unit, onImport: () -> Unit, onPickArtists: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(scheme.surface)) {
        Text("Nothing played yet", Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 2.dp), style = MaterialTheme.typography.headlineSmall)
        Text("What you play shows up here.", Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        HorizontalDivider(color = scheme.outlineVariant)
        Way(Icons.Search, "Search for a song", "Any song, artist or album", onSearch)
        HorizontalDivider(color = scheme.outlineVariant)
        ImportWay(onImport)
        HorizontalDivider(color = scheme.outlineVariant)
        Way(Icons.List, "Pick your artists", "Choose artists for Home", onPickArtists)
    }
}

@Composable
private fun ImportWay(onImport: () -> Unit) = Way(Icons.Link, "Import a Spotify playlist", "Public link", onImport)

@Composable
private fun Way(icon: ImageVector, title: String, line: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClick = onClick).padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(scheme.primary.copy(alpha = .16f)), Alignment.Center) {
            Icon(icon, null, Modifier.size(22.dp), tint = scheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(line, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Icon(Icons.Chevron, null, tint = scheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentCard(
    id: String, title: String, artist: String, url: String?, path: String?, onPlay: () -> Unit, onMore: () -> Unit, splashKey: String? = null,
    openLabel: String = "Play", playing: Boolean = false, grey: Boolean = false, control: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.width(140.dp).combinedClickable(onClickLabel = openLabel, onLongClickLabel = "More options", onLongClick = onMore, onClick = onPlay)) {
        Box {
            CoverArt(id, url, path, Modifier.size(140.dp).splashTarget(splashKey).then(if (grey) Modifier.greyed() else Modifier), shape, shelf = true)
            if (grey) Box(Modifier.size(140.dp).clip(shape).background(Color(0x47000000)))
            control?.invoke(this)
        }
        Row(Modifier.padding(top = 9.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (playing) Box(Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).semantics { contentDescription = "Playing" })
        }
        Text(artist, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MixCard(art: @Composable (Modifier) -> Unit, title: String, line: String, modifier: Modifier, wash: Color?, onPlay: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // a soft wash of the cover's own colour, spreading from behind the cover, like the tiles' glow
    val glow = (wash ?: scheme.primary).copy(alpha = if (isDark()) .34f else .26f)
    // the cover is as tall as the card's text, so it keeps the same 10 dp gap all round and its corners follow the card's
    androidx.compose.ui.layout.Layout(
        {
            art(Modifier)
            Column(Modifier.fillMaxWidth().heightIn(min = 128.dp).padding(top = 4.dp, end = 2.dp)) {
                Text("Mix", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp), color = scheme.onSurfaceVariant)
                Text(title, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight(650)), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(line, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp), color = scheme.onSurfaceVariant)
                // a two-line title would otherwise put Play right under the line; short titles still fit in 128 dp
                Spacer(Modifier.height(10.dp))
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.align(Alignment.End).height(48.dp).clip(CircleShape).background(scheme.primary).padding(start = 16.dp, end = 22.dp),
                    Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
                ) {
                    Icon(Icons.Play, null, Modifier.size(22.dp), tint = scheme.onPrimary)
                    Text("Play", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = scheme.onPrimary)
                }
            }
        },
        modifier.padding(horizontal = 20.dp).fillMaxWidth().cardGlass(RoundedCornerShape(24.dp))
            .drawBehind { drawRect(Brush.radialGradient(listOf(glow, Color.Transparent), Offset(size.height * .5f, size.height * .5f), size.width * .8f)) }
            .clickable(onClickLabel = "Play mix", onClick = onPlay).padding(10.dp),
    ) { (cover, text), c ->
        val side = 128.dp.roundToPx(); val gap = 12.dp.roundToPx()
        val words = text.measure(androidx.compose.ui.unit.Constraints(maxWidth = (c.maxWidth - side - gap).coerceAtLeast(0)))
        val h = maxOf(side, words.height)
        val art = cover.measure(androidx.compose.ui.unit.Constraints.fixed(side, h))
        layout(c.maxWidth, h) { art.place(0, 0); words.place(side + gap, 0) }
    }
}
