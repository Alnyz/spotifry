@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.spotifry.desktop

import androidx.compose.ui.test.*
import com.spotifry.music.data.source.MusicSource
import com.spotifry.music.data.source.ResolvedStream
import com.spotifry.music.data.source.Song
import com.spotifry.music.data.db.toEntity
import com.spotifry.music.player.MusicPlayer
import com.spotifry.music.player.PlayerUiState
import com.spotifry.music.player.Trim
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Test

/** The window's frame: the top bar's places, how it folds up when narrow, and the pages it leads to. */
class ShellTest {
    private val song = Song("a", "Jalan Pulang", "Kala Biru", 211, null)
    private val source = object : MusicSource {
        override suspend fun search(query: String) = emptyList<Song>()
        override suspend fun resolve(song: Song, low: Boolean) = ResolvedStream("", "", 0, 0)
        override suspend fun related(song: Song) = emptyList<Song>()
    }
    private val player = object : MusicPlayer {
        override val state = MutableStateFlow(PlayerUiState(current = song, queue = listOf(song), currentIndex = 0, durationMs = 211_000))
        override val position = MutableStateFlow(0L)
        override fun playList(songs: List<Song>, startIndex: Int, from: String?) = Unit
        override fun toggle() = Unit; override fun pause() = Unit; override fun next() = Unit; override fun previous() = Unit
        override fun seekTo(ms: Long) = Unit; override fun cycleShuffle() = Unit; override fun remove(index: Int, id: String) = Unit
        override fun insert(index: Int, song: Song, upcoming: List<Int>?) = Unit; override fun move(from: Int, to: Int) = Unit
        override fun cycleRepeat() = Unit; override fun skipTo(index: Int) = Unit
        override fun setTrim(id: String, trim: Trim?, skip: Boolean) = Unit; override fun listen(atMs: Long, forMs: Long?) = Unit
    }

    internal fun services(): Services {
        val dir = java.nio.file.Files.createTempDirectory("spotifry-shell").toFile()
        val db = androidx.room.Room.inMemoryDatabaseBuilder<com.spotifry.music.data.db.AppDatabase>(factory = { com.spotifry.music.data.db.AppDatabase_Impl() })
            .setDriver(androidx.sqlite.driver.bundled.BundledSQLiteDriver()).setQueryCoroutineContext(kotlinx.coroutines.Dispatchers.IO).build()
        val lib = Library(db, com.spotifry.music.data.MemoryPrefs(), com.spotifry.music.data.MemoryPrefs(), com.spotifry.music.data.MemoryPrefs(), dir,
            okhttp3.OkHttpClient(), com.spotifry.music.data.StreamResolver(source))
        lib.settings.markFirstLaunchSeen()
        kotlinx.coroutines.runBlocking { db.songs().upsert(song.toEntity()); db.history().record(song.id, 100L) }
        return Services(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO), source, lib, player, setVolume = {})
    }

    private fun window(width: Int, start: Route = Route.Home, test: ComposeUiTest.() -> Unit) = runDesktopComposeUiTest(width, 800) {
        setContent { SpotifryTheme { App(services(), startOn = start) } }
        waitForIdle()
        test()
    }

    private fun ComposeUiTest.x(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.x

    @Test fun fourPlacesInOrder() = window(1280) {
        listOf("HOME", "SEARCH", "LIBRARY", "NOW PLAYING").forEach { onNodeWithText(it).assertExists() }
        val xs = listOf("tab:Home", "tab:Search", "tab:Library", "tab:NowPlaying").map { x(it) }
        assertTrue("in order: $xs", xs.zipWithNext().all { (a, b) -> a < b })
        assertTrue("then the jump field and the gear", x("tab:NowPlaying") < onNodeWithText("Jump to anything").fetchSemanticsNode().positionInRoot.x)
        onNodeWithTag("tab:Library").performClick(); waitForIdle()
        onNodeWithText("SONGS").assertExists()
    }

    @Test fun narrowShowsIconsAndActiveLabel() = window(850) {
        onNodeWithText("HOME").assertExists()
        listOf("SEARCH", "LIBRARY", "NOW PLAYING").forEach { onNodeWithText(it).assertDoesNotExist() }
        onNodeWithContentDescription("Library").assertExists()
    }

    @Test fun jumpCollapsesUnder1060() {
        window(1000) {
            onNodeWithText("Jump to anything").assertDoesNotExist()
            onNodeWithContentDescription("Jump to anything").assertExists()
            listOf("HOME", "SEARCH", "LIBRARY", "NOW PLAYING").forEach { onNodeWithText(it).assertExists() }
        }
        window(1280) { onNodeWithText("Jump to anything").assertExists() }
    }

    @Test fun libraryHasThreeSegments() = window(1280, Route.Library()) {
        onNodeWithText("Library.").assertExists()
        listOf("SONGS", "PLAYLISTS", "MUSIC FOLDER").forEach { onNodeWithText(it).assertExists() }
        listOf("All", "Saved offline", "On this computer", "Played lately", "Not copied").forEach { onNodeWithText(it).assertExists() }
        onNodeWithText("PLAYLISTS").performClick(); waitForIdle()
        onNodeWithText("Import a playlist").assertExists()
        onNodeWithText("MUSIC FOLDER").performClick(); waitForIdle()
        onNodeWithText("Pick another folder").assertExists()
    }

    @Test fun searchStartsWithRadio() = window(1280, Route.Search) {
        val radio = onNodeWithTag("tile:Radio").fetchSemanticsNode().positionInRoot
        val first = onNodeWithText(MOODS.first().name).fetchSemanticsNode().positionInRoot
        assertTrue("Radio comes first: $radio before $first", radio.y < first.y || (radio.y == first.y && radio.x < first.x))
        assertTrue("under the heading", onNodeWithText("Moods and genres").fetchSemanticsNode().positionInRoot.y < radio.y)
    }
}
