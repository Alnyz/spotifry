package com.spotifry.music.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class CoverBlurTest {
    @Test fun aHardEdgeComesOutSoftAndSmall() {
        val half = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (x in 0 until 64) for (y in 0 until 64) half.setPixel(x, y, if (x < 32) Color.BLACK else Color.WHITE)
        val out = blurOf(half)
        assertEquals(32, out.width)
        // across the old edge the brightness now steps gently, never more than a fifth of the way at once
        val row = (0 until 32).map { Color.red(out.getPixel(it, 16)) }
        assertTrue(row.zipWithNext().all { (a, b) -> b - a in 0..60 })
        assertTrue(row.first() < 20 && row.last() > 235)
    }

    @Test fun aCoverGivesAnAccentOfItsHueAndAGreyOneNone() {
        fun plain(c: Int) = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(c) }
        assertEquals(null, accentOf(plain(Color.rgb(120, 120, 124))))
        val a = accentOf(plain(Color.rgb(40, 60, 140)))!!
        assertEquals(230f, com.spotifry.music.ui.theme.hsv(a.dark).first, 6f)
        assertTrue(com.spotifry.music.ui.theme.contrast(a.light, androidx.compose.ui.graphics.Color.White) >= 4.5f)
    }

    @Test fun theAccentAveragesTheWholeCoverNotItsMiddle() {
        // a yellow logo with a dark, faintly red face in the middle, like a radio station's
        val logo = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(250, 230, 20)) }
        for (x in 24 until 40) for (y in 24 until 40) logo.setPixel(x, y, Color.rgb(38, 30, 30))
        val a = accentOf(logo)!!
        assertEquals(55f, com.spotifry.music.ui.theme.hsv(a.dark).first, 10f)
    }
}
