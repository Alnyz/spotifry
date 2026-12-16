package com.spotifry.music.player

import androidx.compose.ui.test.junit4.createComposeRule
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.profile.BadgeShow
import com.spotifry.music.ui.theme.MusicTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MuffleTest {
    @get:Rule val compose = createComposeRule()

    @Test fun muffleLowersThenRestores() = runTest {
        val applied = ArrayList<Voice>()
        val m = Muffle({ applied += it }, { false })
        m.set(true)
        assertEquals(Voice(0.7f, FILTER_LOWPASS, 400f), m.voice)
        assertEquals(m.voice, applied.last())
        // the sweep goes down, never up
        assertTrue(applied.zipWithNext().all { (a, b) -> b.hz <= a.hz })
        m.set(false)
        assertEquals(Voice(1f, FILTER_OFF, 0f), applied.last())
        assertEquals(1f, m.voice.gain)
    }

    @Test fun muffleIgnoredDuringTransition() = runTest {
        val applied = ArrayList<Voice>()
        var overlapping = true
        val m = Muffle({ applied += it }, { overlapping })
        m.set(true)
        assertTrue(applied.isEmpty())
        // opening with nothing muffled leaves the overlap's filter alone
        m.set(false)
        assertTrue(applied.isEmpty())
        // muffled, then an overlap starts: opening still runs
        overlapping = false; m.set(true); overlapping = true
        m.set(false)
        assertEquals(FILTER_OFF, applied.last().mode)
    }

    @Test fun showAlwaysUnmuffles() {
        val calls = ArrayList<Boolean>()
        var on by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { MusicTheme { if (on) BadgeShow(listOf(BadgeId.YEAR), {}, onMuffle = { calls += it }) } }
        compose.mainClock.advanceTimeBy(400) // in flight: muffled
        assertEquals(listOf(true), calls)
        on = false
        compose.mainClock.advanceTimeBy(100)
        assertEquals(false, calls.last())
    }
}
