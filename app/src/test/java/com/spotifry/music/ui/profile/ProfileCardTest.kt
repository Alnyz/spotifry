package com.spotifry.music.ui.profile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.data.FrameId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileCardTest {
    @get:Rule val compose = createComposeRule()

    private fun state(name: String, title: String?, earned: Int) = ProfileState(
        name, "", "", "", title, null, 0, 0, 0, 0, 0, emptyList(), emptyList(),
        BadgeId.entries.mapIndexed { i, id -> Badge(id, if (i < earned) 1000L + i else null, 0, "") },
    )

    @Test fun notSetUpShowsInvite() {
        compose.setContent { ProfileCard(state("", null, 0), null, {}) }
        compose.onNodeWithText("Your profile").assertExists()
        compose.onNodeWithText("Add a name, a photo and a banner").assertExists()
    }

    @Test fun setUpShowsTitleAndBadges() {
        compose.setContent { ProfileCard(state("Ali", "Evening listener", 5), null, {}) }
        compose.onNodeWithText("Ali").assertExists()
        compose.onNodeWithText("Evening listener · 5 badges").assertExists()
    }

    @Test fun clickOpens() {
        var opened = 0
        compose.setContent { ProfileCard(state("Ali", null, 1), null, { opened++ }) }
        compose.onNodeWithText("1 badge").performClick()
        assertEquals(1, opened)
    }

    @Test fun aFrameKeepsNameAndLine() {
        compose.setContent { ProfileCard(state("Ali", "Evening listener", 5).copy(frame = FrameId.HEADPHONES), null, {}) }
        compose.onNodeWithText("Ali").assertExists()
        compose.onNodeWithText("Evening listener · 5 badges").assertExists()
    }
}
