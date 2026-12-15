package com.spotifry.music.ui.profile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spotifry.music.data.FrameId
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FramePickerSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsBothGroupsAndEveryFrame() {
        compose.setContent { MusicTheme { FramePickerContent(FrameId.NONE, null, null, {}, {}) } }
        compose.onNodeWithText("Rings").assertExists()
        compose.onNodeWithText("Decorated").assertExists()
        // the chosen frame's name is also the preview's title, so some names show twice
        FrameId.entries.forEach { compose.onAllNodesWithText(it.label).onFirst().assertExists() }
        compose.onNodeWithText("Use this frame").assertExists()
    }

    @Test fun usesTheFrameTapped() {
        var used: FrameId? = null
        compose.setContent { MusicTheme { FramePickerContent(FrameId.NONE, null, null, { used = it }, {}) } }
        compose.onNodeWithText("Vinyl").performScrollTo().performClick()
        compose.onNodeWithText("Use this frame").performClick()
        assertEquals(FrameId.VINYL, used)
    }
}
