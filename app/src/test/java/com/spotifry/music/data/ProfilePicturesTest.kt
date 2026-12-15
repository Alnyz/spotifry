package com.spotifry.music.data

import android.graphics.Bitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfilePicturesTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun pictures() = ProfilePictures(java.io.File(tmp.root, "profile"))

    @Test fun missingFileIsNotSet() {
        assertNull(pictures().file(""))
        assertNull(pictures().file("photo-1.jpg"))
    }

    @Test fun saveThenFile() {
        val p = pictures()
        val name = p.save("photo", Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888))
        assertTrue(name.startsWith("photo-"))
        assertTrue(p.file(name)!!.exists())
        p.delete(name)
        assertNull(p.file(name))
    }

    @Test fun bannerCropIsTwoToOne() {
        val b = Bitmap.createBitmap(1000, 1000, Bitmap.Config.ARGB_8888).bannerCrop()
        assertEquals(1000, b.width); assertEquals(500, b.height)
        val big = Bitmap.createBitmap(4000, 1000, Bitmap.Config.ARGB_8888).bannerCrop()
        assertEquals(1600, big.width); assertEquals(800, big.height)
        assertNotNull(big)
    }
}
