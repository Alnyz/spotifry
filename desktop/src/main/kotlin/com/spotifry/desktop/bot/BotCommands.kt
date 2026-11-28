package com.spotifry.desktop.bot

import com.spotifry.music.data.source.Song
import com.spotifry.music.player.MusicPlayer

/**
 * Who sent a command: their server, the voice channel they are in (null when none), who they are (empty when Discord
 * gave no member), their roles, and the channel they typed in ([parentChannelId]: the channel a thread belongs to).
 */
data class Caller(
    val serverId: String, val voiceChannelId: String?, val voiceChannelName: String?,
    val userId: String = "", val roleIds: Set<String> = emptySet(), val channelId: String = "", val channelName: String = "",
    val userName: String = "",
    val parentChannelId: String = "",
)

/** What a command does, and the words of its refusal for a non-DJ; null words: everyone may. */
enum class Act(val words: String?) {
    PLAY(null), PLAYLIST("play a playlist"), SKIP("skip"), PAUSE("pause"), RESUME("resume"), QUEUE(null), NOW(null), LEAVE("make me leave"),
}

/** Where the bot is playing right now. */
data class BotPlace(val serverId: String, val serverName: String, val channelId: String, val channelName: String)

sealed interface Reply {
    /** [private]: only the person who typed the command sees it. */
    data class Text(val text: String, val private: Boolean = false) : Reply
    /** The bot has to go to this channel first, then answer [then]. */
    data class Join(val serverId: String, val channelId: String, val then: String) : Reply
}

/**
 * What each Discord command does to the player, without Discord: [DiscordBot] turns slash commands into these calls and
 * the replies into messages. Only people in the bot's voice channel can change the music, and only DJs can change what
 * plays; [check] says why not, before anything runs.
 */
class BotCommands(
    private val player: MusicPlayer,
    private val search: suspend (String) -> List<Song>,
    /** "Saved songs" first, then each playlist: its name and how to load its songs. */
    private val playlists: suspend () -> List<Pair<String, suspend () -> List<Song>>>,
    private val place: () -> BotPlace?,
    private val rules: (serverId: String) -> ServerRules = { ServerRules() },
    private val owners: () -> Set<String> = { emptySet() },
    /** The ids of the server's channels that still exist. */
    private val channels: (serverId: String) -> Set<String> = { emptySet() },
    /** A voice channel's name, or null when the id is no voice channel of that server. */
    private val voiceName: (serverId: String, channelId: String) -> String? = { _, _ -> null },
) {
    private val added = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Who added this song with /play, by their server name. */
    fun addedBy(songId: String): String? = added[songId]

    /** Why [c] may not do [act], as a private reply, or null when they may: where, then who, then the voice channel. */
    fun check(c: Caller, act: Act): Reply.Text? {
        val owner = c.userId.isNotEmpty() && c.userId in owners()
        val r = rules(c.serverId)
        if (!owner) {
            val existing = channels(c.serverId)
            // a thread answers where its channel does
            if (!r.answersIn(c.parentChannelId.ifEmpty { c.channelId }, existing)) {
                val first = r.onlyChannels!!.first { it.id in existing }
                return Reply.Text("I only answer in #${first.name}.", private = true)
            }
            // the voice list limits where /play brings the bot; next to it, anyone may add songs
            if ((act == Act.PLAY || act == Act.PLAYLIST) && place() == null) {
                val voice = r.onlyChannels.orEmpty().filter { it.id in existing && voiceName(c.serverId, it.id) != null }
                if (voice.isNotEmpty() && c.voiceChannelId != null && voice.none { it.id == c.voiceChannelId })
                    return Reply.Text("I can't play in ${c.voiceChannelName}.", private = true)
            }
        }
        act.words?.let { if (!r.isDj(c.userId, c.roleIds, owners())) return Reply.Text("You don't have permission to $it.", private = true) }
        return refusal(c, canBring = act == Act.PLAY || act == Act.PLAYLIST)
    }

    suspend fun play(c: Caller, query: String): Reply = withAccess(c, Act.PLAY) {
        val song = search(query).firstOrNull() ?: return@withAccess Reply.Text("Nothing found for \"$query\".", private = true)
        if (c.userName.isNotEmpty()) added[song.id] = c.userName
        val s = player.state.value
        if (s.isPlaying || s.wantsPlay) {
            val at = s.queue.size
            player.insert(at, song)
            val n = player.state.value.upNextIndices().indexOf(at)
            Reply.Text("Added **${song.title}** by ${song.artist} (${ordinal(n)} in queue)")
        } else {
            if (s.queue.isEmpty()) player.playList(listOf(song), 0, "Discord")
            else { player.insert(s.currentIndex + 1, song); player.skipTo(s.currentIndex + 1) }
            Reply.Text("Playing **${song.title}** by ${song.artist}")
        }
    }

    suspend fun playlist(c: Caller, name: String): Reply = withAccess(c, Act.PLAYLIST) {
        val (title, load) = playlists().firstOrNull { it.first.equals(name.trim(), ignoreCase = true) }
            ?: return@withAccess Reply.Text("No playlist called \"$name\".", private = true)
        val songs = load()
        if (songs.isEmpty()) return@withAccess Reply.Text("$title is empty.")
        player.playList(songs, 0, title)
        Reply.Text("Playing $title (${songs.size} songs)")
    }

    fun skip(c: Caller): Reply = now(c, Act.SKIP) { player.next(); "Skipped." }
    fun pause(c: Caller): Reply = now(c, Act.PAUSE) { player.pause(); "Paused." }
    fun resume(c: Caller): Reply = now(c, Act.RESUME) { if (!player.state.value.isPlaying) player.toggle(); "Playing." }
    fun leave(c: Caller): Reply = now(c, Act.LEAVE) { "Bye." }

    fun queue(c: Caller): Reply = now(c, Act.QUEUE) {
        val s = player.state.value
        val cur = s.current ?: return@now "Nothing in the queue."
        val next = s.upNextIndices().drop(1).take(10).mapIndexed { i, idx -> s.queue[idx].let { "${i + 1}. ${it.title} · ${it.artist}" + (added[it.id]?.let { by -> " · added by $by" } ?: "") } }
        (listOf("Now: **${cur.title}** · ${cur.artist}") + next).joinToString("\n")
    }

    fun nowPlaying(c: Caller): Reply = now(c, Act.NOW) {
        val s = player.state.value
        val cur = s.current ?: return@now "Nothing playing."
        "**${cur.title}** · ${cur.artist} · ${clock(player.position.value)} / ${clock(s.durationMs)}"
    }

    /** The playlist names for /playlist's suggestions, at most 25 (Discord's limit). */
    suspend fun playlistNames(prefix: String): List<String> =
        playlists().map { it.first }.filter { it.contains(prefix.trim(), ignoreCase = true) }.take(25)

    private fun now(c: Caller, act: Act, run: () -> String): Reply = check(c, act) ?: Reply.Text(run())

    private suspend fun withAccess(c: Caller, act: Act, run: suspend () -> Reply.Text): Reply {
        check(c, act)?.let { return it }
        val reply = run()
        // a private answer did nothing, so there's nothing to bring the bot in for
        val bring = !reply.private && place() == null && c.voiceChannelId != null
        return if (bring) Reply.Join(c.serverId, c.voiceChannelId!!, reply.text) else reply
    }

    /** Why [c] can't do this, or null when they can. */
    private fun refusal(c: Caller, canBring: Boolean): Reply.Text? {
        if (c.voiceChannelId == null) return Reply.Text("Join a voice channel first.", private = true)
        val p = place() ?: return if (canBring) null else Reply.Text("I'm not in a voice channel. Use /play or /playlist.", private = true)
        if (p.serverId != c.serverId) return Reply.Text("Playing in ${p.serverName} right now.", private = true)
        if (p.channelId != c.voiceChannelId) return Reply.Text("Join ${p.channelName} first.", private = true)
        return null
    }
}

internal fun ordinal(n: Int): String = "$n" + when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"
    else -> "th"
}

internal fun clock(ms: Long): String { val s = ms / 1000; return "%d:%02d".format(s / 60, s % 60) }
