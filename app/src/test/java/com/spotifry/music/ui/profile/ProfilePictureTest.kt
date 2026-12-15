package com.spotifry.music.ui.profile

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.data.FrameId
import com.spotifry.music.data.TopSong
import com.spotifry.music.data.badges
import com.spotifry.music.data.db.SongEntity
import com.spotifry.music.ui.share.CardBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfilePictureTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()
    private val songs = (1..3).map { TopSong(SongEntity("s$it", "A rather long song title number $it", "Artist", 200, null, null, null, null), 600, 9) }
    private fun state(name: String = "Ali", bio: String = "Rainy-day playlists.") = ProfileState(
        name, bio, "", "", "Evening listener", LocalDate.of(2026, 3, 1), 1284, 612, 86, 71, 9,
        emptyList(), songs, badges(emptyList(), emptyList(), emptyList()),
    )
    private val accent = Color(0xFFFF8A3D)

    @Test fun pictureIsStorySize() {
        val b = drawProfilePicture(ctx, state(), null, null, CardBackground.BLACK, null, accent)
        assertEquals(1080, b.width)
        assertEquals(1920, b.height)
    }

    @Test fun longTextStaysInside() {
        val s = state("W".repeat(20), "Rainy-day playlists and far too many late nights with the same five songs, over and over again ok.".padEnd(100, 'x'))
        assertEquals(100, s.bio.length)
        val l = profilePictureLayout(ctx, s)
        assertTrue("name shrinks to fit, at ${l.nameSize}", l.nameSize < 150f)
        assertTrue(l.name!! < l.line!!)
        assertTrue(l.line!! < l.bio!!)
        assertTrue("bio ends at ${l.bioBottom}, numbers at ${l.stats}", l.bioBottom < l.stats)
        assertTrue(l.bioText!!.lineCount <= 3)
        assertTrue(l.stats < l.repeat!!)
        assertTrue("picture ends at ${l.bottom}", l.bottom <= 1920f)
        drawProfilePicture(ctx, s, null, null, CardBackground.ACCENT, null, accent)
    }

    @Test fun noBannerFallsBack() {
        assertNotNull(drawProfilePicture(ctx, state(), null, null, CardBackground.COVER, null, accent))
    }

    // every pin's drawable is found, in both the dark and the light set
    @Test fun earnedPinsDraw() {
        val s = state().copy(badges = BadgeId.entries.map { Badge(it, 1L, it.goal, "") })
        for (bg in CardBackground.entries) drawProfilePicture(ctx, s, null, null, bg, null, Color(0xFFFFE082))
    }

    // every frame draws; fire sits outside the photo disc (photo at x 86..346, y 450..710), so a pixel just outside its top-left differs from none
    @Test fun framesDraw() {
        val none = drawProfilePicture(ctx, state(), null, null, CardBackground.BLACK, null, accent)
        for (f in FrameId.entries) drawProfilePicture(ctx, state().copy(frame = f), null, null, CardBackground.BLACK, null, accent)
        val fire = drawProfilePicture(ctx, state().copy(frame = FrameId.FIRE), null, null, CardBackground.BLACK, null, accent)
        var differs = false
        for (x in 80..130) for (y in 444..500) if (fire.getPixel(x, y) != none.getPixel(x, y)) differs = true
        assertTrue("fire frame leaves the top-left corner untouched", differs)
    }
}
