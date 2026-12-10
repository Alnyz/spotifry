package com.spotifry.music.data

import com.spotifry.music.data.source.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class BulkSaveTest {
    private fun song(id: String, sec: Long = 60) = Song(id, "t$id", "a", sec, null)
    private val saves = CopyOnWriteArrayList<String>()
    private val waited = CopyOnWriteArrayList<String>()
    private val exports = CopyOnWriteArrayList<String>()
    private fun bulk() = BulkSave(
        CoroutineScope(Job() + Dispatchers.Default),
        { s, _ -> saves.add(s.id) }, { waited.add(it); true }, { exports.add(it.id); "Copied" },
    )

    @Test fun estimateRoundsToTenMb() {
        val songs = listOf(song("a", 27 * 60L))
        assertEquals(200, estimateMb(songs, lossless = true))
        assertEquals(30, estimateMb(songs, lossless = false))
        assertEquals(10, estimateMb(listOf(song("b", 60)), lossless = false))
    }

    @Test fun allAlreadySavedStartsNothing() {
        val msg = bulk().start(listOf(song("1"), song("2"), song("3")), setOf("1", "2", "3"), export = false, normalQuality = false)
        assertEquals("3 already saved.", msg)
        Thread.sleep(100)
        assertEquals(emptyList<String>(), saves.toList())
    }

    @Test fun localSongsAreSkipped() {
        val b = bulk()
        val msg = b.start(listOf(song("local:1"), song("x")), emptySet(), export = true, normalQuality = false)
        assertEquals("Saving 1 song.", msg)
        runBlocking { withTimeout(5000) { while (exports.isEmpty()) kotlinx.coroutines.delay(10) } }
        assertEquals(listOf("x"), saves.toList())
        assertEquals(listOf("x"), exports.toList())
    }

    @Test fun summaryMessage() {
        val msg = bulk().start(listOf(song("1"), song("2"), song("3")), setOf("3"), export = false, normalQuality = false)
        assertEquals("Saving 2 songs. 1 was already saved.", msg)
    }

    @Test fun exportWaitsForTheSaveToEnd() {
        exports.clear()
        bulk().start(listOf(song("x")), emptySet(), export = true, normalQuality = false)
        runBlocking { withTimeout(5000) { while (exports.isEmpty()) kotlinx.coroutines.delay(10) } }
        assertEquals(listOf("x"), waited.toList())
    }
}
