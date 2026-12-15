package com.spotifry.music.ui.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNode
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.theme.MusicTheme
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

    private fun show() = compose.setContent { MusicTheme { BadgesScreen(badges, {}) } }
    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    @Test fun splitsEarnedAndNotYet() {
        show()
        compose.onNodeWithText("5 of 12 earned").assertIsDisplayed()
        scrollTo("Not yet")
        compose.onNodeWithText("Not yet").assertIsDisplayed()
        // the seven unearned titles are all rows under "Not yet"
        BadgeId.entries.drop(5).forEach { scrollTo(it.how); compose.onNodeWithText(it.how).assertIsDisplayed() }
    }

    @Test fun notYetShowsNote() {
        show()
        scrollTo("86 of 100")
        compose.onNodeWithText("86 of 100").assertIsDisplayed()
    }

    @Test fun tapEarnedOpensSheet() {
        show()
        compose.onNodeWithText(earnedIds.first().title).performClick()
        compose.onNodeWithText("Done").assertIsDisplayed()
    }
}
