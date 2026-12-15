package com.spotifry.music.ui.profile

import android.content.Context
import androidx.appcompat.content.res.AppCompatResources
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgeArtTest {
    private val ids = listOf(
        "first_note", "week_in_a_row", "month_in_a_row", "night_owl", "early_bird", "1000_plays",
        "on_repeat", "long_day", "explorer", "fresh_ears", "collector", "playlist_maker",
    )

    @Test fun everyBadgeHasFourDrawables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (id in ids) for (suffix in listOf("", "_locked", "_light", "_locked_light")) {
            val name = "badge_$id$suffix"
            val res = context.resources.getIdentifier(name, "drawable", context.packageName)
            assertNotEquals(name, 0, res)
            assertTrue(name, AppCompatResources.getDrawable(context, res)!!.intrinsicWidth > 0)
        }
    }
}
