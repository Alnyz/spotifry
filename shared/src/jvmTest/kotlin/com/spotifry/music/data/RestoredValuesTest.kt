package com.spotifry.music.data

import com.spotifry.music.player.Trim
import com.spotifry.music.player.Trims
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Values a restored backup put in the store are kept in range when read. */
class RestoredValuesTest {
    @Test fun badSpeedAndPitchAreClamped() {
        val prefs = MemoryPrefs()
        prefs.edit().putFloat(Settings.SPEED, 0f).putInt(Settings.PITCH, 40).apply()
        val s = Settings(prefs)
        assertEquals(.25f, s.speed.value)
        assertEquals(6, s.pitch.value)
        prefs.edit().putFloat(Settings.SPEED, Float.NaN).putInt(Settings.PITCH, -40).apply()
        assertEquals(1f, Settings(prefs).speed.value)
        assertEquals(-6, Settings(prefs).pitch.value)
        s.setSpeed(-3f)
        assertEquals(.25f, s.speed.value)
    }

    @Test fun badTrimsAreMended() {
        val prefs = MemoryPrefs()
        prefs.edit().putString("a", "-500,2000").putString("b", "5000,3000").putString("c", "-1,").apply()
        val trims = Trims(prefs)
        assertEquals(Trim(0, 2000), trims["a"])
        assertEquals(Trim(5000, null), trims["b"])
        assertNull(trims["c"])
    }
}
