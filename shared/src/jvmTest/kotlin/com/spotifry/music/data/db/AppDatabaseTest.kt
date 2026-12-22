package com.spotifry.music.data.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.spotifry.music.data.BackupFile
import com.spotifry.music.data.BackupPlaylist
import com.spotifry.music.data.BackupPlaylistSong
import com.spotifry.music.data.decodeBackup
import com.spotifry.music.data.encode
import com.spotifry.music.data.source.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** The same database the phone uses, opened in plain Java with bundled SQLite. */
class AppDatabaseTest {
    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder<AppDatabase>(factory = { AppDatabase_Impl() })
            .setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()
    }

    @After fun close() = db.close()

    @Test fun playlistsKeepSongsInOrder() = runBlocking {
        db.songs().upsert(Song("a", "Atap Rumah", "Rumah Timur", 190, null).toEntity())
        db.songs().upsert(Song("b", "Lampu Kota", "Nara Senja", 197, null).toEntity())
        val id = db.playlists().create("Road trip")
        db.playlists().addSong(id, "b"); db.playlists().addSong(id, "a")
        assertEquals(listOf("b", "a"), db.playlists().observeSongs(id).first().map { it.id })
    }

    @Test fun aBackupMergesTwiceWithoutDoubling() = runBlocking {
        val file = BackupFile(
            "0.13.0", 1L, listOf(SongEntity("a", "Atap Rumah", "Rumah Timur", 190, null, 5L, null, null)),
            listOf(BackupPlaylist("Road trip", 1L, null, listOf(BackupPlaylistSong("a", 2L)))),
            emptyList(), emptyList(), emptyList(), emptyMap(), emptyMap(),
        ).let { decodeBackup(it.encode()) }
        db.backup().merge(file); db.backup().merge(file)
        assertEquals(1, db.backup().playlists().size)
        assertEquals(1, db.backup().playlistSongs().size)
        assertEquals(1, db.backup().songs().size)
    }

    @Test fun relatedReplaceKeepsOnlyTheNewList() = runBlocking {
        db.related().replace("s", listOf(RelatedEntity("s", "a", 0, 1), RelatedEntity("s", "b", 1, 1), RelatedEntity("s", "c", 2, 1)))
        db.related().replace("s", listOf(RelatedEntity("s", "y", 1, 2), RelatedEntity("s", "x", 0, 2)))
        assertEquals(listOf("x", "y"), db.related().forSeed("s").map { it.songId })
    }
}
