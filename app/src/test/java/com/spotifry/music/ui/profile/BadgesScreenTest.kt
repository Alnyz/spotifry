package com.spotifry.music.ui.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadgesScreenTest {
    @get:Rule val compose = createComposeRule()

    private val earnedIds = BadgeId.entries.take(5)
    private val badges = BadgeId.entries.map { id ->
        if (id in earnedIds) Badge(id, 1_700_000_000_000L + id.ordinal * 86_400_000L, id.goal, "")
        else Badge(id, null, if (id == BadgeId.EXPLORER) 86 else 0, if (id == BadgeId.EXPLORER) "86 of 100" else "0 of ${id.goal}")
    }

    private fun show(list: List<Badge> = badges) = compose.setContent { MusicTheme { BadgesScreen(list, {}) } }
    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    @Test fun splitsEarnedAndNotYet() {
        show()
        compose.onNodeWithText("5 of 29 earned").assertIsDisplayed()
        scrollTo("Not yet")
        compose.onNodeWithText("Not yet").assertIsDisplayed()
        // the unearned titles that aren't hidden are all rows under "Not yet"
        BadgeId.entries.drop(5).filter { !it.hidden }.forEach { scrollTo(it.how); compose.onNodeWithText(it.how).assertIsDisplayed() }
    }

    @Test fun notYetShowsNote() {
        show()
        scrollTo("86 of 100")
        compose.onNodeWithText("86 of 100").assertIsDisplayed()
    }

    @Test fun tapEarnedOpensSheet() {
        show()
        compose.onNodeWithText(earnedIds.last().title).performClick() // newest is the first tile, on screen
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test fun countsTwentyNine() {
        val nine = BadgeId.entries.take(9).toSet()
        show(BadgeId.entries.map { Badge(it, if (it in nine) 1_700_000_000_000L else null, 0, "") })
        compose.onNodeWithText("9 of 29 earned").assertIsDisplayed()
    }

    @Test fun hiddenShowsRiddleNotName() {
        show()
        scrollTo(BadgeId.A_TO_Z.riddle!!)
        compose.onNodeWithText(BadgeId.A_TO_Z.riddle!!).assertIsDisplayed()
        compose.onNodeWithText(BadgeId.A_TO_Z.title).assertDoesNotExist()
        compose.onNodeWithText("0 of 7 found").assertIsDisplayed()
    }

    @Config(qualifiers = "w411dp-h6000dp")
    @Test fun notYetSortedByTier() {
        show()
        fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top
        assertTrue(top(BadgeId.LOYAL_FAN.title) < top(BadgeId.HUNDRED_DAYS.title))
        assertTrue(top(BadgeId.HUNDRED_DAYS.title) < top(BadgeId.YEAR.title))
        // closest first inside a tier: Explorer is 86 % along
        assertTrue(top(BadgeId.EXPLORER.title) < top(BadgeId.LOYAL_FAN.title))
    }

    @Test fun tierIsReadAloud() {
        show()
        compose.onNode(hasText(BadgeId.MONTH.title) and hasText("Rare")).assertExists()
    }

    @Test fun foundHiddenBadgeSheetShowsRiddleThenHow() {
        show(badges.map { if (it.id == BadgeId.TURN_OF_DAY) it.copy(earnedAt = 1_800_000_000_000L) else it })
        compose.onNodeWithText(BadgeId.TURN_OF_DAY.title).performClick()
        compose.onNodeWithText(BadgeId.TURN_OF_DAY.riddle!!).assertExists()
        compose.onNodeWithText("How: ${BadgeId.TURN_OF_DAY.how}").assertExists()
    }
}
