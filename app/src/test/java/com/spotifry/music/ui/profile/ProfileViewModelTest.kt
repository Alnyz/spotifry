package com.spotifry.music.ui.profile

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.spotifry.music.data.MemoryPrefs
import com.spotifry.music.data.Settings
import com.spotifry.music.data.db.AppDatabase
import com.spotifry.music.data.db.ListenEntity
import com.spotifry.music.data.db.SongEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileViewModelTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
    private val settings = Settings(MemoryPrefs())
    private fun vm() = ProfileViewModel(db.listens(), db.songs(), db.playlists(), settings)
    @After fun close() = db.close()
    private suspend fun ProfileViewModel.loaded(wait: (ProfileState) -> Boolean) = withTimeout(10_000) { state.first(wait) }

    @Test fun emptyLogGivesZeros() = runBlocking {
        settings.setName("Sam") // the placeholder has no name, so seeing it proves the real combine ran
        val s = vm().loaded { it.name == "Sam" }
        assertNull(s.title)
        assertEquals(0, s.plays)
        assertEquals(29, s.badges.size)
        assertTrue(s.earned.isEmpty())
    }

    @Test fun countsComeFromTheLog() = runBlocking {
        db.songs().upsert(SongEntity("a", "A", "One", 200, null, null, null, null))
        db.songs().upsert(SongEntity("b", "B", "Two", 200, null, null, null, null))
        val now = System.currentTimeMillis()
        db.listens().insert(ListenEntity(now - 3000, "a", 120))
        db.listens().insert(ListenEntity(now - 2000, "a", 120))
        db.listens().insert(ListenEntity(now - 1000, "b", 120))
        val s = vm().loaded { it.plays > 0 }
        assertEquals(3, s.plays)
        assertEquals(2, s.songs)
        assertEquals(2, s.artists)
    }

    @Test fun topSongsAreSixByPlays() = runBlocking {
        val now = System.currentTimeMillis()
        var t = now - 100_000
        for (i in 1..7) {
            db.songs().upsert(SongEntity("s$i", "S$i", "A$i", 200, null, null, null, null))
            repeat(i) { db.listens().insert(ListenEntity(t++, "s$i", 60)) }
        }
        val s = vm().loaded { it.plays > 0 }
        assertEquals(listOf("s7", "s6", "s5", "s4", "s3", "s2"), s.topSongs.map { it.song.id })
        assertEquals(listOf(7, 6, 5, 4, 3, 2), s.topSongs.map { it.plays })
    }
}
