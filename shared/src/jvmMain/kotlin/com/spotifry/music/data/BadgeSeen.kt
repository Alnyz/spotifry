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
