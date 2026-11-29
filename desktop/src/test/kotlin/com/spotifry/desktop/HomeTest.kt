@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.spotifry.desktop

import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import com.spotifry.music.data.db.ListenEntity
import com.spotifry.music.data.db.toEntity
import com.spotifry.music.data.source.MusicSource
import com.spotifry.music.data.source.ResolvedStream
import com.spotifry.music.data.source.Song
import com.spotifry.music.player.MusicPlayer
import com.spotifry.music.player.PlayerUiState
import com.spotifry.music.player.Trim
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home's first screen: the song, your rotation at full size with Radio beside it, and Recently played in view. */
class HomeTest {
    private val songs = (1..8).map { Song("s$it", "Song $it", "Artist $it", 200, null) }
    private val source = object : MusicSource {
        override suspend fun search(query: String) = emptyList<Song>()
        override suspend fun resolve(song: Song, low: Boolean) = ResolvedStream("", "", 0, 0)
        override suspend fun related(song: Song) = emptyList<Song>()
    }
    private val player = object : MusicPlayer {
        override val state = MutableStateFlow(PlayerUiState(current = songs[0], queue = songs, currentIndex = 0, isPlaying = true, wantsPlay = true, durationMs = 200_000))
        override val position = MutableStateFlow(30_000L)
        override fun playList(songs: List<Song>, startIndex: Int, from: String?) = Unit
        override fun toggle() = Unit; override fun pause() = Unit; override fun next() = Unit; override fun previous() = Unit
        override fun seekTo(ms: Long) = Unit; override fun cycleShuffle() = Unit; override fun remove(index: Int, id: String) = Unit
        override fun insert(index: Int, song: Song, upcoming: List<Int>?) = Unit; override fun move(from: Int, to: Int) = Unit
        override fun cycleRepeat() = Unit; override fun skipTo(index: Int) = Unit
        override fun setTrim(id: String, trim: Trim?, skip: Boolean) = Unit; override fun listen(atMs: Long, forMs: Long?) = Unit
    }

    private fun services(): Services {
        val dir = java.nio.file.Files.createTempDirectory("spotifry-home").toFile()
        val db = androidx.room.Room.inMemoryDatabaseBuilder<com.spotifry.music.data.db.AppDatabase>(factory = { com.spotifry.music.data.db.AppDatabase_Impl() })
            .setDriver(androidx.sqlite.driver.bundled.BundledSQLiteDriver()).setQueryCoroutineContext(kotlinx.coroutines.Dispatchers.IO).build()
        val lib = Library(db, com.spotifry.music.data.MemoryPrefs(), com.spotifry.music.data.MemoryPrefs(), com.spotifry.music.data.MemoryPrefs(), dir,
            okhttp3.OkHttpClient(), com.spotifry.music.data.StreamResolver(source))
        lib.settings.markFirstLaunchSeen()
        kotlinx.coroutines.runBlocking {
            songs.forEachIndexed { i, s -> db.songs().upsert(s.toEntity()); db.history().record(s.id, 100L + i) }
            val now = System.currentTimeMillis()
            songs.forEachIndexed { i, s -> db.listens().insert(ListenEntity(now - i * 3_600_000L, s.id, 180)) }
        }
        return Services(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO), source, lib, player, setVolume = {})
    }

    @Test fun rotationCardKeepsItsParts() = runDesktopComposeUiTest(1280, 800) {
        setContent { SpotifryTheme { App(services()) } }
        mainClock.advanceTimeBy(2_000); waitForIdle()
        listOf("YOUR ROTATION · THIS WEEK", "See your rotation ›", "Spotifried ›", "min", "Radio", "Live stations and nonstop music", "Open ›").forEach { onNodeWithText(it).assertExists() }
        onNodeWithText("listener.", substring = true).assertExists()
        onNodeWithText("Most around", substring = true).assertExists()
        onNodeWithTag("today", useUnmergedTree = true).assertExists()
        // full size: the ring never shrinks below the mockup's
        val ring = onNodeWithTag("rotation-ring", useUnmergedTree = true).fetchSemanticsNode().size
        assertTrue("ring ${ring.width} px", ring.width >= 190)
        // Radio stands beside the rotation, not under it
        val radio = onNodeWithText("Radio", useUnmergedTree = true).fetchSemanticsNode().positionInRoot
        val rotation = onNodeWithText("See your rotation ›", useUnmergedTree = true).fetchSemanticsNode().positionInRoot
        assertTrue("Radio $radio right of $rotation", radio.x > rotation.x)
        // the first screen leads on: Recently played and the top of its covers above the player bar (its top is at 696)
        val recent = onNodeWithText("Recently played").fetchSemanticsNode()
        assertTrue("Recently played ends at ${recent.positionInRoot.y + recent.size.height}", recent.positionInRoot.y + recent.size.height + 24 < 696)
    }
}
