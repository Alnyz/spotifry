package com.spotifry.music.ui.radio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import com.spotifry.music.data.source.RadioStation
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RadioRowTest {
    @get:Rule val compose = createComposeRule()
    private val harbor = RadioStation("h1", "Harbor Lights FM", "https://s.example/live", null, "Indonesia", "smooth jazz,jazz", "MP3", 128)

    private fun labelled(label: String) = SemanticsMatcher("click label $label") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }

    @Test fun neverUsedShowsWhatRadioIs() {
        compose.setContent { MusicTheme { RadioRow({}) } }
        compose.onNodeWithText("Radio").assertExists()
        compose.onNodeWithText("Live stations and nonstop music").assertExists()
    }

    @Test fun lastStationPlaysAndTheTileStillOpensRadio() {
        var played = 0; var opened = 0
        var live by mutableStateOf(false)
        compose.setContent { MusicTheme { RadioRow({ opened++ }, station = harbor, live = live, onPlay = { played++ }) } }
        compose.onNodeWithText("Harbor Lights FM").assertExists()
        compose.onNodeWithText("Radio · Smooth jazz").assertExists()
        compose.onNode(labelled("Play Harbor Lights FM")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, played); assertEquals(0, opened)
        compose.onNode(labelled("Open Harbor Lights FM")).performClick()
        assertEquals(1, opened)
        live = true
        compose.onNodeWithText("Live on Radio").assertExists()
        compose.onNode(labelled("Pause Harbor Lights FM")).assertExists()
    }
}
