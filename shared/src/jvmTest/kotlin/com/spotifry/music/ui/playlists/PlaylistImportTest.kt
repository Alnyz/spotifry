package com.spotifry.music.ui.playlists

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.spotifry.music.data.SpotifyPlaylist
import com.spotifry.music.data.SpotifyTrack
import com.spotifry.music.data.db.AppDatabase
import com.spotifry.music.data.db.AppDatabase_Impl
import com.spotifry.music.data.source.MusicSource
import com.spotifry.music.data.source.ResolvedStream
import com.spotifry.music.data.source.Song
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistImportTest {
    private val db = Room.inMemoryDatabaseBuilder<AppDatabase>(factory = { AppDatabase_Impl() })
        .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    @After fun close() { scope.coroutineContext[Job]!!.cancel(); db.close() }

    @Test fun cancelAfterAClosedImportKeepsTheEarlierPlaylist() = runBlocking<Unit> {
        val gate = CompletableDeferred<Unit>()
        val source = object : MusicSource {
            override suspend fun search(query: String): List<Song> {
                if (!query.startsWith("Found")) gate.await()
                return listOf(Song("yt-${query.take(6)}", query.substringBefore(' '), "A", 200, null))
            }
            override suspend fun resolve(song: Song, low: Boolean): ResolvedStream = error("unused")
            override suspend fun related(song: Song): List<Song> = emptyList()
        }
        var calls = 0
        val tracks = listOf(SpotifyTrack("Found1", "A", 201), SpotifyTrack("Found2", "A", 201), SpotifyTrack("Found3", "A", 201), SpotifyTrack("Slow", "A", 201))
        val import = PlaylistImport(scope, { if (calls++ == 0) SpotifyPlaylist("kept", tracks) else awaitCancellation() }, source, db.playlists(), db.songs())

        import.start("https://open.spotify.com/playlist/abc123")
        withTimeout(5_000) { import.state.first { it is ImportState.Running && it.done == 3 } }
        import.close()
        withTimeout(5_000) { db.playlists().observePlaylists().first { it.isNotEmpty() } }

        import.start("https://open.spotify.com/playlist/def456")
        withTimeout(5_000) { import.state.first { it == ImportState.Opening } }
        import.cancel()
        delay(500)
        assertEquals(listOf("kept"), db.playlists().observePlaylists().first().map { it.name })
    }
}
