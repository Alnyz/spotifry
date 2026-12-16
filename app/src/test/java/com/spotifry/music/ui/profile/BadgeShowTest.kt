package com.spotifry.music.ui.profile

import android.provider.Settings
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.spotifry.music.Routes
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.theme.MusicTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgeShowTest {
    @get:Rule val compose = createComposeRule()

    private fun show(badges: List<BadgeId>, onDone: () -> Unit = {}) {
        compose.mainClock.autoAdvance = false
        compose.setContent { MusicTheme { BadgeShow(badges, onDone) } }
    }

    @Test fun waitsForSpotifried() {
        assertTrue(badgeShowMayStart(splash = false, covered = false, incoming = false, recapCard = false, route = Routes.LISTEN))
        assertFalse(badgeShowMayStart(false, false, false, recapCard = true, route = Routes.LISTEN))
        assertFalse(badgeShowMayStart(false, false, false, false, Routes.SPOTIFRIED))
        assertFalse(badgeShowMayStart(splash = true, covered = false, incoming = false, recapCard = false, route = Routes.LISTEN))
        assertFalse(badgeShowMayStart(splash = false, covered = true, incoming = false, recapCard = false, route = Routes.LISTEN))
        assertFalse(badgeShowMayStart(splash = false, covered = false, incoming = true, recapCard = false, route = Routes.LISTEN))
        assertTrue(badgeShowMayStart(false, false, false, false, Routes.SEARCH))
    }

    @Test fun recapCardWaitsForBadgeShow() = runTest {
        var showing = true
        var shownYear = 0
        launch { openRecapWhenFree({ showing }, { false }, { true }) { shownYear = 2026 } }
        advanceTimeBy(10_000)
        assertEquals(0, shownYear)
        showing = false
        advanceUntilIdle()
        assertEquals(2026, shownYear)
        // another page in front: the card gives up and the year stays unwritten
        var other = 0
        launch { openRecapWhenFree({ false }, { true }, { true }) { other = 2026 } }
        advanceUntilIdle()
        assertEquals(0, other)
    }

    @Test fun tapEndsTheShow() {
        var done = false
        show(listOf(BadgeId.LOYAL_FAN)) { done = true }
        compose.mainClock.advanceTimeBy(3_800)
        compose.onNodeWithText("Tap to continue").performClick()
        compose.mainClock.advanceTimeBy(800)
        assertTrue(done)
    }

    @Test fun hiddenShowsRiddleThenName() {
        show(listOf(BadgeId.TURN_OF_DAY))
        compose.mainClock.advanceTimeBy(1_700)
        compose.onNodeWithText("“${BadgeId.TURN_OF_DAY.riddle}”").assertExists()
        compose.onNodeWithText("HIDDEN BADGE FOUND").assertExists()
        compose.mainClock.advanceTimeBy(1_500)
        compose.onNodeWithText(BadgeId.TURN_OF_DAY.title).assertExists()
    }

    @Test fun summaryNamesEveryBadge() {
        val five = listOf(BadgeId.WORLD_TOUR, BadgeId.LOYAL_FAN, BadgeId.WEEKEND_MOOD, BadgeId.ON_REPEAT, BadgeId.EXPLORER)
        show(five)
        compose.mainClock.advanceTimeBy(3_000)
        compose.onNodeWithText("5 new badges").assertExists()
        compose.onNodeWithText("1 RARE · 4 COMMON").assertExists()
        five.take(3).forEach { compose.onNodeWithText(it.title).assertExists() }
        compose.onNodeWithText("Also ${BadgeId.ON_REPEAT.title}, ${BadgeId.EXPLORER.title}").assertExists()
    }

    @Test fun stillModeHasNoParticles() {
        val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            show(listOf(BadgeId.YEAR))
            compose.mainClock.advanceTimeBy(2_000)
            compose.onNodeWithTag("badgeParticles", useUnmergedTree = true).assertDoesNotExist()
            compose.onNodeWithText(BadgeId.YEAR.title).assertExists()
        } finally { Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
    }

    @Test fun particlesDrawWhenMotionIsOn() {
        show(listOf(BadgeId.YEAR))
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("badgeParticles", useUnmergedTree = true).assertExists()
    }
}
