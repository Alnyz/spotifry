package com.spotifry.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SettingsProfileTest {
    @Test fun bioIsCleanedAndCut() {
        val s = Settings(MemoryPrefs())
        s.setBio("a".repeat(60) + "\n" + "b".repeat(90))
        assertEquals(BIO_MAX, s.bio.value.length)
        assertFalse(s.bio.value.contains('\n'))
    }

    @Test fun photoAndBannerAreKept() {
        val prefs = MemoryPrefs()
        Settings(prefs).apply { setPhoto("photo-1.jpg"); setBanner("banner-1.jpg") }
        val again = Settings(prefs)
        assertEquals("photo-1.jpg", again.photo.value)
        assertEquals("banner-1.jpg", again.banner.value)
    }

    @Test fun frameIsKept() {
        val prefs = MemoryPrefs()
        Settings(prefs).setFrame(FrameId.VINYL)
        assertEquals(FrameId.VINYL, Settings(prefs).frame.value)
    }
}
