package com.spotifry.music.data.spotifried

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryRulesTest {
    private fun type(s: SpotifriedStats) = listenerType(s)

    @Test fun nightReplayer() = assertEquals(ListenerType.NIGHT_REPLAYER, type(stats(nightShare = 0.34f, replayedSongs = 5)))
    @Test fun nightListenerWithFewReplaysIsNotOne() = assertEquals(ListenerType.REGULAR, type(stats(nightShare = 0.5f, replayedSongs = 4)))
    @Test fun timeTraveller() = assertEquals(ListenerType.TIME_TRAVELLER, type(stats(age = ageStats(typicalYear = 2001))))
    @Test fun twentyFourYearsIsNotEnough() = assertEquals(ListenerType.REGULAR, type(stats(age = ageStats(typicalYear = 2002))))
    @Test fun streakKeeper() = assertEquals(ListenerType.STREAK_KEEPER, type(stats(longestStreak = 30)))
    @Test fun explorer() = assertEquals(ListenerType.EXPLORER, type(stats(songs = 10, newSongs = 6)))
    @Test fun halfNewIsNotAnExplorer() = assertEquals(ListenerType.REGULAR, type(stats(songs = 10, newSongs = 5)))
    @Test fun explorerIsSkippedWhenTheLogStartsInsideThePeriod() =
        assertEquals(ListenerType.REGULAR, type(stats(songs = 10, newSongs = 10, firstListenEver = java.time.LocalDate.of(2026, 3, 1))))
    @Test fun explorerIsSkippedWithoutAnyListens() = assertEquals(ListenerType.REGULAR, type(stats(songs = 10, newSongs = 10, firstListenEver = null)))
    @Test fun explorerNeeds30DaysOfHistoryBeforeThePeriod() {
        val from = stats().period.from
        assertEquals(ListenerType.EXPLORER, type(stats(songs = 10, newSongs = 10, firstListenEver = from.minusDays(30))))
        assertEquals(ListenerType.REGULAR, type(stats(songs = 10, newSongs = 10, firstListenEver = from.minusDays(29))))
    }
    @Test fun loyalist() = assertEquals(ListenerType.LOYALIST, type(stats(topArtist = ArtistShare("A", 0.34f))))
    @Test fun marathoner() = assertEquals(ListenerType.MARATHONER, type(stats(daySeconds = listOf(0, 8 * 3600L + 1))))
    @Test fun earlyBird() = assertEquals(ListenerType.EARLY_BIRD, type(stats(earlyShare = 0.51f)))
    @Test fun regular() = assertEquals(ListenerType.REGULAR, type(stats()))

    @Test fun earlierRuleWinsWhenTwoMatch() =
        assertEquals(ListenerType.NIGHT_REPLAYER, type(stats(nightShare = 0.4f, replayedSongs = 9, songs = 10, newSongs = 9)))

    @Test fun regularIsNamedByTheUsualTimeOfDay() {
        val hours = List(24) { if (it == 20) 100L else 1L }
        assertEquals("The Evening Regular", typeTitle(stats(hours = hours)))
        assertEquals("The Explorer", typeTitle(stats(songs = 10, newSongs = 6, hours = hours)))
    }

    private fun obs(plays: Int) = ObsessionDay(song("a"), java.time.LocalDate.of(2026, 3, 1), plays, emptyList())
    private fun month(m: Int) = MonthTop(java.time.YearMonth.of(2026, m), song("a"), 1)
    private val threeMonths = listOf(month(1), month(2), month(3))
    private val rich = stats(
        plays = 500, songs = 100, obsession = obs(9), months = threeMonths, topSong = com.spotifry.music.data.TopSong(song("a"), 4000, 20),
        age = ageStats(songsWithYear = 30, songsTotal = 40),
    )

    @Test fun regularTitleFollowsTheBusiestHour() {
        fun busiest(h: Int) = stats(hours = List(24) { if (it == h) 100L else 1L })
        assertEquals("The Morning Regular", typeTitle(busiest(11)))
        assertEquals("The Afternoon Regular", typeTitle(busiest(15)))
        assertEquals("The Afternoon Regular", typeTitle(busiest(12)))
        assertEquals("The Evening Regular", typeTitle(busiest(18)))
    }

    @Test fun newInstallShowsNothing() {
        assertEquals(emptyList<CardId>(), shownCards(stats()))
        assertEquals(10, morePlaysNeeded(stats()))
    }

    @Test fun morePlaysNeededIsAtLeastOne() {
        assertEquals(3, morePlaysNeeded(stats(plays = 7)))
        assertEquals(1, morePlaysNeeded(stats(plays = 50)))
    }

    @Test fun richHistoryShowsAllEightInStoryOrder() = assertEquals(
        listOf(CardId.INTRO, CardId.TOP_SONG, CardId.DAY, CardId.HOURS, CardId.SUN, CardId.MONTHS, CardId.AGE, CardId.TYPE), shownCards(rich),
    )

    @Test fun lowHistoryShowsNoneNotThree() =
        assertEquals(emptyList<CardId>(), shownCards(stats(plays = 5)))

    @Test fun dayCardNeedsEightPlaysInOneDay() {
        assertFalse(CardId.DAY in shownCards(rich.copy(obsession = obs(7))))
        assertTrue(CardId.DAY in shownCards(rich.copy(obsession = obs(8))))
        assertFalse(CardId.DAY in shownCards(rich.copy(obsession = null)))
    }

    @Test fun monthsNeedThreeMonths() {
        assertFalse(CardId.MONTHS in shownCards(rich.copy(months = threeMonths.take(2))))
        assertTrue(CardId.MONTHS in shownCards(rich))
    }

    @Test fun topSongAndHoursNeedTenPlays() {
        val nine = shownCards(rich.copy(plays = 9))
        assertFalse(CardId.TOP_SONG in nine); assertFalse(CardId.HOURS in nine)
        assertTrue(CardId.TOP_SONG in shownCards(rich.copy(plays = 10)))
    }

    @Test fun topSongNeedsASong() = assertFalse(CardId.TOP_SONG in shownCards(rich.copy(topSong = null)))

    private fun ageShown(w: Int, total: Int, unchecked: Int) =
        CardId.AGE in shownCards(rich.copy(age = ageStats(songsWithYear = w, songsTotal = total, unchecked = unchecked)))

    @Test fun ageCardShownWhileYearsAreStillBeingFound() = assertTrue(ageShown(5, 25, 20))
    @Test fun ageCardHiddenWhenLookupFinishedWithTooFewYears() = assertFalse(ageShown(5, 25, 0))
    @Test fun ageCardHiddenWhenTooFewSongsEvenIfUnchecked() = assertFalse(ageShown(0, 10, 10))
    @Test fun ageCardShownWithTwentyYears() = assertTrue(ageShown(20, 20, 0))

    @Test fun theRecapCardShowsOnceFromTheFirstOfDecember() {
        val dec1 = java.time.LocalDate.of(2026, 12, 1)
        assertEquals(false, recapCardDue(java.time.LocalDate.of(2026, 11, 30), 0, true))
        assertEquals(true, recapCardDue(dec1, 0, true))
        assertEquals(true, recapCardDue(java.time.LocalDate.of(2026, 12, 31), 2025, true))
        // shown this year already, or nothing to show
        assertEquals(false, recapCardDue(dec1, 2026, true))
        assertEquals(false, recapCardDue(dec1, 0, false))
        // January belongs to the new year, whose story isn't ready yet
        assertEquals(false, recapCardDue(java.time.LocalDate.of(2027, 1, 2), 2026, true))
    }

    @Test fun theYearButtonStaysUntilTheEndOfJanuary() {
        assertEquals(2026, recapButtonYear(java.time.LocalDate.of(2026, 12, 3), 2026))
        assertEquals(2026, recapButtonYear(java.time.LocalDate.of(2027, 1, 31), 2026))
        assertEquals(null, recapButtonYear(java.time.LocalDate.of(2027, 2, 1), 2026))
        // never before the card was shown
        assertEquals(null, recapButtonYear(java.time.LocalDate.of(2026, 12, 3), 2025))
        assertEquals(null, recapButtonYear(java.time.LocalDate.of(2026, 12, 3), 0))
    }

    @Test fun dayTimesInWords() {
        assertEquals("just after 7 a.m.", timePhrase(7.1f))
        assertEquals("just before noon", timePhrase(11.95f))
        assertEquals("just before midnight", timePhrase(23.97f))
        assertEquals("just after midnight", timePhrase(.05f))
        assertEquals("around 3:30 p.m.", timePhrase(15.4f))
        assertEquals("around half past noon", timePhrase(12.5f))
        assertEquals("Just once, around 9:30 a.m.", daySpan(listOf(9.5f)))
        assertEquals("First around 3:30 p.m., last just before midnight.", daySpan(listOf(23.97f, 15.4f, 18f)))
        assertEquals("All of them, just after 8 p.m.", daySpan(listOf(20.05f, 20.1f)))
        assertEquals("", daySpan(emptyList()))
    }
}
