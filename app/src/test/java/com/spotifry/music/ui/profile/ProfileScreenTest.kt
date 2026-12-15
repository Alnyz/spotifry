package com.spotifry.music.ui.profile

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.data.FrameId
import com.spotifry.music.data.source.Song
import com.spotifry.music.data.testSong
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProfileScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun state(name: String = "", earned: Int = 0) = ProfileState(
        name, "", "", "", null, null, 0, 0, 0, 0, 0, emptyList(), emptyList(),
        BadgeId.entries.mapIndexed { i, id -> Badge(id, if (i < earned) 1000L + i else null, 0, "") },
    )

    private fun show(state: ProfileState, song: Song? = null) = compose.setContent {
        MusicTheme { ProfileScreen(state, song, song != null, { 0L }, 200_000L, null, null, {}, {}, {}, {}, {}) }
    }

    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    @Test fun emptyProfileStillRenders() {
        show(state())
        compose.onNodeWithText("Your profile").assertExists()
        compose.onNodeWithText("Add a name, a photo and a banner").assertExists()
        scrollTo("Only you see this. It stays on your phone.")
        compose.onNodeWithText("Only you see this. It stays on your phone.").assertExists()
        compose.onNodeWithText("plays").assertExists()
        compose.onNodeWithText("Since", substring = true).assertDoesNotExist()
    }

    @Test fun nowPlayingOnlyWhenPlaying() {
        show(state("Ali"))
        // the cards item must be on screen, or the check below passes without looking
        scrollTo("Badges · 0 of 12")
        compose.onNodeWithText("Now playing").assertDoesNotExist()
    }

    @Test fun nowPlayingShowsTheSong() {
        show(state("Ali"), testSong)
        scrollTo("Now playing")
        compose.onNodeWithText("Now playing").assertExists()
        compose.onNodeWithText(testSong.title).assertExists()
    }

    @Test fun badgeHeaderCounts() {
        show(state("Ali", earned = 5))
        scrollTo("Badges · 5 of 12")
        compose.onNodeWithText("Badges · 5 of 12").assertExists()
    }

    @Test fun aFrameKeepsNameAndButtonsInPlace() {
        show(state("Ali").copy(frame = FrameId.VINYL))
        compose.onNodeWithText("Ali").assertIsDisplayed()
        compose.onNodeWithText("Share").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit profile").assertIsDisplayed()
        compose.onNodeWithContentDescription("Your listening").assertIsDisplayed()
    }
}
