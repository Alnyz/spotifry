package com.spotifry.music.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spotifry.music.data.spotifried.song
import com.spotifry.music.ui.components.LocalNowPlaying
import com.spotifry.music.ui.components.NowPlayingMark
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MostPlayedGridTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tappingThePlayingSongOpensThePlayerAndOthersPlay() {
        var played = -1
        var opened = 0
        compose.setContent {
            MusicTheme {
                CompositionLocalProvider(LocalNowPlaying provides NowPlayingMark("b", true) { opened++ }) {
                    MostPlayedGrid(listOf(song("a"), song("b")), emptySet(), { played = it }, {})
                }
            }
        }
        compose.onNodeWithText("Song b").performClick()
        assertEquals(1, opened)
        assertEquals(-1, played)
        compose.onNodeWithText("Song a").performClick()
        assertEquals(0, played)
    }
}
