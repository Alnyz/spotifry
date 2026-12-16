package com.spotifry.music.data

object BadgeSeen {
    /** Stored by a backup restore: everything earned so far counts as seen, so a restore never fires a flood of shows. */
    const val ALL = "*"
    /** The badges from before tiers: earned ones are seen silently on the first run after the update. */
    val ORIGINAL = BadgeId.entries.take(12).toSet()
}

/** [shows] get one full show each, [summary] one "N new badges" show; store [seen] before showing anything. */
data class BadgeNews(val shows: List<BadgeId>, val summary: List<BadgeId>, val seen: Set<String>)

/** Which of [earned] are news against [stored], the comma-joined ids already seen (null: never stored). */
fun badgeNews(earned: List<BadgeId>, stored: String?): BadgeNews {
    val before = stored?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()
    val seen = before - BadgeSeen.ALL + earned.map { it.name }
    val fresh = earned.filter { it.name !in before }.sortedWith(compareByDescending<BadgeId> { it.tier }.thenBy { it.ordinal })
    return when {
        stored == null -> (fresh - BadgeSeen.ORIGINAL).let { if (it.size == 1) BadgeNews(it, emptyList(), seen) else BadgeNews(emptyList(), it, seen) }
        BadgeSeen.ALL in before -> BadgeNews(emptyList(), emptyList(), seen)
        else -> BadgeNews(fresh, emptyList(), seen)
    }
}

/** One show waiting: its [ids], and the "seen" ids to add the moment it starts. */
data class BadgeShowItem(val ids: List<BadgeId>, val seenAtStart: Set<String>)

/**
 * Splits [this] into what to store now and the shows to queue. A badge waiting for its show is stored only when its show
 * starts, so a show lost before it plays (the app closed, the screen turned) comes back next time. Ids already [waiting]
 * are not queued twice. The first value is null when nothing should be stored yet.
 */
fun BadgeNews.plan(stored: String?, waiting: Set<BadgeId>): Pair<String?, List<BadgeShowItem>> {
    val pending = (shows + summary).map { it.name }.toSet()
    val now = if (stored == null && pending.isNotEmpty()) null else (seen - pending).sorted().joinToString(",")
    fun item(ids: List<BadgeId>) = BadgeShowItem(ids, seen - (pending - ids.map { it.name }.toSet()))
    val items = shows.filter { it !in waiting }.map { item(listOf(it)) } +
        (if (summary.isNotEmpty() && summary.none { it in waiting }) listOf(item(summary)) else emptyList())
    return now to items
}

/** [stored] with [ids] added, as stored. */
fun seenWith(stored: String?, ids: Set<String>): String =
    (stored?.split(',').orEmpty() + ids).filter { it.isNotBlank() && it != BadgeSeen.ALL }.toSortedSet().joinToString(",")
