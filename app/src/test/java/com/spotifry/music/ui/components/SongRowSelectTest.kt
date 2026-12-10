package com.spotifry.music.ui.components

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.spotifry.music.data.DownloadState
import com.spotifry.music.data.source.Song
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SongRowSelectTest {
    @get:Rule val compose = createComposeRule()

    private val song = Song("a", "Night Ferry", "Mara Vell", 200, null)

    @Test fun selectModeSwapsTheDotsForATickBoxThatFollowsSelected() {
        compose.setContent { SongRow(song, saved = false, onClick = {}, onMore = {}, selected = true) }
        compose.onNodeWithContentDescription("More options").assertDoesNotExist()
        compose.onNode(isToggleable()).assertIsOn()
    }

    @Test fun anUnpickedRowHasAnOffTickBox() {
        compose.setContent { SongRow(song, saved = false, onClick = {}, onMore = {}, selected = false) }
        compose.onNode(isToggleable()).assertIsOff()
    }

    @Test fun normalRowKeepsItsDots() {
        compose.setContent { SongRow(song, saved = false, onClick = {}, onMore = {}) }
        compose.onNodeWithContentDescription("More options").assertExists()
    }

    @Test fun savingShowsPercent() {
        compose.setContent { SongRow(song, saved = false, onClick = {}, onMore = {}, saving = DownloadState.Downloading(0.6f)) }
        compose.onNodeWithText("Saving · 60%").assertExists()
    }

    @Test fun waitingShowsWaiting() {
        compose.setContent { SongRow(song, saved = false, onClick = {}, onMore = {}, saving = DownloadState.Waiting) }
        compose.onNodeWithText("Waiting").assertExists()
    }
}
