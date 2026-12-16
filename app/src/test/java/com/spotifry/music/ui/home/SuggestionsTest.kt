package com.spotifry.music.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.spotifry.music.data.source.PageLink
import com.spotifry.music.data.source.SearchType
import com.spotifry.music.data.source.Song
import com.spotifry.music.data.source.Suggestions
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SuggestionsTest {
    @get:Rule val compose = createComposeRule()
    private val bonJovi = Suggestions(
        words = listOf("bon jovi", "bon jovi always", "bon jovi bed of roses", "bon jovi it's my life"),
        artist = PageLink(SearchType.ARTISTS, "https://www.youtube.com/channel/UC1", "Bon Jovi", "", null),
        artistLine = "52.9M monthly audience",
        songs = listOf(Song("aaaaaaaaaaa", "Always", "Bon Jovi", 0, null)),
        plays = mapOf("aaaaaaaaaaa" to "1.5B plays"),
    )

    @Test fun typingShowsThreeWordsTheArtistAndSongsWithoutTheHeader() {
        val searched = ArrayList<String>()
        var text by mutableStateOf("bon jo")
        compose.setContent {
            MusicTheme { Box(Modifier.size(412.dp, 900.dp)) { SearchContent(text, { text = it }, SearchState.Idle, emptySet(), emptyList(), { _, _ -> }, {}, {}, {}, suggestions = bonJovi, onWord = { searched += it }) } }
        }
        compose.onNodeWithText("Search").assertDoesNotExist()
        compose.onNodeWithText("bon jovi bed of roses").assertIsDisplayed()
        compose.onNodeWithText("bon jovi it's my life").assertDoesNotExist()
        compose.onNodeWithText("52.9M monthly audience").assertIsDisplayed()
        compose.onNodeWithText("SONGS").assertIsDisplayed()
        compose.onNodeWithText("Bon Jovi · 1.5B plays").assertIsDisplayed()
        // the arrow only fills the box; the row searches
        compose.onNodeWithContentDescription("Put “bon jovi always” in the search box").performClick()
        assertEquals("bon jovi always", text)
        assertEquals(emptyList<String>(), searched)
        compose.onNodeWithText("bon jovi").performClick()
        assertEquals(listOf("bon jovi"), searched)
    }

    @Test fun noSuggestionsKeepsTheHeader() {
        compose.setContent { MusicTheme { SearchContent("bon jo", {}, SearchState.Idle, emptySet(), emptyList(), { _, _ -> }, {}, {}, {}) } }
        compose.onNodeWithText("Search").assertIsDisplayed()
    }
}
