package com.spotifry.music.ui.home

import com.spotifry.music.data.db.PlaylistWithCounts
import com.spotifry.music.player.PlayerUiState
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInRoot
import org.junit.Assert.assertTrue
import com.spotifry.music.data.db.toEntity
import com.spotifry.music.data.source.Song
import com.spotifry.music.data.testSong
import com.spotifry.music.ui.components.ErrorRow
import com.spotifry.music.ui.components.SongRow
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun loadingRowsShowWhileSearching() {
        compose.setContent { MusicTheme { SearchResults(SearchState.Loading, emptySet(), { _, _ -> }, {}, {}) } }
        compose.onAllNodesWithTag("loading_row").assertCountEquals(3)
    }

    @Test fun errorRowShowsExactCopyAndRetryButton() {
        var retried = 0
        compose.setContent { MusicTheme { ErrorRow("Sample", onRetry = { retried++ }) } }
        compose.onNodeWithText("Couldn't load Sample. Check your connection, then try again.").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertEquals(1, retried)
    }

    @Test fun savedSongShowsDownloadMark() {
        compose.setContent { MusicTheme { SongRow(testSong, saved = true, onClick = {}, onMore = {}) } }
        compose.onNodeWithContentDescription("Saved on this phone").assertIsDisplayed()
    }

    @Test fun unsavedSongHasNoDownloadMark() {
        compose.setContent { MusicTheme { SongRow(testSong, saved = false, onClick = {}, onMore = {}) } }
        compose.onAllNodesWithTag("saved_mark").assertCountEquals(0)
    }

    @Test fun listenShowsRecentAndAMixThatQueuesOneSong() {
        val recent = listOf(testSong.toEntity(), Song("def", "Second", "Other", 100, null).toEntity())
        var played: List<Song>? = null
        compose.setContent { MusicTheme { HomeContent(recent, emptySet(), { l, _, _ -> played = l }, {}) } }
        compose.onNodeWithText("Title").assertIsDisplayed()
        val list = compose.onAllNodes(hasScrollToNodeAction()).onFirst()
        list.performScrollToNode(hasText("Second"))
        compose.onNodeWithText("Second").assertIsDisplayed()
        list.performScrollToNode(hasText("Mix from Title"))
        compose.onNodeWithText("Mix from Title").performClick()
        assertEquals(listOf("abc"), played?.map { it.id })
    }

    @Test fun topRowOpensProfileAndSettings() {
        var profile = 0; var settings = 0
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { _, _, _ -> }, {}, onOpenSettings = { settings++ }, onOpenProfile = { profile++ }) } }
        compose.onNodeWithContentDescription("Profile").performClick()
        assertEquals(1, profile)
        compose.onNodeWithContentDescription("Settings").performClick()
        assertEquals(1, settings)
    }

    @Test fun greetingSecondLine() {
        compose.setContent { MusicTheme { HomeContent(listOf(testSong.toEntity()), emptySet(), { _, _, _ -> }, {}) } }
        compose.onNodeWithText("Pick up where you left off").assertIsDisplayed()
        compose.onAllNodesWithText("Let's find your first song").assertCountEquals(0)
    }

    @Test fun greetingSecondLineWithNothingYet() {
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { _, _, _ -> }, {}) } }
        compose.onNodeWithText("Let's find your first song").assertIsDisplayed()
        compose.onAllNodesWithText("Pick up where you left off").assertCountEquals(0)
    }

    private val first = testSong.toEntity()
    private val second = Song("def", "Second", "Other", 100, null)
    private val history = listOf(first, second.toEntity())
    private fun home(player: PlayerUiState, toggled: () -> Unit = {}, opened: () -> Unit = {}, played: (List<Song>) -> Unit = {}, paused: () -> Unit = {}) = compose.setContent {
        MusicTheme { HomeContent(history, emptySet(), { l, _, _ -> played(l) }, {}, player = player, onToggle = toggled, onPause = paused, onOpenPlayer = opened) }
    }

    @Test fun playingSongLeadsPickUp() {
        var stopped = 0; var opened = 0
        val searched = Song("zzz", "Searched", "Somebody", 100, null)
        compose.setContent {
            MusicTheme { HomeContent(history, emptySet(), { _, _, _ -> }, {}, player = PlayerUiState(current = searched, isPlaying = true, wantsPlay = true), onPause = { stopped++ }, onOpenPlayer = { opened++ }) }
        }
        compose.onNodeWithText("Searched").assertIsDisplayed()
        compose.onNodeWithContentDescription("Playing").assertExists()
        compose.onNodeWithContentDescription("Pause").performClick()
        assertEquals(1, stopped)
        compose.onNodeWithText("Searched").performClick()
        assertEquals(1, opened)
        // the song that was last in the history is still there, behind it
        compose.onAllNodesWithText("Title").assertCountEquals(1)
    }

    @Test fun pausedSongPlaysFromTheControl() {
        var toggled = 0
        home(PlayerUiState(current = testSong, isPlaying = false, wantsPlay = false), { toggled++ })
        compose.onNodeWithContentDescription("Play").performClick()
        assertEquals(1, toggled)
    }

    @Test fun bufferingSongCanBePausedBeforeSoundStarts() {
        var stopped = 0
        home(PlayerUiState(current = testSong, isPlaying = false, wantsPlay = true, buffering = true), paused = { stopped++ })
        compose.onNodeWithContentDescription("Pause").performClick()
        assertEquals(1, stopped)
    }

    @Test fun anotherAppHoldingTheSoundShowsPlayNotPause() {
        home(PlayerUiState(current = testSong, isPlaying = false, wantsPlay = true, buffering = false))
        compose.onNodeWithContentDescription("Play").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Pause").assertCountEquals(0)
    }

    @Test fun aFailedSongSaysSoUnderTheTitleAndTheControlTriesAgain() {
        var toggled = 0
        home(PlayerUiState(current = testSong, failed = true), { toggled++ })
        compose.onNodeWithText("Couldn't play").assertIsDisplayed()
        compose.onNodeWithContentDescription("Try again").performClick()
        assertEquals(1, toggled)
    }

    @Test fun endedSongPlaysAgain() {
        var played: Triple<List<Song>, Int, String>? = null
        compose.setContent {
            MusicTheme { HomeContent(history, emptySet(), { l, i, n -> played = Triple(l, i, n) }, {}, player = PlayerUiState(current = testSong, ended = true)) }
        }
        compose.onNodeWithContentDescription("Play").performClick()
        assertEquals(Triple(listOf("abc", "def"), 0, "Recently played"), played?.let { Triple(it.first.map { s -> s.id }, it.second, it.third) })
    }

    @Test fun noHistoryNoPickUp() {
        val lists = listOf(PlaylistWithCounts(1, "Older", 3, 0, 1), PlaylistWithCounts(2, "Road trip", 48, 0, 2))
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { _, _, _ -> }, {}, playlists = lists) } }
        compose.onAllNodesWithText("Pick up where you left off").assertCountEquals(0)
        list.performScrollToNode(hasText("Your playlists"))
        compose.onNodeWithText("Road trip").assertExists()
        compose.onNodeWithText("Older").assertExists()
    }

    @Test fun moodsLeaveOnceThereIsEnoughHistory() {
        val five = (1..5).map { Song("s$it", "Song $it", "A", 100, null).toEntity() }
        compose.setContent { MusicTheme { HomeContent(five, emptySet(), { _, _, _ -> }, {}) } }
        val list = compose.onAllNodes(hasScrollToNodeAction()).onFirst()
        list.performScrollToNode(hasText("Mix from Song 1"))
        compose.onAllNodesWithText("Moods and genres").assertCountEquals(0)
        compose.onAllNodesWithText("Chill").assertCountEquals(0)
    }

    @Test fun moodsStayWhileThereIsLittleHistory() {
        val four = (1..4).map { Song("s$it", "Song $it", "A", 100, null).toEntity() }
        compose.setContent { MusicTheme { HomeContent(four, emptySet(), { _, _, _ -> }, {}) } }
        val list = compose.onAllNodes(hasScrollToNodeAction()).onFirst()
        list.performScrollToNode(hasText("Moods and genres"))
        list.performScrollToNode(hasText("Chill"))
    }

    private val list get() = compose.onAllNodes(hasScrollToNodeAction()).onFirst()
    private fun loadingNodes() = compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size
    private fun many(n: Int) = (1..n).map { Song("id$it", "Song $it", "Artist $it", 100, null).toEntity() }
    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    @Test fun shelfShapesHoldTheirPlacesWhileReadsArePendingAndTheRealShelvesReplaceThemInTheSameOrder() {
        // a window tall enough that every shelf is composed, so their positions can be compared
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        var loading by mutableStateOf(true)
        val lists = listOf(PlaylistWithCounts(1, "Mine", 3, 0, 1))
        compose.setContent { MusicTheme { HomeContent(if (loading) emptyList() else many(8), emptySet(), { _, _, _ -> }, {}, loading = loading, mostPlayed = if (loading) emptyList() else many(6), playlists = if (loading) emptyList() else lists) } }
        compose.mainClock.advanceTimeBy(300)
        val heads = listOf("Keep listening", "Your playlists", "Most played")
        assertTrue(loadingNodes() > 0)
        compose.onAllNodesWithText("Moods and genres").assertCountEquals(0)
        val shapeTops = heads.map { top(it) }
        assertEquals(shapeTops.sorted(), shapeTops)
        assertEquals(heads.size, shapeTops.distinct().size)
        loading = false
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        assertEquals(0, loadingNodes())
        val realTops = heads.map { top(it) }
        assertEquals(realTops.sorted(), realTops)
        assertEquals(heads.size, realTops.distinct().size)
    }

    @Test fun readsThatCameBackEmptyLeaveNoShelvesAndNoShapes() {
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { _, _, _ -> }, {}, loading = false) } }
        compose.mainClock.advanceTimeBy(300)
        for (h in listOf("Your playlists", "Most played", "Keep listening")) compose.onAllNodesWithText(h).assertCountEquals(0)
        assertEquals(0, loadingNodes())
    }

    @Test fun mostPlayedShowsShapesUntilReadAndLeavesNoGapWhenTooShort() {
        var read by mutableStateOf(false)
        compose.setContent { MusicTheme { HomeContent(many(8), emptySet(), { _, _, _ -> }, {}, mostPlayed = emptyList(), mostRead = read) } }
        compose.mainClock.advanceTimeBy(300)
        list.performScrollToNode(hasText("Most played"))
        compose.onNodeWithText("Most played").assertExists()
        read = true
        compose.waitForIdle()
        compose.onAllNodesWithText("Most played").assertCountEquals(0)
    }

    @Test fun aTimeMixPlaysItsSongsFromTheTop() {
        val songs = many(8)
        val mix = com.spotifry.music.data.TimeMix("Night", songs, 12)
        var played: Triple<List<Song>, Int, String>? = null
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { l, i, n -> played = Triple(l, i, n) }, {}, timeMixes = listOf(mix)) } }
        list.performScrollToNode(hasText("Your late nights"))
        compose.onNodeWithText("8 songs you play late at night").assertExists()
        compose.onNodeWithText("Your late nights").performClick()
        assertEquals(Triple(songs.map { it.toSong() }, 0, "Your late nights"), played)
    }

    private fun tiles(heard: Boolean, rotation: () -> Unit = {}, radio: () -> Unit = {}): @Composable () -> Unit = {
        TilePair(
            { m -> if (heard) HomeTile({}, "Your rotation", "675 min this week", rotation, m) },
            { m -> HomeTile({}, "Radio", "Live stations and nonstop music", radio, m) },
        )
    }

    @Test fun tilesOpenRotationAndRadio() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        var rotation = 0; var radio = 0
        compose.setContent { MusicTheme { HomeContent(history, emptySet(), { _, _, _ -> }, {}, listening = tiles(true, { rotation++ }, { radio++ })) } }
        compose.onNodeWithText("Your rotation").assertIsDisplayed()
        compose.onNodeWithText("Radio").assertIsDisplayed()
        compose.onNodeWithText("Your rotation").performClick()
        compose.onNodeWithText("Radio").performClick()
        assertEquals(1, rotation)
        assertEquals(1, radio)
    }

    @Test fun onlyRadioWithNothingHeard() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        compose.setContent { MusicTheme { HomeContent(emptyList(), emptySet(), { _, _, _ -> }, {}, listening = tiles(false)) } }
        compose.onAllNodesWithText("Your rotation").assertCountEquals(0)
        compose.onNodeWithText("Radio").assertIsDisplayed()
    }

    @Test fun sectionOrder() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        val songs = many(8)
        val lists = listOf(PlaylistWithCounts(1, "Mine", 3, 0, 1))
        val artists = ArtistsHome(listOf(com.spotifry.music.data.PickedArtist("Tulus", "url/t", null)), songs.map { it.toSong() })
        compose.setContent {
            MusicTheme {
                HomeContent(
                    songs, emptySet(), { _, _, _ -> }, {}, mostPlayed = many(6), playlists = lists, artists = artists,
                    timeMixes = listOf(com.spotifry.music.data.TimeMix("Night", songs, 12)), forYou = songs.take(3).map { it.toSong() },
                )
            }
        }
        compose.mainClock.advanceTimeBy(300)
        val heads = listOf("Keep listening", "Your playlists", "Your times of day", "For you", "Most played", "Your artists")
        val tops = heads.map { top(it) }
        assertEquals(tops.sorted(), tops)
        assertEquals(heads.size, tops.distinct().size)
    }

    @Test fun kickersShown() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        val lists = listOf(PlaylistWithCounts(1, "Mine", 3, 0, 1))
        compose.setContent { MusicTheme { HomeContent(many(8), emptySet(), { _, _, _ -> }, {}, mostPlayed = many(6), playlists = lists) } }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("Made by you").assertExists()
        compose.onNodeWithText("Played the most, all time").assertExists()
    }

    private fun mix(kind: String, songs: List<com.spotifry.music.data.db.SongEntity>) = com.spotifry.music.data.TimeMix(kind, songs, 12)

    @Test fun timeBannersPlay() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        val songs = many(8)
        var played: Triple<List<Song>, Int, String>? = null
        compose.setContent { MusicTheme { HomeContent(songs, emptySet(), { l, i, n -> played = Triple(l, i, n) }, {}, timeMixes = listOf(mix("Evening", songs), mix("Night", songs))) } }
        list.performScrollToNode(hasText("Your evenings"))
        compose.onNodeWithText("Your evenings").assertExists()
        compose.onNodeWithText("Your late nights").assertExists()
        compose.onNodeWithContentDescription("Play Your evenings").performClick()
        assertEquals(Triple(songs.map { it.toSong() }, 0, "Your evenings"), played)
    }

    @Test fun tintScrollsWithThePageNotJumpsAway() {
        assertEquals(30, tintOffset(0, 30, emptyMap()))
        assertEquals(56 + 80 + 10, tintOffset(2, 10, mapOf(0 to 56, 1 to 80)))
        assertEquals(4000, tintOffset(3, 0, mapOf(0 to 56)))
    }

    @Test fun eachTimeOfDayHasItsOwnLook() {
        assertEquals(listOf("Morning", "Afternoon", "Evening", "Night"), listOf("Morning", "Afternoon", "Evening", "Night").map { bannerLook(it) })
        assertEquals("Night", bannerLook("Whatever"))
    }

    @Test fun oneTimeMix() {
        val songs = many(8)
        compose.setContent { MusicTheme { HomeContent(songs, emptySet(), { _, _, _ -> }, {}, timeMixes = listOf(mix("Evening", songs))) } }
        list.performScrollToNode(hasText("Your evenings"))
        compose.onNodeWithText("Your evenings").assertExists()
        compose.onAllNodesWithText("Your late nights").assertCountEquals(0)
        compose.onNodeWithText("Your times of day").assertExists()
    }

    @Test fun noTimeMix() {
        compose.setContent { MusicTheme { HomeContent(many(8), emptySet(), { _, _, _ -> }, {}) } }
        compose.onAllNodesWithText("Your times of day").assertCountEquals(0)
    }

    private fun mostHome(n: Int, played: (Triple<List<Song>, Int, String>) -> Unit = {}, more: (Song) -> Unit = {}) {
        org.robolectric.RuntimeEnvironment.setQualifiers("w360dp-h4000dp")
        compose.setContent { MusicTheme { HomeContent(history, emptySet(), { l, i, s -> played(Triple(l, i, s)) }, more, mostPlayed = many(n)) } }
        compose.mainClock.advanceTimeBy(300)
    }

    @Test fun mostPlayedGrid() {
        var played: Triple<List<Song>, Int, String>? = null
        var more: Song? = null
        mostHome(10, { played = it }, { more = it })
        list.performScrollToNode(hasText("Song 7"))
        for (i in 1..10) compose.onNodeWithText("Song $i").assertExists()
        for (i in 1..10) compose.onAllNodesWithText("$i").assertCountEquals(0)
        compose.onNodeWithText("Song 7").performClick()
        assertEquals(Triple(many(10).map { it.toSong() }, 6, "Most played"), played)
        compose.onNodeWithText("Song 3").performTouchInput { longClick() }
        assertEquals("id3", more?.id)
    }

    @Test fun mostPlayedSeven() {
        mostHome(7)
        list.performScrollToNode(hasText("Song 7"))
        for (i in 1..7) compose.onNodeWithText("Song $i").assertExists()
    }

    @Test fun mostPlayedFour() {
        mostHome(4)
        compose.onAllNodesWithText("Most played").assertCountEquals(0)
    }
}
