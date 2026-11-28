package com.spotifry.desktop.bot

import com.spotifry.music.player.Trim
import com.spotifry.music.data.source.Song
import com.spotifry.music.player.MusicPlayer
import com.spotifry.music.player.PlayerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BotCommandsTest {
    /** Keeps a queue the way the desktop player does: insert shifts, skipTo plays, the shuffle order gets new songs at its end. */
    private class Player : MusicPlayer {
        override val state = MutableStateFlow(PlayerUiState())
        override val position = MutableStateFlow(0L)
        fun set(queue: List<Song>, index: Int = 0, playing: Boolean, order: List<Int>? = null) {
            state.value = PlayerUiState(current = queue.getOrNull(index), queue = queue, currentIndex = index, isPlaying = playing, wantsPlay = playing,
                shuffle = order != null, order = order, durationMs = (queue.getOrNull(index)?.durationSec ?: 0) * 1000L)
        }
        override fun playList(songs: List<Song>, startIndex: Int, from: String?) = set(songs, startIndex, true)
        override fun insert(index: Int, song: Song, upcoming: List<Int>?) {
            val s = state.value
            val q = s.queue.toMutableList().also { it.add(index, song) }
            val cur = if (index <= s.currentIndex && s.queue.isNotEmpty()) s.currentIndex + 1 else s.currentIndex
            state.value = s.copy(queue = q, currentIndex = cur, current = q[cur], order = s.order?.map { if (it >= index) it + 1 else it }?.plus(index))
        }
        override fun skipTo(index: Int) { val s = state.value; state.value = s.copy(currentIndex = index, current = s.queue[index], isPlaying = true, wantsPlay = true, order = s.order?.let { o -> o.drop(o.indexOf(index).coerceAtLeast(0)) }) }
        override fun toggle() { val s = state.value; state.value = s.copy(isPlaying = !s.isPlaying, wantsPlay = !s.wantsPlay) }
        override fun pause() { state.value = state.value.copy(isPlaying = false, wantsPlay = false) }
        var nexts = 0
        override fun next() { nexts++ }
        override fun previous() = Unit; override fun seekTo(ms: Long) = Unit; override fun cycleShuffle() = Unit
        override fun remove(index: Int, id: String) = Unit; override fun move(from: Int, to: Int) = Unit; override fun cycleRepeat() = Unit
        override fun setTrim(id: String, trim: Trim?, skip: Boolean) = Unit; override fun listen(atMs: Long, forMs: Long?) = Unit
    }

    private fun song(i: Int) = Song("s$i", "Song $i", "Artist $i", 200L + i, null)
    private val found = Song("f", "Hujan Pagi", "Kala Biru", 211, null)
    private val player = Player()
    private var place: BotPlace? = BotPlace("srv", "Spotifry Kitchen", "jam", "Jamming")
    private val gym = (1..5).map(::song)
    private val commands = BotCommands(
        player,
        search = { q -> if (q == "nothing") emptyList() else listOf(found, song(99)) },
        playlists = { listOf<Pair<String, suspend () -> List<Song>>>("Saved songs" to { listOf(song(7)) }, "Gym" to { gym }, "Gym slow" to { emptyList() }) },
        place = { place },
    )
    private val inJam = Caller("srv", "jam", "Jamming")

    private fun text(r: Reply) = (r as Reply.Text).text

    @Test fun notInVoice() = runBlocking {
        assertEquals("Join a voice channel first.", text(commands.play(Caller("srv", null, null), "x")))
    }

    @Test fun wrongChannel() = runBlocking {
        assertEquals("Join Jamming first.", text(commands.play(Caller("srv", "lobby", "Lobby"), "x")))
        assertEquals("Join Jamming first.", text(commands.skip(Caller("srv", "lobby", "Lobby"))))
    }

    @Test fun otherServer() = runBlocking {
        assertEquals("Playing in Spotifry Kitchen right now.", text(commands.play(Caller("other", "v", "Voice"), "x")))
    }

    @Test fun playBringsBot() = runBlocking {
        place = null
        player.set(emptyList(), playing = false)
        val r = commands.play(Caller("srv", "lobby", "Lobby"), "hujan pagi")
        assertEquals(Reply.Join("srv", "lobby", "Playing **Hujan Pagi** by Kala Biru"), r)
        assertEquals("I'm not in a voice channel. Use /play or /playlist.", text(commands.skip(Caller("srv", "lobby", "Lobby"))))
    }

    @Test fun playAddsToEndWhilePlaying() = runBlocking {
        player.set((0 until 12).map(::song), index = 0, playing = true)
        assertEquals("Added **Hujan Pagi** by Kala Biru (12th in queue)", text(commands.play(inJam, "hujan pagi")))
        assertEquals(found, player.state.value.queue.last())
        assertEquals(0, player.state.value.currentIndex)
    }

    @Test fun playAddsToEndOfShuffleOrder() = runBlocking {
        player.set((0 until 4).map(::song), index = 2, playing = true, order = listOf(2, 0, 3, 1))
        assertEquals("Added **Hujan Pagi** by Kala Biru (4th in queue)", text(commands.play(inJam, "hujan pagi")))
        assertEquals(4, player.state.value.order!!.last())
    }

    @Test fun playStartsNowWhenPaused() = runBlocking {
        val q = (0 until 300).map(::song)
        player.set(q, index = 40, playing = false)
        assertEquals("Playing **Hujan Pagi** by Kala Biru", text(commands.play(inJam, "hujan pagi")))
        val s = player.state.value
        assertEquals(found, s.current); assertEquals(41, s.currentIndex); assertTrue(s.isPlaying)
        assertEquals(301, s.queue.size); assertEquals(song(41), s.queue[42])
    }

    @Test fun playIntoEmptyQueue() = runBlocking {
        player.set(emptyList(), playing = false)
        assertEquals("Playing **Hujan Pagi** by Kala Biru", text(commands.play(inJam, "hujan pagi")))
        assertEquals(listOf(found), player.state.value.queue)
        assertTrue(player.state.value.isPlaying)
    }

    @Test fun nothingFound() = runBlocking {
        assertEquals("Nothing found for \"nothing\".", text(commands.play(inJam, "nothing")))
    }

    @Test fun unknownPlaylist() = runBlocking {
        assertEquals("No playlist called \"Chill\".", text(commands.playlist(inJam, "Chill")))
    }

    @Test fun playlistReplacesQueue() = runBlocking {
        player.set((0 until 3).map(::song), playing = true)
        assertEquals("Playing Gym (5 songs)", text(commands.playlist(inJam, "gym")))
        assertEquals(gym, player.state.value.queue)
    }

    @Test fun queueListsTen() = runBlocking {
        player.set((0 until 30).map(::song), index = 5, playing = true)
        val lines = text(commands.queue(inJam)).lines()
        assertEquals("Now: **Song 5** · Artist 5", lines[0])
        assertEquals("1. Song 6 · Artist 6", lines[1])
        assertEquals("10. Song 15 · Artist 15", lines[10])
        assertEquals(11, lines.size)
    }

    @Test fun nowPlaying() = runBlocking {
        player.set(listOf(found), playing = true)
        player.position.value = 84_000
        assertEquals("**Hujan Pagi** · Kala Biru · 1:24 / 3:31", text(commands.nowPlaying(inJam)))
    }

    @Test fun pauseResumeSkip() = runBlocking {
        player.set(listOf(found, song(1)), playing = true)
        assertEquals("Paused.", text(commands.pause(inJam))); assertTrue(!player.state.value.isPlaying)
        assertEquals("Playing.", text(commands.resume(inJam))); assertTrue(player.state.value.isPlaying)
        assertEquals("Playing.", text(commands.resume(inJam))); assertTrue(player.state.value.isPlaying) // already playing: no toggle off
        assertEquals("Skipped.", text(commands.skip(inJam))); assertEquals(1, player.nexts)
    }

    @Test fun autocompleteFilters() = runBlocking {
        assertEquals(listOf("Gym", "Gym slow"), commands.playlistNames("gy"))
        assertEquals(listOf("Saved songs", "Gym", "Gym slow"), commands.playlistNames(""))
    }
}
