package com.spotifry.music.data

import com.spotifry.music.data.db.ListenRow
import com.spotifry.music.data.db.SongEntity
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/** [art] is the drawable's name after `badge_`; [goal] counts plays, days, artists..., or seconds for [LONG_DAY]. */
enum class BadgeId(val art: String, val title: String, val how: String, val goal: Int) {
    FIRST_NOTE("first_note", "First note", "Play your first song.", 1),
    WEEK("week_in_a_row", "Week in a row", "Play music 7 days in a row.", 7),
    MONTH("month_in_a_row", "Month in a row", "Play music 30 days in a row.", 30),
    NIGHT_OWL("night_owl", "Night owl", "Play 100 songs between 10 p.m. and 5 a.m.", 100),
    EARLY_BIRD("early_bird", "Early bird", "Play 100 songs between 5 and 8 a.m.", 100),
    PLAYS_1000("1000_plays", "1,000 plays", "Play 1,000 songs.", 1000),
    ON_REPEAT("on_repeat", "On repeat", "Play one song 50 times.", 50),
    LONG_DAY("long_day", "Long day", "Listen for 8 hours in one day.", 28800),
    EXPLORER("explorer", "Explorer", "Hear 100 different artists.", 100),
    FRESH_EARS("fresh_ears", "Fresh ears", "Hear 50 songs new to you in one month.", 50),
    COLLECTOR("collector", "Collector", "Save 100 songs to your phone.", 100),
    PLAYLIST_MAKER("playlist_maker", "Playlist maker", "Make 5 playlists.", 5),
}

/** [earnedAt] is null until the goal is reached; [note] is the "Not yet" line under the bar; [song] is set for First note and On repeat. */
data class Badge(val id: BadgeId, val earnedAt: Long?, val progress: Int, val note: String, val song: SongEntity? = null)

private fun num(n: Int) = String.format(Locale.US, "%,d", n)

/** The twelve badges in [BadgeId] order. Only plays of 30 seconds or more count, as in [listeningStats]. */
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

    plays.forEachIndexed { i, r ->
        val t = Instant.ofEpochMilli(r.startedAt).atZone(zone)
        val day = t.toLocalDate()
        reach(BadgeId.FIRST_NOTE, i + 1, r.startedAt)
        reach(BadgeId.PLAYS_1000, i + 1, r.startedAt)
        if (t.hour >= 22 || t.hour <= 4) night++
        if (t.hour in 5..7) early++
        reach(BadgeId.NIGHT_OWL, night, r.startedAt)
        reach(BadgeId.EARLY_BIRD, early, r.startedAt)

        if (day != lastDay) { run = if (lastDay == day.minusDays(1)) run + 1 else 1; lastDay = day }
        longest = maxOf(longest, run)
        reach(BadgeId.WEEK, longest, r.startedAt)
        reach(BadgeId.MONTH, longest, r.startedAt)

        val n = (perSong[r.songId] ?: 0) + 1
        perSong[r.songId] = n
        r.song?.let { songOf[r.songId] = it }
        if (n == 1) YearMonth.from(t).let { m -> newByMonth[m] = (newByMonth[m] ?: 0) + 1; reach(BadgeId.FRESH_EARS, newByMonth[m]!!, r.startedAt) }
        if (n > top) { top = n; topId = r.songId }
        reach(BadgeId.ON_REPEAT, top, r.startedAt)

        r.song?.artist?.let(::cleanArtist)?.takeIf { it.isNotBlank() }?.let { artists += it }
        reach(BadgeId.EXPLORER, artists.size, r.startedAt)

        val s = (daySeconds[day] ?: 0) + r.secondsHeard
        daySeconds[day] = s
        bestDay = maxOf(bestDay, s)
        reach(BadgeId.LONG_DAY, bestDay, r.startedAt)
    }
    savedAt.sorted().getOrNull(BadgeId.COLLECTOR.goal - 1)?.let { earned[BadgeId.COLLECTOR] = it }
    playlistsCreatedAt.sorted().getOrNull(BadgeId.PLAYLIST_MAKER.goal - 1)?.let { earned[BadgeId.PLAYLIST_MAKER] = it }

    fun value(id: BadgeId) = when (id) {
        BadgeId.FIRST_NOTE -> plays.size
        BadgeId.WEEK, BadgeId.MONTH -> longest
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
        val note = when (id) {
            BadgeId.WEEK, BadgeId.MONTH -> "$v of ${id.goal} days"
            BadgeId.LONG_DAY -> "best ${longDuration(v / 60)}"
            BadgeId.FRESH_EARS -> "$v this month"
            else -> "${num(v)} of ${num(id.goal)}"
        }
        val song = when (id) { BadgeId.FIRST_NOTE -> plays.firstOrNull()?.song; BadgeId.ON_REPEAT -> topId?.let(songOf::get); else -> null }
        Badge(id, earned[id], minOf(v, id.goal), note, song)
    }
}
