package com.spotifry.music.player

import com.spotifry.music.data.source.qualityRank

/** A copy kept from [origin] (null: YouTube, as before there was a choice) is poorer than what [rank] now allows. */
fun isBelow(origin: String?, rank: Int): Boolean = qualityRank(origin ?: "youtube") < rank

/** Whether to look for a better copy: the stored one isn't the best allowed, none is offered yet, and not asked for [UPGRADE_RETRY_MS]. */
fun shouldLook(storedOrigin: String, bestAllowed: Int, offeredOrigin: String?, lastTried: Long?, now: Long): Boolean =
    qualityRank(storedOrigin) < bestAllowed && qualityRank(offeredOrigin) <= qualityRank(storedOrigin) && (lastTried == null || now - lastTried > UPGRADE_RETRY_MS)

/** How long a song's search for a better copy rests after it was asked for. */
const val UPGRADE_RETRY_MS = 30 * 60 * 1000L
