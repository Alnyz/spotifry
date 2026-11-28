package com.spotifry.desktop.bot

import com.spotifry.music.data.source.Song
import com.spotifry.music.player.MusicPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import net.dv8tion.jda.api.exceptions.InvalidTokenException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DiscordBotTest {
    private val dir = Files.createTempDirectory("spotifry-bot").toFile()
    private val tokens = BotTokenStore(File(dir, "discord-bot.token"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val commands = BotCommands(unused(), { emptyList<Song>() }, { emptyList() }, { null })
    private val outputs = mutableListOf<PcmMixer?>()

    private var connects = 0
    private var closes = 0
    private var fail: Throwable? = null

    private fun bot() = DiscordBot(tokens, commands, playInto = { outputs += it }, scope = scope, connect = { _, _ ->
        connects++
        fail?.let { throw it }
        object : BotConnection { override val name = "Spotifry Test"; override fun close() { closes++ } }
    })

    private fun waitFor(b: DiscordBot, what: (BotStatus) -> Boolean) = runBlocking { withTimeout(5_000) { b.status.first(what) } }

    @Test fun noTokenNoStart() {
        val b = bot()
        b.start()
        assertEquals(BotStatus.Failed("Paste your bot's token first."), waitFor(b) { it is BotStatus.Failed })
        assertEquals(0, connects)
    }

    @Test fun wrongTokenFailsAndLeavesNothing() {
        tokens.write("MTU3NjI3NzIzNjk3MTk5OTM0Mw.x.y")
        fail = InvalidTokenException()
        val b = bot()
        b.start()
        assertEquals(BotStatus.Failed("The token is wrong, paste it again."), waitFor(b) { it is BotStatus.Failed })
        fail = null
        b.start()
        assertEquals(BotStatus.Online("Spotifry Test"), waitFor(b) { it is BotStatus.Online })
        assertEquals(2, connects)
        assertEquals(0, closes) // the failed start left nothing that needed closing
    }

    @Test fun startTwiceMakesOneBot() {
        tokens.write("MTU3NjI3NzIzNjk3MTk5OTM0Mw.x.y")
        val b = bot()
        b.start(); b.start()
        waitFor(b) { it is BotStatus.Online }
        Thread.sleep(200)
        assertEquals(1, connects)
    }

    @Test fun stopClosesTheBot() {
        tokens.write("MTU3NjI3NzIzNjk3MTk5OTM0Mw.x.y")
        val b = bot()
        b.start()
        waitFor(b) { it is BotStatus.Online }
        b.stop()
        assertEquals(BotStatus.Off, b.status.value)
        assertEquals(1, closes)
        b.stop()
        assertEquals(1, closes)
    }

    @Test fun failureTexts() {
        assertEquals("The token is wrong, paste it again.", failureText(InvalidTokenException()))
        assertEquals("No internet.", failureText(java.net.UnknownHostException("discord.com")))
        assertEquals("No internet.", failureText(RuntimeException(java.net.ConnectException("refused"))))
        assertEquals("Discord refused the voice connection.", failureText(VoiceFailed("handshake")))
        assertEquals("The bot couldn't start: boom", failureText(IllegalStateException("boom")))
    }

    @Test fun statusTexts() {
        assertEquals("Off", BotStatus.Off.text)
        assertEquals("Starting…", BotStatus.Starting.text)
        assertEquals("Online as Spotifry Test", BotStatus.Online("Spotifry Test").text)
        assertEquals("Online as Spotifry Test · in Jamming · 3 listening", BotStatus.InVoice("Spotifry Test", "Jamming", 3).text)
        assertEquals("Reconnecting…", BotStatus.Reconnecting.text)
        assertTrue(BotStatus.Failed("No internet.").text == "No internet.")
    }

    @Suppress("UNCHECKED_CAST")
    private fun unused(): MusicPlayer = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(MusicPlayer::class.java)) { _, _, _ -> throw AssertionError("not used") } as MusicPlayer

    /** The switch going off after a failed start (the app does that) keeps the reason on screen. */
    @Test fun failureStaysWhenSwitchedOff() {
        val b = bot()
        b.start()
        waitFor(b) { it is BotStatus.Failed }
        b.stop()
        assertEquals(BotStatus.Failed("Paste your bot's token first."), b.status.value)
    }
}
