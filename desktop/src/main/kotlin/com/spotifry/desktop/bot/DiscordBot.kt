package com.spotifry.desktop.bot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.JDABuilder
import net.dv8tion.jda.api.audio.AudioModuleConfig
import net.dv8tion.jda.api.audio.AudioSendHandler
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.audio.dave.DaveSessionFactory
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel
import net.dv8tion.jda.api.events.GenericEvent
import net.dv8tion.jda.api.events.channel.GenericChannelEvent
import net.dv8tion.jda.api.events.guild.GuildJoinEvent
import net.dv8tion.jda.api.events.guild.GuildLeaveEvent
import net.dv8tion.jda.api.events.guild.GuildReadyEvent
import net.dv8tion.jda.api.events.guild.override.GenericPermissionOverrideEvent
import net.dv8tion.jda.api.events.role.GenericRoleEvent
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent
import net.dv8tion.jda.api.events.session.SessionDisconnectEvent
import net.dv8tion.jda.api.events.session.SessionResumeEvent
import net.dv8tion.jda.api.exceptions.InvalidTokenException
import net.dv8tion.jda.api.hooks.ListenerAdapter
import net.dv8tion.jda.api.interactions.commands.OptionType
import net.dv8tion.jda.api.interactions.commands.build.Commands
import net.dv8tion.jda.api.requests.GatewayIntent
import net.dv8tion.jda.api.utils.MemberCachePolicy
import net.dv8tion.jda.api.utils.cache.CacheFlag
import java.nio.ByteBuffer

sealed interface BotStatus {
    val text: String
    data object Off : BotStatus { override val text = "Off" }
    data object Starting : BotStatus { override val text = "Starting…" }
    data class Online(val name: String) : BotStatus { override val text get() = "Online as $name" }
    data class InVoice(val name: String, val channel: String, val listeners: Int) : BotStatus {
        override val text get() = "Online as $name · in $channel · $listeners listening"
    }
    data object Reconnecting : BotStatus { override val text = "Reconnecting…" }
    data class Failed(override val text: String) : BotStatus
}

/** A server the bot is in: its text channels, the voice channels it may join, and its roles (no @everyone, no bot roles). */
data class BotServer(val id: String, val name: String, val text: List<Named>, val voice: List<Named>, val roles: List<Named>)

/** Someone on a server, by their server name; [avatar] is a picture link. */
data class BotMember(val id: String, val name: String, val avatar: String?)

/** A running bot, as [DiscordBot] sees it; the real one is JDA, tests use their own. */
interface BotConnection : AutoCloseable {
    val name: String
    /** The bot's owner, or every member of the team that owns it. */
    val owners: Set<String> get() = emptySet()
    /** Discord let the bot see every member of its servers (Server Members Intent). */
    val membersIntent: Boolean get() = false
    fun servers(): List<BotServer> = emptyList()
    /** People to pick as DJs whose name has [query]; without the members intent only those in voice channels now. */
    fun members(serverId: String, query: String): List<BotMember> = emptyList()
    /** Who is in the bot's voice channel, bots left out. */
    fun listeners(): List<BotMember> = emptyList()
    /** Into this voice channel, or over to it from another of the same server; where the bot is now. */
    fun join(serverId: String, channelId: String): BotPlace = throw UnsupportedOperationException("join")
    fun leaveVoice() {}
    override fun close()
}

/** Joining a voice channel failed (Discord refused, or its encryption did). */
class VoiceFailed(message: String) : Exception(message)

fun failureText(e: Throwable): String {
    val chain = generateSequence(e) { it.cause }.toList()
    return when {
        chain.any { it is InvalidTokenException } -> "The token is wrong, paste it again."
        chain.any { it is java.net.UnknownHostException || it is java.net.ConnectException || it is java.net.NoRouteToHostException } -> "No internet."
        chain.any { it is VoiceFailed } -> "Discord refused the voice connection."
        else -> "The bot couldn't start: ${e.message ?: e.javaClass.simpleName}"
    }
}

/** A value fetched until it is found once: while [fetch] fails, it is tried again at most every [every] ms. */
internal class FoundOnce<T : Any>(private val every: Long, private val now: () -> Long = System::currentTimeMillis, private val fetch: () -> T) {
    @Volatile private var value: T? = null
    private var tried: Long? = null

    @Synchronized fun get(): T? {
        value?.let { return it }
        val t = now()
        tried?.let { if (t - it < every) return null }
        tried = t
        return runCatching(fetch).onFailure { System.err.println("discord bot: owner unknown: ${it.message}") }.getOrNull()?.also { value = it }
    }
}

/** Discord closed the login with 4014: the bot asked for the members intent without having it turned on. */
internal fun refusedIntent(e: Throwable): Boolean =
    generateSequence(e) { it.cause }.any { it.message?.let { m -> "4014" in m || m.contains("disallowed intent", ignoreCase = true) } == true }

/**
 * Your own Discord bot, run by Spotifry: one at most, started and stopped from Settings. While it is in a voice channel
 * the player's sound goes there ([playInto]) instead of the speakers. Joined from the app or moved, it arrives paused
 * ([pause]).
 */
class DiscordBot(
    val tokens: BotTokenStore,
    private val commands: BotCommands,
    private val playInto: (PcmMixer?) -> Unit,
    private val scope: CoroutineScope,
    /** Who is a DJ and where the bot answers, per server. */
    val rules: BotRulesStore,
    private val pause: () -> Unit = {},
    private val connect: (token: String, bot: DiscordBot) -> BotConnection = ::jdaConnection,
) {
    private val _status = MutableStateFlow<BotStatus>(BotStatus.Off)
    val status: StateFlow<BotStatus> = _status

    private val _servers = MutableStateFlow<List<BotServer>>(emptyList())
    /** The servers the bot is in, with their channels and roles; empty while it is off. */
    val servers: StateFlow<List<BotServer>> = _servers

    val owners: Set<String> get() = connection?.owners ?: emptySet()
    val membersIntent: Boolean get() = connection?.membersIntent ?: false

    /** The sound the bot sends to Discord. */
    internal val mixer = PcmMixer()

    /** Where the bot plays now, for [BotCommands]; null when it is in no voice channel. */
    @Volatile var place: BotPlace? = null
        internal set

    private val lock = Any()
    private var connection: BotConnection? = null
    private var starting: Job? = null

    init { Runtime.getRuntime().addShutdownHook(Thread { stop() }) }

    fun start(): Unit = synchronized(lock) {
        if (connection != null || starting?.isActive == true) return
        val token = tokens.read() ?: run { _status.value = BotStatus.Failed("Paste your bot's token first."); return }
        _status.value = BotStatus.Starting
        starting = scope.launch(Dispatchers.IO) {
            val c = try { connect(token, this@DiscordBot) } catch (e: Throwable) {
                _status.value = BotStatus.Failed(failureText(e)); return@launch
            }
            synchronized(lock) {
                // turned off while it was starting
                if (_status.value != BotStatus.Starting) { c.close(); return@launch }
                connection = c
                _status.value = BotStatus.Online(c.name)
            }
            serversChanged()
        }
    }

    fun stop(): Unit = synchronized(lock) {
        val running = connection != null || starting?.isActive == true
        starting?.cancel(); starting = null
        if (place != null) left()
        connection?.let { runCatching { it.close() } }
        connection = null
        _servers.value = emptyList()
        // a failed start's reason stays on screen when the switch goes off
        if (running || _status.value !is BotStatus.Failed) _status.value = BotStatus.Off
    }

    fun listeners(): List<BotMember> = connection?.listeners().orEmpty()
    fun members(serverId: String, query: String): List<BotMember> = connection?.members(serverId, query).orEmpty()

    /** Into a voice channel from the app: the sound goes to Discord, paused. The reason when it couldn't, else null. */
    fun joinQuietly(serverId: String, channelId: String): String? = voice { c ->
        joined(c.join(serverId, channelId), mixer, c.listeners().size, quiet = true)
    }

    /** Over to another voice channel of the same server, paused. */
    fun moveTo(channelId: String): String? = voice { c -> place?.let { moved(c.join(it.serverId, channelId)) } }

    fun leaveVoice() {
        connection?.let { runCatching { it.leaveVoice() } }
        left()
    }

    private fun voice(run: (BotConnection) -> Unit): String? {
        val c = connection ?: return "The bot is off."
        return runCatching { run(c) }.exceptionOrNull()?.let { "I couldn't join: ${it.message ?: "Discord refused."}" }
    }

    // ---- called by the connection

    internal fun joined(p: BotPlace, mixer: PcmMixer, listeners: Int, quiet: Boolean = false) {
        place = p
        playInto(mixer)
        if (quiet) pause()
        connection?.let { _status.value = BotStatus.InVoice(it.name, p.channelName, listeners) }
    }

    /** Moved to another channel (from the app, or dragged in Discord): still in Discord, paused. */
    internal fun moved(p: BotPlace) {
        if (place == null) return
        place = p
        pause()
        connection?.let { _status.value = BotStatus.InVoice(it.name, p.channelName, (_status.value as? BotStatus.InVoice)?.listeners ?: 0) }
    }

    internal fun serversChanged() { _servers.value = connection?.let { runCatching { it.servers() }.getOrNull() }.orEmpty() }

    internal fun listenersNow(n: Int) {
        val s = _status.value
        if (s is BotStatus.InVoice) _status.value = s.copy(listeners = n)
    }

    /** Out of the voice channel, for whatever reason: the sound goes back to the speakers, paused. */
    internal fun left() {
        if (place == null) return
        place = null
        playInto(null)
        connection?.let { _status.value = BotStatus.Online(it.name) }
    }

    internal fun reconnecting(on: Boolean) {
        val c = connection ?: return
        _status.value = if (on) BotStatus.Reconnecting else place?.let { BotStatus.InVoice(c.name, it.channelName, (status.value as? BotStatus.InVoice)?.listeners ?: 0) } ?: BotStatus.Online(c.name)
    }

    internal val botCommands get() = commands
    internal val botScope get() = scope
}

/** JDAVE is built for Java 25; it is reached by name so the app's own code doesn't need to compile against it. */
internal fun daveFactory(): DaveSessionFactory =
    Class.forName("club.minnced.discord.jdave.interop.JDaveSessionFactory").getDeclaredConstructor().newInstance() as DaveSessionFactory

internal fun noDaveCallbacks(): net.dv8tion.jda.api.audio.dave.DaveProtocolCallbacks =
    java.lang.reflect.Proxy.newProxyInstance(DiscordBot::class.java.classLoader, arrayOf(net.dv8tion.jda.api.audio.dave.DaveProtocolCallbacks::class.java)) { _, _, _ -> null }
        as net.dv8tion.jda.api.audio.dave.DaveProtocolCallbacks

/**
 * Loads the voice encryption's native code; call it before the window, so before Skia. Skia carries its own C++ stream
 * code, and libdave loaded after it crashes the whole app on joining a voice channel. False when it can't load here.
 */
fun loadVoiceEncryption(): Boolean = runCatching { daveFactory().createDaveSession(noDaveCallbacks(), 0L, 0L).destroy() }
    .onFailure { System.err.println("voice encryption: ${it.message}") }.isSuccess

/**
 * The real bot: JDA with Discord's voice encryption (JDAVE), the slash commands and the sound. It asks for the members
 * intent every start; Discord refuses a bot without it turned on, and then it starts again without.
 */
private fun jdaConnection(token: String, bot: DiscordBot): BotConnection =
    try { jdaConnection(token, bot, members = true) } catch (e: Throwable) {
        if (!refusedIntent(e)) throw e
        System.err.println("discord bot: no Server Members Intent, starting without it")
        jdaConnection(token, bot, members = false)
    }

private fun jdaConnection(token: String, bot: DiscordBot, members: Boolean): BotConnection {
    val listener = JdaListener(bot)
    val dave = daveFactory()
    var jda: JDA? = null
    try {
        val intents = listOfNotNull(GatewayIntent.GUILD_VOICE_STATES, GatewayIntent.GUILD_MEMBERS.takeIf { members })
        jda = JDABuilder.createDefault(token, intents)
            .enableCache(CacheFlag.VOICE_STATE).setMemberCachePolicy(if (members) MemberCachePolicy.ALL else MemberCachePolicy.VOICE)
            .disableCache(CacheFlag.EMOJI, CacheFlag.STICKER, CacheFlag.SOUNDBOARD_SOUNDS, CacheFlag.SCHEDULED_EVENTS)
            .setAudioModuleConfig(AudioModuleConfig().withDaveSessionFactory(dave))
            .addEventListeners(listener)
            .build()
        jda.awaitReady()
    } catch (e: Throwable) {
        // a failed start leaves nothing running
        jda?.shutdownNow()
        throw e
    }
    val ready = jda!!
    listener.jda = ready
    // a lookup that failed is tried again on a later command, so a hiccup at start can't lock the owner out
    val owners = FoundOnce(every = 30_000) {
        val info = ready.retrieveApplicationInfo().complete()
        info.team?.members?.map { it.user.id }?.toSet() ?: setOf(info.owner.id)
    }.also { it.get() }
    return object : BotConnection {
        override val name: String = ready.selfUser.name
        override val owners get() = owners.get() ?: emptySet()
        override val membersIntent = members

        override fun servers() = ready.guilds.map { g ->
            BotServer(g.id, g.name, g.textChannels.map { Named(it.id, it.name) },
                g.voiceChannels.filter { g.selfMember.hasPermission(it, Permission.VOICE_CONNECT) }.map { Named(it.id, it.name) },
                g.roles.filter { !it.isPublicRole && !it.isManaged }.map { Named(it.id, it.name) })
        }

        override fun members(serverId: String, query: String): List<BotMember> {
            val g = ready.getGuildById(serverId) ?: return emptyList()
            val q = query.trim()
            val found = if (members && q.isNotEmpty()) g.retrieveMembersByPrefix(q, 25).get()
                else g.voiceChannels.flatMap { it.members } + if (members) g.memberCache.take(100) else emptyList()
            return found.filter { !it.user.isBot && it.effectiveName.contains(q, ignoreCase = true) }.distinctBy { it.id }.take(25).map(::botMember)
        }

        override fun listeners(): List<BotMember> {
            val p = bot.place ?: return emptyList()
            return ready.getVoiceChannelById(p.channelId)?.members?.filter { !it.user.isBot }?.map(::botMember).orEmpty()
        }

        override fun join(serverId: String, channelId: String): BotPlace {
            val g = ready.getGuildById(serverId) ?: throw VoiceFailed("That server is gone.")
            val ch = g.getVoiceChannelById(channelId) ?: throw VoiceFailed("That channel is gone.")
            listener.connect(g, ch)
            return BotPlace(g.id, g.name, ch.id, ch.name)
        }

        override fun leaveVoice() { bot.place?.let { p -> ready.getGuildById(p.serverId)?.let(listener::disconnect) } }

        override fun close() {
            ready.guilds.forEach { it.audioManager.closeAudioConnection() }
            ready.shutdownNow()
            runCatching { ready.awaitShutdown(java.time.Duration.ofSeconds(5)) }
        }
    }
}

private fun botMember(m: Member) = BotMember(m.id, m.effectiveName, m.effectiveAvatarUrl)

private fun act(command: String): Act? = when (command) {
    "play" -> Act.PLAY; "playlist" -> Act.PLAYLIST; "skip" -> Act.SKIP; "pause" -> Act.PAUSE; "resume" -> Act.RESUME
    "queue" -> Act.QUEUE; "nowplaying" -> Act.NOW; "leave" -> Act.LEAVE; else -> null
}

private class JdaListener(private val bot: DiscordBot) : ListenerAdapter() {
    @Volatile var jda: JDA? = null
    private var emptySince: Job? = null

    // the page shows the servers' channels and roles: kept fresh as they change
    override fun onGenericEvent(e: GenericEvent) {
        if (e is GuildJoinEvent || e is GuildLeaveEvent || e is GenericChannelEvent || e is GenericRoleEvent || e is GenericPermissionOverrideEvent) bot.serversChanged()
    }

    override fun onGuildReady(e: GuildReadyEvent) {
        e.guild.updateCommands().addCommands(
            Commands.slash("play", "Play a song, or add it to the queue").addOption(OptionType.STRING, "song", "Song name", true),
            Commands.slash("playlist", "Play one of the host's playlists").addOption(OptionType.STRING, "name", "Playlist", true, true),
            Commands.slash("skip", "Next song"),
            Commands.slash("pause", "Pause"),
            Commands.slash("resume", "Play again"),
            Commands.slash("queue", "What's playing and what's next"),
            Commands.slash("nowplaying", "The song playing now"),
            Commands.slash("leave", "Leave the voice channel"),
        ).queue()
    }

    override fun onSlashCommandInteraction(e: SlashCommandInteractionEvent) {
        val guild = e.guild ?: return
        val member = e.member
        val voice = member?.voiceState?.channel
        val caller = Caller(guild.id, voice?.id, voice?.name, member?.id.orEmpty(), member?.roles?.map { it.id }?.toSet().orEmpty(),
            e.channel.id, e.channel.name, member?.effectiveName.orEmpty(),
            (e.channel as? net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel)?.parentChannel?.id.orEmpty())
        // the first answer decides public or private, so a refusal is known before it
        act(e.name)?.let { bot.botCommands.check(caller, it) }?.let { e.reply(it.text).setEphemeral(true).queue(); return }
        e.deferReply().queue()
        bot.botScope.launch(Dispatchers.IO) {
            val c = bot.botCommands
            val reply = runCatching {
                when (e.name) {
                    "play" -> c.play(caller, e.getOption("song")?.asString.orEmpty())
                    "playlist" -> c.playlist(caller, e.getOption("name")?.asString.orEmpty())
                    "skip" -> c.skip(caller)
                    "pause" -> c.pause(caller)
                    "resume" -> c.resume(caller)
                    "queue" -> c.queue(caller)
                    "nowplaying" -> c.nowPlaying(caller)
                    "leave" -> c.leave(caller).also { if (it is Reply.Text && it.text == "Bye.") leave(guild) }
                    else -> Reply.Text("I don't know that one.")
                }
            }.getOrElse { Reply.Text("Something went wrong: ${it.message}") }
            val text = when (reply) {
                is Reply.Text -> reply.text
                is Reply.Join -> runCatching { join(guild.jda.getGuildById(reply.serverId)!!, guild.jda.getVoiceChannelById(reply.channelId)!!); reply.then }
                    .getOrElse { "I couldn't join the voice channel: ${it.message ?: "Discord refused."}" }
            }
            if (reply is Reply.Text && reply.private) {
                // the public "thinking…" goes, the answer comes only to the person
                val send = { _: Any? -> e.hook.sendMessage(text).setEphemeral(true).queue() }
                e.hook.deleteOriginal().queue(send, send)
            } else e.hook.sendMessage(text).queue()
        }
    }

    override fun onCommandAutoCompleteInteraction(e: CommandAutoCompleteInteractionEvent) {
        if (e.name != "playlist") return
        bot.botScope.launch(Dispatchers.IO) { e.replyChoiceStrings(bot.botCommands.playlistNames(e.focusedOption.value)).queue() }
    }

    override fun onGuildVoiceUpdate(e: GuildVoiceUpdateEvent) {
        val was = bot.place ?: return
        if (e.guild.id != was.serverId) return
        if (e.member.idLong == e.jda.selfUser.idLong) {
            val to = e.channelJoined
            // disconnected or kicked: that is leaving
            if (to == null) { emptySince?.cancel(); bot.left(); return }
            // dragged to another channel: still in Discord, paused
            if (to.id != was.channelId) bot.moved(BotPlace(e.guild.id, e.guild.name, to.id, to.name))
        }
        val p = bot.place ?: return
        val n = listeners(e.guild.getVoiceChannelById(p.channelId))
        bot.listenersNow(n)
        emptySince?.cancel()
        // nobody left to listen: leave after 30 s, unless someone comes back
        if (n == 0) emptySince = bot.botScope.launch { delay(30_000); val now = bot.place; if (now != null && listeners(e.guild.getVoiceChannelById(now.channelId)) == 0) leave(e.guild) }
    }

    override fun onSessionDisconnect(e: SessionDisconnectEvent) = bot.reconnecting(true)
    override fun onSessionResume(e: SessionResumeEvent) = bot.reconnecting(false)

    private fun listeners(ch: AudioChannel?) = ch?.members?.count { !it.user.isBot } ?: 0

    /** Opens the sound to [ch]; in the same server, a bot already in voice is moved there. */
    fun connect(guild: Guild, ch: AudioChannel) {
        val am = guild.audioManager
        if (am.sendingHandler == null) am.sendingHandler = object : AudioSendHandler {
            private var next: ByteArray? = null
            override fun canProvide(): Boolean { if (next == null) next = bot.mixer.next(); return next != null }
            override fun provide20MsAudio(): ByteBuffer? = next?.let { ByteBuffer.wrap(it) }.also { next = null }
        }
        am.openAudioConnection(ch)
    }

    fun disconnect(guild: Guild) {
        emptySince?.cancel()
        guild.audioManager.closeAudioConnection()
    }

    private fun join(guild: Guild, ch: AudioChannel) {
        connect(guild, ch)
        bot.joined(BotPlace(guild.id, guild.name, ch.id, ch.name), bot.mixer, listeners(ch))
    }

    private fun leave(guild: Guild) {
        disconnect(guild)
        bot.left()
    }
}
