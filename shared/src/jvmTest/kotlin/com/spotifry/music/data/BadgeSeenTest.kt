package com.spotifry.music.data

import com.spotifry.music.data.BadgeId.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeSeenTest {
    @Test fun firstRunSeesOldBadgesSilently() {
        val n = badgeNews(listOf(FIRST_NOTE, WEEK, LOYAL_FAN, WORLD_TOUR), null)
        assertEquals(emptyList<BadgeId>(), n.shows)
        assertEquals(listOf(WORLD_TOUR, LOYAL_FAN), n.summary)
        assertEquals(setOf("FIRST_NOTE", "WEEK", "LOYAL_FAN", "WORLD_TOUR"), n.seen)
    }

    @Test fun firstRunWithOneNewBadgeIsAFullShow() {
        val n = badgeNews(listOf(FIRST_NOTE, LOYAL_FAN), null)
        assertEquals(listOf(LOYAL_FAN), n.shows)
        assertEquals(emptyList<BadgeId>(), n.summary)
    }

    @Test fun afterRestoreEverythingEarnedIsSeen() {
        val n = badgeNews(listOf(FIRST_NOTE, LOYAL_FAN, LEAP_DAY), BadgeSeen.ALL)
        assertEquals(emptyList<BadgeId>(), n.shows)
        assertEquals(emptyList<BadgeId>(), n.summary)
        assertEquals(setOf("FIRST_NOTE", "LOYAL_FAN", "LEAP_DAY"), n.seen)
        assertEquals(listOf(WEEK), badgeNews(listOf(FIRST_NOTE, WEEK), n.seen.joinToString(",")).shows)
    }

    @Test fun newBadgesRarestFirst() {
        val n = badgeNews(listOf(FIRST_NOTE, LOYAL_FAN, HEAVY_ROTATION, LEAP_DAY), "FIRST_NOTE")
        assertEquals(listOf(LEAP_DAY, HEAVY_ROTATION, LOYAL_FAN), n.shows)
    }

    @Test fun markSeenBeforeShowing() {
        val n = badgeNews(listOf(FIRST_NOTE, WEEK, COMEBACK), "FIRST_NOTE")
        assertTrue(n.shows.all { it.name in n.seen })
        assertEquals(emptyList<BadgeId>(), badgeNews(listOf(FIRST_NOTE, WEEK, COMEBACK), n.seen.joinToString(",")).shows)
    }

    @Test fun laterShowsStayUnseenUntilTheyStart() {
        val (now, items) = badgeNews(listOf(FIRST_NOTE, WEEK, COMEBACK), "FIRST_NOTE").plan("FIRST_NOTE", emptySet())
        assertEquals("FIRST_NOTE", now)
        assertEquals(listOf(listOf(COMEBACK), listOf(WEEK)), items.map { it.ids })
        // the first show starting stores itself, not the one still waiting
        val afterFirst = seenWith(now, items[0].seenAtStart)
        assertEquals("COMEBACK,FIRST_NOTE", afterFirst)
        // lost before the second played: it is news again next time
        assertEquals(listOf(WEEK), badgeNews(listOf(FIRST_NOTE, WEEK, COMEBACK), afterFirst).shows)
    }

    @Test fun waitingBadgesAreNotQueuedTwice() {
        val (_, items) = badgeNews(listOf(FIRST_NOTE, WEEK, COMEBACK), "FIRST_NOTE").plan("FIRST_NOTE", setOf(WEEK))
        assertEquals(listOf(listOf(COMEBACK)), items.map { it.ids })
    }

    @Test fun firstRunSummaryStoresOldBadgesWhenItStarts() {
        val earned = listOf(FIRST_NOTE, WEEK, LOYAL_FAN, WORLD_TOUR)
        val (now, items) = badgeNews(earned, null).plan(null, emptySet())
        assertEquals(null, now)
        val after = seenWith(null, items.single().seenAtStart)
        assertEquals(emptyList<BadgeId>(), badgeNews(earned, after).shows)
        // first run with nothing new: everything is stored at once, quietly
        val (quiet, none) = badgeNews(listOf(FIRST_NOTE), null).plan(null, emptySet())
        assertEquals("FIRST_NOTE", quiet)
        assertTrue(none.isEmpty())
    }
}
