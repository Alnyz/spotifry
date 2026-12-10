package com.spotifry.music.ui.share

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spotifry.music.data.PlaylistLink
import com.spotifry.music.data.source.Song
import com.spotifry.music.ui.theme.MusicTheme
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SharePlaylistSheetTest {
    @get:Rule val compose = createComposeRule()
    private val target = ShareTarget.of("Road trip", listOf(Song("abc", "One", "A", 100, null)))

    private fun show(make: suspend () -> PlaylistLink.Made, send: (String) -> Unit = {}, dismissed: () -> Unit = {}) =
        compose.setContent { MusicTheme { SharePlaylistSheet(target, {}, dismissed, make, send) } }

    @Test fun offersALinkAndNoSongList() {
        show({ error("unused") })
        compose.onNodeWithText("Send a link").assertIsDisplayed()
        compose.onNodeWithText("A short link to this playlist. Friends with Spotifry open it in the app; anyone else sees the songs on a web page.").assertIsDisplayed()
        compose.onNodeWithText("Send the song list").assertDoesNotExist()
        compose.onNodeWithText("Send a picture").assertIsDisplayed()
    }

    @Test fun showsProgressThenSendsTheMessage() {
        val gate = CompletableDeferred<PlaylistLink.Made>()
        val sent = mutableListOf<String>()
        var closed = false
        show({ gate.await() }, { sent += it }, { closed = true })
        compose.onNodeWithText("Send a link").performClick()
        compose.onNodeWithText("Making the link…").assertIsDisplayed().assertIsNotEnabled()
        gate.complete(PlaylistLink.Made("https://x/abcdefg", 0))
        compose.waitForIdle()
        assertEquals(listOf(PlaylistLink.message("Road trip", 1, PlaylistLink.Made("https://x/abcdefg", 0))), sent)
        assertTrue(closed)
    }

    @Test fun failedMakeShowsErrorAndStaysOpen() {
        var closed = false
        show({ throw IOException("down") }, dismissed = { closed = true })
        compose.onNodeWithText("Send a link").performClick()
        compose.onNodeWithText("Couldn't make the link. Check your connection, then try again.").assertIsDisplayed()
        compose.onNodeWithText("Send a link").assertIsDisplayed()
        assertTrue(!closed)
    }

    @Test fun onlyPhoneFilesShowsItsOwnMessage() {
        val sent = mutableListOf<String>()
        show({ throw IllegalArgumentException("None of these songs have a link.") }, { sent += it })
        compose.onNodeWithText("Send a link").performClick()
        compose.onNodeWithText("None of these songs have a link.").assertIsDisplayed()
        assertTrue(sent.isEmpty())
    }
}
