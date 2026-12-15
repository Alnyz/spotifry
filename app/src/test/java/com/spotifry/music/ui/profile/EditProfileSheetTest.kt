package com.spotifry.music.ui.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.spotifry.music.ui.theme.MusicTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.spotifry.music.data.BIO_MAX
import com.spotifry.music.data.FrameId
import com.spotifry.music.data.cleanName
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EditProfileSheetTest {
    @get:Rule val compose = createComposeRule()

    private fun show(name: String = "", bio: String = "", frame: FrameId = FrameId.NONE, onPickFrame: () -> Unit = {}, onSave: (String, String) -> Unit = { _, _ -> }) = compose.setContent {
        var n by remember { mutableStateOf(name) }
        var b by remember { mutableStateOf(bio) }
        MusicTheme { EditProfileContent(n, b, null, null, frame, { n = it }, { b = it }, { onSave(cleanName(n), cleanName(b, BIO_MAX)) }, {}, {}, {}, {}, onPickFrame, {}) }
    }

    @Test fun countersFollowInput() {
        show()
        compose.onNodeWithText("Name").performTextInput("Ali")
        compose.onNodeWithText("3 / 20").assertIsDisplayed()
        compose.onNodeWithText("0 / 100").performScrollTo().assertIsDisplayed()
    }

    @Test fun nameIsCutAt20() {
        show()
        compose.onNodeWithText("Name").performTextInput("a".repeat(25))
        compose.onNodeWithText("20 / 20").assertIsDisplayed()
    }

    @Test fun saveSendsCleanText() {
        var saved: Pair<String, String>? = null
        show("Old", "x") { n, b -> saved = n to b }
        compose.onNodeWithText("Name").performTextClearance()
        compose.onNodeWithText("Name").performTextInput("  Ali  ")
        compose.onNodeWithText("Bio").performScrollTo().performTextClearance()
        compose.onNodeWithText("Bio").performTextInput("rain")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        assertEquals("Ali" to "rain", saved)
    }

    @Test fun frameRowShowsTheFrameAndOpensThePicker() {
        var opened = 0
        show(frame = FrameId.HEADPHONES, onPickFrame = { opened++ })
        compose.onNodeWithText("Frame").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Headphones").assertIsDisplayed()
        compose.onNodeWithText("Frame").performClick()
        assertEquals(1, opened)
    }
}
