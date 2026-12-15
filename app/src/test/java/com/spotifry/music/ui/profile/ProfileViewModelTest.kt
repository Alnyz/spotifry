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
    private fun vm() = ProfileViewModel(db.listens(), db.songs(), db.playlists(), Settings(MemoryPrefs()))
    private suspend fun ProfileViewModel.loaded(wait: (ProfileState) -> Boolean) = withTimeout(10_000) { state.first(wait) }

    @Test fun emptyLogGivesZeros() = runBlocking {
        val s = vm().loaded { true }
        assertNull(s.title)
        assertEquals(0, s.plays)
        assertEquals(12, s.badges.size)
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
}
