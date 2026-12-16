package com.spotifry.music.data

import com.spotifry.music.data.db.ListenRow
import com.spotifry.music.data.db.SongEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale

enum class Tier(val label: String) { COMMON("Common"), RARE("Rare"), LEGENDARY("Legendary") }

/** [art] is the drawable's name after `badge_`; [goal] counts plays, days, artists..., or seconds for [LONG_DAY]. A [riddle] makes the badge hidden. */
enum class BadgeId(val art: String, val title: String, val how: String, val goal: Int, val tier: Tier = Tier.COMMON, val riddle: String? = null) {
    FIRST_NOTE("first_note", "First note", "Play your first song.", 1),
    WEEK("week_in_a_row", "Week in a row", "Play music 7 days in a row.", 7),
    MONTH("month_in_a_row", "Month in a row", "Play music 30 days in a row.", 30, Tier.RARE),
    NIGHT_OWL("night_owl", "Night owl", "Play 100 songs between 10 p.m. and 5 a.m.", 100),
    EARLY_BIRD("early_bird", "Early bird", "Play 100 songs between 5 and 8 a.m.", 100),
    PLAYS_1000("1000_plays", "1,000 plays", "Play 1,000 songs.", 1000, Tier.RARE),
    ON_REPEAT("on_repeat", "On repeat", "Play one song 50 times.", 50),
    LONG_DAY("long_day", "Long day", "Listen for 8 hours in one day.", 28800),
    EXPLORER("explorer", "Explorer", "Hear 100 different artists.", 100),
    FRESH_EARS("fresh_ears", "Fresh ears", "Hear 50 songs new to you in one month.", 50),
    COLLECTOR("collector", "Collector", "Save 100 songs to your phone.", 100),
    PLAYLIST_MAKER("playlist_maker", "Playlist maker", "Make 5 playlists.", 5),
    LOYAL_FAN("loyal_fan", "Loyal fan", "Play one artist 200 times.", 200),
    WEEKEND_MOOD("weekend_mood", "Weekend mood", "Play music on 10 weekends.", 10),
    PLAYS_10000("10000_plays", "10,000 plays", "Play 10,000 songs.", 10000, Tier.RARE),
    HUNDRED_DAYS("hundred_days", "Hundred days", "Play music 100 days in a row.", 100, Tier.RARE),
    WORLD_TOUR("world_tour", "World tour", "Hear 1,000 different artists.", 1000, Tier.RARE),
    HEAVY_ROTATION("heavy_rotation", "Heavy rotation", "Play one song 200 times.", 200, Tier.RARE),
    YEAR("year_in_a_row", "Year in a row", "Play music 365 days in a row.", 365, Tier.LEGENDARY),
    FIRST_OF_YEAR("first_of_the_year", "First of the year", "Start a song in the first 5 minutes of 1 January.", 1, Tier.LEGENDARY),
    ONE_YEAR("one_year_together", "One year together", "Still listening a year after your first song.", 365, Tier.LEGENDARY),
    COMPLETIONIST("completionist", "Completionist", "Earn every other badge.", 28, Tier.LEGENDARY),
    TURN_OF_DAY("turn_of_the_day", "Turn of the day", "A song playing as the clock passes midnight.", 1, Tier.RARE, "Be there when the day turns over."),
    RIGHT_ON_DAY("right_on_the_day", "Right on the day", "Play a song with today's weekday in its title.", 1, Tier.RARE, "Some songs know what day it is."),
    A_TO_Z("a_to_z", "A to Z", "Hear artists starting with every letter, A to Z.", 26, Tier.RARE, "From A all the way to Z."),
    THAT_ONE_SONG("that_one_song", "That one song", "Play the same song 10 times in one day.", 10, Tier.RARE, "Some days only one song makes sense."),
    PATIENT_EAR("patient_ear", "Patient ear", "Hear a song over 10 minutes to the end.", 1, Tier.RARE, "Patience, all the way through."),
    COMEBACK("comeback", "Comeback", "Play again after 30 days without music.", 1, Tier.RARE, "Every story has a comeback."),
    LEAP_DAY("leap_day", "Leap day", "Play music on 29 February.", 1, Tier.LEGENDARY, "Come back on a day that isn't always there.");

    val hidden get() = riddle != null
}

/** [earnedAt] is null until the goal is reached; [note] is the "Not yet" line under the bar; [song] is set for First note and On repeat. */
data class Badge(val id: BadgeId, val earnedAt: Long?, val progress: Int, val note: String, val song: SongEntity? = null)

private val WEEKDAY_WORD = DayOfWeek.entries.associateWith { Regex("\\b${it.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)}\\b", RegexOption.IGNORE_CASE) }

private fun num(n: Int) = String.format(Locale.US, "%,d", n)

/** Every badge in [BadgeId] order. Only plays of 30 seconds or more count, as in [listeningStats]. */
fun badges(
    rows: List<ListenRow>, savedAt: List<Long>, playlistsCreatedAt: List<Long>,
    now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault(),
): List<Badge> {
    val plays = rows.filter { it.secondsHeard >= LISTEN_SEC }.sortedBy { it.startedAt }
    val earned = HashMap<BadgeId, Long>()
    fun reach(id: BadgeId, value: Int, at: Long) { if (value >= id.goal && id !in earned) earned[id] = at }

    var night = 0; var early = 0
    var run = 0; var longest = 0; var lastDay: LocalDate? = null
    val perSong = HashMap<String, Int>(); val songOf = HashMap<String, SongEntity>()
    var top = 0; var topId: String? = null
    val artists = HashSet<String>()
    val daySeconds = HashMap<LocalDate, Int>(); var bestDay = 0
    val newByMonth = HashMap<YearMonth, Int>()
    val thisMonth = YearMonth.from(Instant.ofEpochMilli(now).atZone(zone))
    val perArtist = HashMap<String, Int>(); var topArtist = 0
    val weekends = HashSet<Pair<Int, Int>>()
    val letters = HashSet<Char>()
    val perDaySong = HashMap<Pair<LocalDate, String>, Int>(); var bestDaySong = 0
    val firstAt = plays.firstOrNull()?.startedAt
    val yearMs = 365L * 24 * 3600 * 1000

    plays.forEachIndexed { i, r ->
        val t = Instant.ofEpochMilli(r.startedAt).atZone(zone)
        val day = t.toLocalDate()
        reach(BadgeId.FIRST_NOTE, i + 1, r.startedAt)
        reach(BadgeId.PLAYS_1000, i + 1, r.startedAt)
        if (t.hour >= 22 || t.hour <= 4) night++
        if (t.hour in 5..7) early++
        reach(BadgeId.NIGHT_OWL, night, r.startedAt)
        reach(BadgeId.EARLY_BIRD, early, r.startedAt)

        if (day != lastDay) {
            lastDay?.let { if (ChronoUnit.DAYS.between(it, day) >= 31) reach(BadgeId.COMEBACK, 1, r.startedAt) }
            run = if (lastDay == day.minusDays(1)) run + 1 else 1; lastDay = day
        }
        longest = maxOf(longest, run)
        for (id in listOf(BadgeId.WEEK, BadgeId.MONTH, BadgeId.HUNDRED_DAYS, BadgeId.YEAR)) reach(id, longest, r.startedAt)
        reach(BadgeId.PLAYS_10000, i + 1, r.startedAt)
        if (t.dayOfWeek == DayOfWeek.SATURDAY || t.dayOfWeek == DayOfWeek.SUNDAY) weekends += day.get(IsoFields.WEEK_BASED_YEAR) to day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        reach(BadgeId.WEEKEND_MOOD, weekends.size, r.startedAt)
        if (day.monthValue == 2 && day.dayOfMonth == 29) reach(BadgeId.LEAP_DAY, 1, r.startedAt)
        if (day.monthValue == 1 && day.dayOfMonth == 1 && t.hour == 0 && t.minute < 5) reach(BadgeId.FIRST_OF_YEAR, 1, r.startedAt)
        if (Instant.ofEpochMilli(r.startedAt + r.secondsHeard * 1000L).atZone(zone).toLocalDate() > day) reach(BadgeId.TURN_OF_DAY, 1, r.startedAt)
        if (firstAt != null && r.startedAt - firstAt >= yearMs) reach(BadgeId.ONE_YEAR, BadgeId.ONE_YEAR.goal, r.startedAt)
        val ds = (perDaySong[day to r.songId] ?: 0) + 1
        perDaySong[day to r.songId] = ds
        bestDaySong = maxOf(bestDaySong, ds)
        reach(BadgeId.THAT_ONE_SONG, bestDaySong, r.startedAt)
        r.song?.let { song ->
            if (WEEKDAY_WORD.getValue(t.dayOfWeek).containsMatchIn(song.title)) reach(BadgeId.RIGHT_ON_DAY, 1, r.startedAt)
            if (song.durationSec >= 600 && r.secondsHeard >= song.durationSec - 5) reach(BadgeId.PATIENT_EAR, 1, r.startedAt)
        }

        val n = (perSong[r.songId] ?: 0) + 1
        perSong[r.songId] = n
        r.song?.let { songOf[r.songId] = it }
        if (n == 1) YearMonth.from(t).let { m -> newByMonth[m] = (newByMonth[m] ?: 0) + 1; reach(BadgeId.FRESH_EARS, newByMonth[m]!!, r.startedAt) }
        if (n > top) { top = n; topId = r.songId }
        reach(BadgeId.ON_REPEAT, top, r.startedAt)
        reach(BadgeId.HEAVY_ROTATION, top, r.startedAt)

        r.song?.artist?.let(::cleanArtist)?.takeIf { it.isNotBlank() }?.let { a ->
            artists += a
            val c = (perArtist[a] ?: 0) + 1
            perArtist[a] = c
            topArtist = maxOf(topArtist, c)
            a.first().uppercaseChar().takeIf { it in 'A'..'Z' }?.let { letters += it }
        }
        reach(BadgeId.EXPLORER, artists.size, r.startedAt)
        reach(BadgeId.WORLD_TOUR, artists.size, r.startedAt)
        reach(BadgeId.LOYAL_FAN, topArtist, r.startedAt)
        reach(BadgeId.A_TO_Z, letters.size, r.startedAt)

        val s = (daySeconds[day] ?: 0) + r.secondsHeard
        daySeconds[day] = s
        bestDay = maxOf(bestDay, s)
        reach(BadgeId.LONG_DAY, bestDay, r.startedAt)
    }
    savedAt.sorted().getOrNull(BadgeId.COLLECTOR.goal - 1)?.let { earned[BadgeId.COLLECTOR] = it }
    playlistsCreatedAt.sorted().getOrNull(BadgeId.PLAYLIST_MAKER.goal - 1)?.let { earned[BadgeId.PLAYLIST_MAKER] = it }
    val others = BadgeId.entries - BadgeId.COMPLETIONIST
    val othersEarned = others.count { it in earned }
    if (othersEarned == others.size) earned[BadgeId.COMPLETIONIST] = others.maxOf { earned[it]!! }
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    fun value(id: BadgeId) = when (id) {
        BadgeId.FIRST_NOTE -> plays.size
        BadgeId.WEEK, BadgeId.MONTH, BadgeId.HUNDRED_DAYS, BadgeId.YEAR -> longest
        BadgeId.PLAYS_10000 -> plays.size
        BadgeId.HEAVY_ROTATION -> top
        BadgeId.WORLD_TOUR -> artists.size
        BadgeId.LOYAL_FAN -> topArtist
        BadgeId.WEEKEND_MOOD -> weekends.size
        BadgeId.A_TO_Z -> letters.size
        BadgeId.THAT_ONE_SONG -> bestDaySong
        BadgeId.ONE_YEAR -> firstAt?.let { ((now - it) / (24 * 3600 * 1000)).toInt() } ?: 0
        BadgeId.COMPLETIONIST -> othersEarned
        BadgeId.FIRST_OF_YEAR, BadgeId.TURN_OF_DAY, BadgeId.RIGHT_ON_DAY, BadgeId.PATIENT_EAR, BadgeId.COMEBACK, BadgeId.LEAP_DAY -> if (id in earned) 1 else 0
        BadgeId.NIGHT_OWL -> night
        BadgeId.EARLY_BIRD -> early
        BadgeId.PLAYS_1000 -> plays.size
        BadgeId.ON_REPEAT -> top
        BadgeId.LONG_DAY -> bestDay
        BadgeId.EXPLORER -> artists.size
        BadgeId.FRESH_EARS -> newByMonth[thisMonth] ?: 0
        BadgeId.COLLECTOR -> savedAt.size
        BadgeId.PLAYLIST_MAKER -> playlistsCreatedAt.size
    }
    return BadgeId.entries.map { id ->
        val v = value(id)
        val note = when {
            id.riddle != null -> id.riddle
            id == BadgeId.FIRST_OF_YEAR -> ChronoUnit.DAYS.between(today, LocalDate.of(today.year + 1, 1, 1)).let { "Next chance 1 Jan, ${if (it == 1L) "tomorrow" else "in $it days"}" }
            else -> when (id) {
            BadgeId.WEEK, BadgeId.MONTH, BadgeId.HUNDRED_DAYS, BadgeId.YEAR, BadgeId.ONE_YEAR -> "$v of ${id.goal} days"
            BadgeId.LONG_DAY -> "best ${longDuration(v / 60)}"
            BadgeId.FRESH_EARS -> "$v this month"
            else -> "${num(v)} of ${num(id.goal)}"
            }
        }
        val song = when (id) { BadgeId.FIRST_NOTE -> plays.firstOrNull()?.song; BadgeId.ON_REPEAT -> topId?.let(songOf::get); else -> null }
        Badge(id, earned[id], minOf(v, id.goal), note, song)
    }
}
