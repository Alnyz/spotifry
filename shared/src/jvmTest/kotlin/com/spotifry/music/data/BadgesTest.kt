package com.spotifry.music.data

import com.spotifry.music.data.db.ListenRow
import com.spotifry.music.data.db.SongEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class BadgesTest {
    private val zone = ZoneOffset.UTC
    private val now = at(2027, 3, 11, 21, 44)
    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0) = LocalDateTime.of(y, m, d, h, min).toInstant(zone).toEpochMilli()
    private fun song(id: String, artist: String = "Artist $id") = SongEntity(id, "Song $id", artist, 200, null, null, null, null)
    private fun row(t: Long, id: String = "a", seconds: Int = 60, artist: String = "Artist $id") = ListenRow(t, id, seconds, false, song(id, artist))
    private fun badgesOf(vararg r: ListenRow) = badges(r.toList(), emptyList(), emptyList(), now, zone)
    private fun List<Badge>.of(id: BadgeId) = first { it.id == id }
    private fun full(t: Long, id: String, seconds: Int = 60, artist: String = "Artist $id", title: String = "Song $id", duration: Long = 200) =
        ListenRow(t, id, seconds, false, SongEntity(id, title, artist, duration, null, null, null, null))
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

    @Test fun twentyNineBadgesInOrderWithTiers() {
        val b = badgesOf()
        assertEquals(29, b.size)
        assertEquals(BadgeId.entries, b.map { it.id })
        assertEquals(Tier.RARE, BadgeId.MONTH.tier)
        assertEquals(Tier.RARE, BadgeId.PLAYS_1000.tier)
        assertEquals(7, BadgeId.entries.count { it.hidden })
        assertEquals(Tier.LEGENDARY, BadgeId.LEAP_DAY.tier)
        assertEquals("Be there when the day turns over.", b.of(BadgeId.TURN_OF_DAY).note)
    }

    @Test fun turnOfTheDayCrossesMidnightInZone() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        fun local(h: Int, m: Int) = LocalDateTime.of(2027, 3, 1, h, m).atZone(jakarta).toInstant().toEpochMilli()
        assertNotNull(badges(listOf(row(local(23, 58), seconds = 180)), emptyList(), emptyList(), now, jakarta).of(BadgeId.TURN_OF_DAY).earnedAt)
        assertNull(badges(listOf(row(local(23, 50), seconds = 60)), emptyList(), emptyList(), now, jakarta).of(BadgeId.TURN_OF_DAY).earnedAt)
        // the same instant is 16:58 in UTC: no midnight there
        assertNull(badges(listOf(row(local(23, 58), seconds = 180)), emptyList(), emptyList(), now, zone).of(BadgeId.TURN_OF_DAY).earnedAt)
    }

    @Test fun rightOnTheDayMatchesTheWeekdayWord() {
        assertNotNull(badgesOf(full(at(2027, 3, 5), "f", title = "Friday I'm in Love")).of(BadgeId.RIGHT_ON_DAY).earnedAt)
        assertNull(badgesOf(full(at(2027, 3, 4), "f", title = "Friday I'm in Love")).of(BadgeId.RIGHT_ON_DAY).earnedAt)
        assertNull(badgesOf(full(at(2027, 3, 5), "f", title = "Fridays")).of(BadgeId.RIGHT_ON_DAY).earnedAt)
    }

    @Test fun aToZNeedsEveryLetter() {
        val rows = ('A'..'Y').mapIndexed { i, c -> row(at(2027, 3, 1) + i, "s$c", artist = "${c}x") }
        val b = badgesOf(*rows.toTypedArray()).of(BadgeId.A_TO_Z)
        assertEquals(25, b.progress)
        assertNull(b.earnedAt)
        assertNotNull(badgesOf(*(rows + row(at(2027, 3, 2), "sZ", artist = "zed")).toTypedArray()).of(BadgeId.A_TO_Z).earnedAt)
    }

    @Test fun thatOneSongTenTimesInOneDay() {
        assertNotNull(badgesOf(*minutes(10, 0, 10).toTypedArray()).of(BadgeId.THAT_ONE_SONG).earnedAt)
        val split = minutes(10, 0, 5) + minutes(10, 0, 5, day = 2)
        assertNull(badgesOf(*split.toTypedArray()).of(BadgeId.THAT_ONE_SONG).earnedAt)
    }

    @Test fun patientEarNeedsTheEnd() {
        assertNotNull(badgesOf(full(at(2027, 3, 1), "l", seconds = 596, duration = 600)).of(BadgeId.PATIENT_EAR).earnedAt)
        assertNull(badgesOf(full(at(2027, 3, 1), "l", seconds = 590, duration = 600)).of(BadgeId.PATIENT_EAR).earnedAt)
        assertNull(badgesOf(full(at(2027, 3, 1), "l", seconds = 599, duration = 599)).of(BadgeId.PATIENT_EAR).earnedAt)
    }

    @Test fun comebackAfterThirtyDays() {
        assertNotNull(badgesOf(row(at(2027, 1, 1)), row(at(2027, 2, 1))).of(BadgeId.COMEBACK).earnedAt)
        assertNull(badgesOf(row(at(2027, 1, 1)), row(at(2027, 1, 31))).of(BadgeId.COMEBACK).earnedAt)
    }

    @Test fun leapDay() {
        assertEquals(at(2028, 2, 29), badgesOf(row(at(2028, 2, 29))).of(BadgeId.LEAP_DAY).earnedAt)
        assertNull(badgesOf(row(at(2027, 3, 1))).of(BadgeId.LEAP_DAY).earnedAt)
    }

    @Test fun firstOfTheYear() {
        assertNotNull(badgesOf(row(at(2028, 1, 1, 0, 4))).of(BadgeId.FIRST_OF_YEAR).earnedAt)
        assertNull(badgesOf(row(at(2028, 1, 1, 0, 6))).of(BadgeId.FIRST_OF_YEAR).earnedAt)
        assertEquals("Next chance 1 Jan, in 16 days", badges(emptyList(), emptyList(), emptyList(), at(2026, 12, 16), zone).of(BadgeId.FIRST_OF_YEAR).note)
        assertEquals("Next chance 1 Jan, tomorrow", badges(emptyList(), emptyList(), emptyList(), at(2026, 12, 31), zone).of(BadgeId.FIRST_OF_YEAR).note)
    }

    @Test fun completionistNeedsTheOther28() {
        val rows = ArrayList<ListenRow>()
        rows += row(at(2027, 10, 1))
        val start = LocalDate.of(2027, 12, 1)
        for (d in 0 until 400) for (j in 0 until 25) {
            val date = start.plusDays(d.toLong())
            val t = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, j % 24, if (j == 24) 30 else 0).toInstant(zone).toEpochMilli()
            val k = d * 25 + j
            val artist = if (j == 1) "Loyal" else "${'A' + k % 26}rtist$k"
            rows += row(t, if (j == 0 && d < 200) "rep" else "s$k", artist = artist)
        }
        rows += minutes(12, 5, 10, day = 1).map { it.copy(startedAt = it.startedAt + 300L * 24 * 3600 * 1000) }
        rows += (0 until 8).map { row(at(2028, 3, 3, it, 10), "long$it", seconds = 3600) }
        rows += row(at(2028, 3, 4, 23, 58), "midnight", seconds = 180)
        rows += full(at(2028, 3, 3, 12, 10), "fri", title = "Friday")
        rows += full(at(2028, 3, 3, 12, 20), "slow", seconds = 600, duration = 600)
        val saved = (1L..100L).toList(); val lists = (1L..5L).toList()
        val all = badges(rows, saved, lists, at(2029, 1, 10), zone)
        val others = all.filter { it.id != BadgeId.COMPLETIONIST }
        assertEquals(emptyList<BadgeId>(), others.filter { it.earnedAt == null }.map { it.id })
        assertEquals(others.maxOf { it.earnedAt!! }, all.of(BadgeId.COMPLETIONIST).earnedAt)
        val missing = badges(rows, saved.take(99), lists, at(2029, 1, 10), zone).of(BadgeId.COMPLETIONIST)
        assertNull(missing.earnedAt)
        assertEquals(27, missing.progress)
    }

    @Test fun missingSongRowIsSkipped() {
        val b = badgesOf(ListenRow(at(2028, 2, 29), "gone", 60, false, null))
        assertNotNull(b.of(BadgeId.LEAP_DAY).earnedAt)
        assertNotNull(b.of(BadgeId.FIRST_NOTE).earnedAt)
        assertEquals(0, b.of(BadgeId.EXPLORER).progress)
        assertEquals(0, b.of(BadgeId.A_TO_Z).progress)
    }
}
