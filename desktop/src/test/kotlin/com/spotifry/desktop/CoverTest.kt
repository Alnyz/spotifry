package com.spotifry.desktop

import org.junit.Assert.assertEquals
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage

class CoverTest {
    private fun picture(w: Int, h: Int, bar: Int) = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB).apply {
        createGraphics().apply { color = Color.BLACK; fillRect(0, 0, w, h); color = Color(200, 90, 40); fillRect(0, bar, w, h - 2 * bar) }
    }

    @Test fun barsAboveAndBelowAreCut() {
        val t = trimBars(picture(160, 90, 12))
        assertEquals(160, t.width); assertEquals(66, t.height)
    }

    @Test fun aPictureWithoutBarsStays() {
        val p = picture(160, 90, 0)
        assertEquals(p, trimBars(p))
    }

    @Test fun anAllBlackPictureStays() {
        val p = BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB)
        assertEquals(p, trimBars(p))
    }

    @Test fun coversComeFromTheWebOrTheAllowedFolders() {
        val app = java.io.File("/home/u/.local/share/spotifry")
        val music = java.io.File("/home/u/Music")
        val ok = listOf(app, music)
        assertEquals(true, coverAllowed("https://i.ytimg.com/vi/x/hq.jpg", ok))
        assertEquals(true, coverAllowed("/home/u/.local/share/spotifry/songs/x.jpg", ok))
        assertEquals(true, coverAllowed("file:///home/u/Music/a/cover.jpg", ok))
        assertEquals(false, coverAllowed("/dev/zero", ok))
        assertEquals(false, coverAllowed("file:///etc/passwd", ok))
        assertEquals(false, coverAllowed("/home/u/Music/../.ssh/id_rsa", ok))
        assertEquals(false, coverAllowed("/home/u/Musician/x.jpg", ok))
        assertEquals(false, coverAllowed("ftp://example.org/x.jpg", ok))
        assertEquals(false, coverAllowed("file:///home/u/Music/x.jpg", emptyList()))
    }
}
