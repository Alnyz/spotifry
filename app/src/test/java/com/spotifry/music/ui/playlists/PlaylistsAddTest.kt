package com.spotifry.music.ui.playlists

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlaylistsAddTest {
    @get:Rule val compose = createComposeRule()
    private var made = 0
    private var imported = 0

    private fun show() = compose.setContent {
        MusicTheme {
            var naming by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            PlaylistsContent(emptyList(), {}, { made++; naming = true }, onImport = { imported++ })
            if (naming) NameDialog("New playlist", "Create", "", { naming = false }) {}
        }
    }

    @Test fun plusShowsBothActionsAndNewOpensTheNameDialog() {
        show()
        compose.onNodeWithText("Import a playlist").assertDoesNotExist()
        compose.onNodeWithContentDescription("Add a playlist").performClick()
        compose.onNodeWithText("Import a playlist").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
        compose.onNodeWithText("New playlist").performClick()
        assertEquals(1, made)
        compose.onNodeWithText("Create").assertIsDisplayed()
    }

    @Test fun importCallsImport() {
        show()
        compose.onNodeWithContentDescription("Add a playlist").performClick()
        compose.onNodeWithText("Import a playlist").performClick()
        assertEquals(1, imported)
        compose.onNodeWithText("Import a playlist").assertDoesNotExist()
    }

    @Test fun tappingTheDimmedPageClosesIt() {
        show()
        compose.onNodeWithContentDescription("Add a playlist").performClick()
        compose.onNodeWithTag("add scrim").performClick()
        compose.onNodeWithText("Import a playlist").assertDoesNotExist()
        compose.onNodeWithContentDescription("Add a playlist").assertIsDisplayed()
        assertEquals(0, made + imported)
    }
}
