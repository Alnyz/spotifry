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
import net.dv8tion.jda.api.audio.dave.DaveSessionFactory
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel
import net.dv8tion.jda.api.events.guild.GuildReadyEvent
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

/** A running bot, as [DiscordBot] sees it; the real one is JDA, tests use their own. */
interface BotConnection : AutoCloseable {
    val name: String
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

/**
 * Your own Discord bot, run by Spotifry: one at most, started and stopped from Settings. While it is in a voice channel
 * the player's sound goes there ([playInto]) instead of the speakers.
 */
class DiscordBot(
    val tokens: BotTokenStore,
    private val commands: BotCommands,
    private val playInto: (PcmMixer?) -> Unit,
    private val scope: CoroutineScope,
    private val connect: (token: String, bot: DiscordBot) -> BotConnection = ::jdaConnection,
) {
    private val _status = MutableStateFlow<BotStatus>(BotStatus.Off)
    val status: StateFlow<BotStatus> = _status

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
        }
    }

    fun stop(): Unit = synchronized(lock) {
        val running = connection != null || starting?.isActive == true
        starting?.cancel(); starting = null
        if (place != null) left()
        connection?.let { runCatching { it.close() } }
        connection = null
        // a failed start's reason stays on screen when the switch goes off
        if (running || _status.value !is BotStatus.Failed) _status.value = BotStatus.Off
    }

    // ---- called by the connection

    internal fun joined(p: BotPlace, mixer: PcmMixer, listeners: Int) {
        place = p
        playInto(mixer)
        connection?.let { _status.value = BotStatus.InVoice(it.name, p.channelName, listeners) }
    }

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

/** The real bot: JDA with Discord's voice encryption (JDAVE), the slash commands and the sound. */
private fun jdaConnection(token: String, bot: DiscordBot): BotConnection {
    val listener = JdaListener(bot)
    val dave = daveFactory()
    var jda: JDA? = null
    try {
        jda = JDABuilder.createDefault(token, GatewayIntent.GUILD_VOICE_STATES)
            .enableCache(CacheFlag.VOICE_STATE).setMemberCachePolicy(MemberCachePolicy.VOICE)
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
    return object : BotConnection {
        override val name: String = ready.selfUser.name
        override fun close() {
            ready.guilds.forEach { it.audioManager.closeAudioConnection() }
            ready.shutdownNow()
            runCatching { ready.awaitShutdown(java.time.Duration.ofSeconds(5)) }
        }
    }
}

private class JdaListener(private val bot: DiscordBot) : ListenerAdapter() {
    @Volatile var jda: JDA? = null
    private val mixer = PcmMixer()
    private var emptySince: Job? = null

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
        val voice = e.member?.voiceState?.channel
        val caller = Caller(guild.id, voice?.id, voice?.name)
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
            e.hook.sendMessage(text).queue()
        }
    }

    override fun onCommandAutoCompleteInteraction(e: CommandAutoCompleteInteractionEvent) {
        if (e.name != "playlist") return
        bot.botScope.launch(Dispatchers.IO) { e.replyChoiceStrings(bot.botCommands.playlistNames(e.focusedOption.value)).queue() }
    }

    override fun onGuildVoiceUpdate(e: GuildVoiceUpdateEvent) {
        val p = bot.place ?: return
        if (e.guild.id != p.serverId) return
        val self = e.member.idLong == e.jda.selfUser.idLong
        // the bot was moved out or kicked
        if (self && e.channelJoined?.id != p.channelId) { bot.left(); return }
        val n = listeners(e.guild.getVoiceChannelById(p.channelId))
        bot.listenersNow(n)
        emptySince?.cancel()
        // nobody left to listen: leave after 30 s, unless someone comes back
        if (n == 0) emptySince = bot.botScope.launch { delay(30_000); if (listeners(e.guild.getVoiceChannelById(p.channelId)) == 0) leave(e.guild) }
    }

    override fun onSessionDisconnect(e: SessionDisconnectEvent) = bot.reconnecting(true)
    override fun onSessionResume(e: SessionResumeEvent) = bot.reconnecting(false)

    private fun listeners(ch: AudioChannel?) = ch?.members?.count { !it.user.isBot } ?: 0

    private fun join(guild: Guild, ch: AudioChannel) {
        val am = guild.audioManager
        am.sendingHandler = object : AudioSendHandler {
            private var next: ByteArray? = null
            override fun canProvide(): Boolean { if (next == null) next = mixer.next(); return next != null }
            override fun provide20MsAudio(): ByteBuffer? = next?.let { ByteBuffer.wrap(it) }.also { next = null }
        }
        am.openAudioConnection(ch)
        bot.joined(BotPlace(guild.id, guild.name, ch.id, ch.name), mixer, listeners(ch))
    }

    private fun leave(guild: Guild) {
        emptySince?.cancel()
        guild.audioManager.closeAudioConnection()
        bot.left()
    }
}
