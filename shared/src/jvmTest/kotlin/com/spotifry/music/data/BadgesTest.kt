package com.spotifry.music.data

import com.spotifry.music.data.db.ListenRow
import com.spotifry.music.data.db.SongEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class BadgesTest {
    private val zone = ZoneOffset.UTC
    private val now = at(2027, 3, 11, 21, 44)
    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0) = LocalDateTime.of(y, m, d, h, min).toInstant(zone).toEpochMilli()
    private fun song(id: String, artist: String = "Artist $id") = SongEntity(id, "Song $id", artist, 200, null, null, null, null)
    private fun row(t: Long, id: String = "a", seconds: Int = 60, artist: String = "Artist $id") = ListenRow(t, id, seconds, false, song(id, artist))
    private fun badgesOf(vararg r: ListenRow) = badges(r.toList(), emptyList(), emptyList(), now, zone)
    private fun List<Badge>.of(id: BadgeId) = first { it.id == id }
    private fun minutes(h: Int, min: Int, count: Int, day: Int = 1) = List(count) { row(at(2027, 3, day, h, min) + it) }

    @Test fun emptyLogEarnsNothing() {
        val b = badges(emptyList(), emptyList(), emptyList(), now, zone)
        assertEquals(BadgeId.entries, b.map { it.id })
        assertEquals(true, b.all { it.earnedAt == null })
        assertEquals("0 of 1", b.of(BadgeId.FIRST_NOTE).note)
        assertEquals("best ${longDuration(0)}", b.of(BadgeId.LONG_DAY).note)
        assertEquals("0 of 1,000", b.of(BadgeId.PLAYS_1000).note)
    }

    @Test fun shortListensDoNotCount() {
        assertNull(badgesOf(row(at(2027, 3, 1), seconds = 29)).of(BadgeId.FIRST_NOTE).earnedAt)
        val b = badgesOf(row(at(2027, 3, 1), seconds = 30)).of(BadgeId.FIRST_NOTE)
        assertEquals(at(2027, 3, 1), b.earnedAt)
        assertEquals("a", b.song?.id)
    }

    @Test fun nightOwlCrossesMidnight() {
        val late = minutes(23, 30, 50); val after = minutes(2, 0, 50, day = 2)
        val b = badgesOf(*(late + after + minutes(5, 0, 10)).toTypedArray()).of(BadgeId.NIGHT_OWL)
        assertEquals(after.last().startedAt, b.earnedAt)
        assertEquals(100, b.progress)
        assertNull(badgesOf(*(late + minutes(5, 0, 60)).toTypedArray()).of(BadgeId.NIGHT_OWL).earnedAt)
    }

    @Test fun earlyBirdWindow() {
        val b = badgesOf(row(at(2027, 3, 1, 5, 0)), row(at(2027, 3, 1, 7, 59)), row(at(2027, 3, 1, 8, 0))).of(BadgeId.EARLY_BIRD)
        assertEquals("2 of 100", b.note)
    }

    @Test fun weekRun() {
        val week = badgesOf(*(1..7).map { row(at(2027, 3, it)) }.toTypedArray())
        assertEquals(at(2027, 3, 7), week.of(BadgeId.WEEK).earnedAt)
        assertNull(week.of(BadgeId.MONTH).earnedAt)
        val gap = badgesOf(*listOf(1, 2, 3, 5, 6, 7).map { row(at(2027, 3, it)) }.toTypedArray())
        assertNull(gap.of(BadgeId.WEEK).earnedAt)
        assertEquals("3 of 7 days", gap.of(BadgeId.WEEK).note)
    }

    @Test fun onRepeatNamesTheSong() {
        val b = badgesOf(*minutes(10, 0, 50).toTypedArray()).of(BadgeId.ON_REPEAT)
        assertEquals("a", b.song?.id)
        assertEquals(minutes(10, 0, 50).last().startedAt, b.earnedAt)
    }

    @Test fun longDaySumsOneDay() {
        assertEquals(true, badgesOf(*(0 until 8).map { row(at(2027, 3, 1, it), seconds = 3600) }.toTypedArray()).of(BadgeId.LONG_DAY).earnedAt != null)
        val b = badgesOf(*(0 until 8).map { row(at(2027, 3, 1 + it / 4, it), seconds = 3600) }.toTypedArray()).of(BadgeId.LONG_DAY)
        assertNull(b.earnedAt)
        assertEquals("best 4 h 0 min", b.note)
    }

    @Test fun freshEarsPerMonth() {
        fun songs(m: Int, from: Int, n: Int) = (0 until n).map { row(at(2027, m, 1, 10) + it, "s${from + it}") }
        assertEquals(true, badgesOf(*songs(3, 0, 50).toTypedArray()).of(BadgeId.FRESH_EARS).earnedAt != null)
        val split = badgesOf(*(songs(3, 0, 30) + songs(4, 30, 30)).toTypedArray())
        assertNull(split.of(BadgeId.FRESH_EARS).earnedAt)
        assertEquals("30 this month", badgesOf(*(songs(3, 0, 30)).toTypedArray()).of(BadgeId.FRESH_EARS).note)
    }

    @Test fun explorerCountsCleanArtists() {
        val b = badgesOf(row(at(2027, 3, 1), "a", artist = "X - Topic"), row(at(2027, 3, 1, 13), "b", artist = "X")).of(BadgeId.EXPLORER)
        assertEquals("1 of 100", b.note)
    }

    @Test fun collectorAndPlaylistDates() {
        val b = badges(emptyList(), (1L..100L).map { it * 10 }.reversed(), (1L..5L).map { it * 7 }, now, zone)
        assertEquals(1000L, b.of(BadgeId.COLLECTOR).earnedAt)
        assertEquals(35L, b.of(BadgeId.PLAYLIST_MAKER).earnedAt)
    }
}
