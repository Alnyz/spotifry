package com.spotifry.music.ui.profile

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.spotifry.music.data.BadgeId
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgeArtTest {
    private val ids = BadgeId.entries.map { it.art } + "hidden"

    @Test fun everyBadgeHasFourDrawables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in ids) for (suffix in listOf("", "_locked", "_light", "_locked_light")) {
            val name = "badge_$id$suffix"
            val res = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertNotEquals(name, 0, res)
            assertTrue(name, ContextCompat.getDrawable(context, res)!!.intrinsicWidth > 0)
        }
    }

    @Test fun hiddenPinHasBothThemes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (name in listOf("badge_hidden", "badge_hidden_light")) {
            val res = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertNotEquals(name, 0, res)
            assertTrue(name, ContextCompat.getDrawable(context, res)!!.intrinsicWidth > 0)
        }
    }
}
