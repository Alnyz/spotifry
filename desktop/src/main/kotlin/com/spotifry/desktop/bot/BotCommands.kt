package com.spotifry.desktop.bot

import com.spotifry.music.data.source.Song
import com.spotifry.music.player.MusicPlayer

/** Who sent a command: their server, and the voice channel they are in (null when none). */
data class Caller(val serverId: String, val voiceChannelId: String?, val voiceChannelName: String?)

/** Where the bot is playing right now. */
data class BotPlace(val serverId: String, val serverName: String, val channelId: String, val channelName: String)

sealed interface Reply {
    data class Text(val text: String) : Reply
    /** The bot has to go to this channel first, then answer [then]. */
    data class Join(val serverId: String, val channelId: String, val then: String) : Reply
}

/**
 * What each Discord command does to the player, without Discord: [DiscordBot] turns slash commands into these calls and
 * the replies into messages. Only people in the bot's voice channel can change the music.
 */
class BotCommands(
    private val player: MusicPlayer,
    private val search: suspend (String) -> List<Song>,
    /** "Saved songs" first, then each playlist: its name and how to load its songs. */
    private val playlists: suspend () -> List<Pair<String, suspend () -> List<Song>>>,
    private val place: () -> BotPlace?,
) {
    suspend fun play(c: Caller, query: String): Reply = withAccess(c, canBring = true) {
        val song = search(query).firstOrNull() ?: return@withAccess "Nothing found for \"$query\"."
        val s = player.state.value
        if (s.isPlaying || s.wantsPlay) {
            val at = s.queue.size
            player.insert(at, song)
            val n = player.state.value.upNextIndices().indexOf(at)
            "Added **${song.title}** by ${song.artist} (${ordinal(n)} in queue)"
        } else {
            if (s.queue.isEmpty()) player.playList(listOf(song), 0, "Discord")
            else { player.insert(s.currentIndex + 1, song); player.skipTo(s.currentIndex + 1) }
            "Playing **${song.title}** by ${song.artist}"
        }
    }

    suspend fun playlist(c: Caller, name: String): Reply = withAccess(c, canBring = true) {
        val (title, load) = playlists().firstOrNull { it.first.equals(name.trim(), ignoreCase = true) } ?: return@withAccess "No playlist called \"$name\"."
        val songs = load()
        if (songs.isEmpty()) return@withAccess "$title is empty."
        player.playList(songs, 0, title)
        "Playing $title (${songs.size} songs)"
    }

    fun skip(c: Caller): Reply = now(c) { player.next(); "Skipped." }
    fun pause(c: Caller): Reply = now(c) { player.pause(); "Paused." }
    fun resume(c: Caller): Reply = now(c) { if (!player.state.value.isPlaying) player.toggle(); "Playing." }
    fun leave(c: Caller): Reply = now(c) { "Bye." }

    fun queue(c: Caller): Reply = now(c) {
        val s = player.state.value
        val cur = s.current ?: return@now "Nothing in the queue."
        val next = s.upNextIndices().drop(1).take(10).mapIndexed { i, idx -> s.queue[idx].let { "${i + 1}. ${it.title} · ${it.artist}" } }
        (listOf("Now: **${cur.title}** · ${cur.artist}") + next).joinToString("\n")
    }

    fun nowPlaying(c: Caller): Reply = now(c) {
        val s = player.state.value
        val cur = s.current ?: return@now "Nothing playing."
        "**${cur.title}** · ${cur.artist} · ${clock(player.position.value)} / ${clock(s.durationMs)}"
    }

    /** The playlist names for /playlist's suggestions, at most 25 (Discord's limit). */
    suspend fun playlistNames(prefix: String): List<String> =
        playlists().map { it.first }.filter { it.contains(prefix.trim(), ignoreCase = true) }.take(25)

    private fun now(c: Caller, run: () -> String): Reply = refusal(c, canBring = false) ?: Reply.Text(run())

    private suspend fun withAccess(c: Caller, canBring: Boolean, run: suspend () -> String): Reply {
        refusal(c, canBring)?.let { return it }
        val text = run()
        val bring = place() == null && c.voiceChannelId != null
        return if (bring) Reply.Join(c.serverId, c.voiceChannelId!!, text) else Reply.Text(text)
    }

    /** Why [c] can't do this, or null when they can. */
    private fun refusal(c: Caller, canBring: Boolean): Reply? {
        if (c.voiceChannelId == null) return Reply.Text("Join a voice channel first.")
        val p = place() ?: return if (canBring) null else Reply.Text("I'm not in a voice channel. Use /play or /playlist.")
        if (p.serverId != c.serverId) return Reply.Text("Playing in ${p.serverName} right now.")
        if (p.channelId != c.voiceChannelId) return Reply.Text("Join ${p.channelName} first.")
        return null
    }
}

internal fun ordinal(n: Int): String = "$n" + when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"
    else -> "th"
}

private fun clock(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }
