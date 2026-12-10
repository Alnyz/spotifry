package com.spotifry.music.data

import android.content.Context
import com.spotifry.music.data.db.SongDao
import com.spotifry.music.data.source.Song
import com.spotifry.music.data.source.isLocal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** About how much room the songs take, in MB, rounded to ten (never under ten). Lossless is about 7.5 MB a minute, normal about 1.2. */
fun estimateMb(songs: List<Song>, lossless: Boolean): Int {
    val minutes = songs.sumOf { it.durationSec } / 60.0
    val mb = minutes * (if (lossless) 7.5 else 1.2)
    return (Math.round(mb / 10.0) * 10).toInt().coerceAtLeast(10)
}

/** [toSave]: songs still to save. [alreadySaved]: how many were saved before. Local files are in neither. */
data class BulkPlan(val toSave: List<Song>, val alreadySaved: Int)

fun plan(songs: List<Song>, savedIds: Set<String>): BulkPlan {
    val (saved, fresh) = songs.filterNot { it.isLocal }.partition { it.id in savedIds }
    return BulkPlan(fresh, saved.size)
}

/**
 * Copies a saved song to the Music folder. Returns what to tell the listener ("Already in your Music folder" or
 * "Copied to <folder>"), or null when it could not be copied. A song already there is not copied twice.
 */
suspend fun exportSong(context: Context, songs: SongDao, song: Song): String? = withContext(Dispatchers.IO) {
    songs.get(song.id)?.filePath?.let {
        if (isExported(context, it, song.title, song.artist)) "Already in your Music folder"
        else exportToMusic(context, it, song.title, song.artist)?.let { f -> "Copied to $f" }
    }
}

/**
 * Saves (and optionally copies to the Music folder) many songs at once. [save] returns when a save ends,
 * [savedAfterWait] waits until the song's save (maybe started by someone else) ends, then tells if it ended saved, [exporter] copies one saved song (null = failed).
 */
class BulkSave(
    private val scope: CoroutineScope,
    private val save: suspend (Song, Boolean) -> Unit,
    private val savedAfterWait: suspend (String) -> Boolean,
    private val exporter: suspend (Song) -> String?,
) {
    private val _exportDone = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val exportDone: SharedFlow<String> = _exportDone

    /** Starts at once, in the background. Returns the message to show now. */
    fun start(songs: List<Song>, savedIds: Set<String>, export: Boolean, normalQuality: Boolean): String {
        val p = plan(songs, savedIds)
        val n = p.toSave.size
        val m = p.alreadySaved
        val saved = songs.filter { !it.isLocal && it.id in savedIds }
        scope.launch {
            val jobs = p.toSave.map { s -> async { save(s, normalQuality); if (export && savedAfterWait(s.id)) s else null } }
            if (!export) return@launch
            val ready = saved + jobs.awaitAll().filterNotNull()
            // one at a time: each copy reads and writes a whole file
            val done = ready.count { exporter(it) != null }
            val failed = (n + m) - done
            if (n + m == 0) return@launch
            _exportDone.emit(if (failed > 0) "Couldn't copy $failed ${noun(failed)}" else "Copied $done ${noun(done)} to Music folder")
        }
        return when {
            n == 0 -> if (export) "Copying to Music folder" else "$m already saved."
            m == 0 -> "Saving $n ${noun(n)}."
            else -> "Saving $n ${noun(n)}. $m ${if (m == 1) "was" else "were"} already saved."
        }
    }

    private fun noun(n: Int) = if (n == 1) "song" else "songs"
}
