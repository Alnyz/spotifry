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
}
