package com.spotifry.music.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spotifry.music.data.Badge
import com.spotifry.music.data.FrameId
import com.spotifry.music.data.LISTEN_SEC
import com.spotifry.music.data.PeriodId
import com.spotifry.music.data.Settings
import com.spotifry.music.data.TopArtist
import com.spotifry.music.data.TopSong
import com.spotifry.music.data.badges
import com.spotifry.music.data.db.ListenDao
import com.spotifry.music.data.db.ListenRow
import com.spotifry.music.data.db.PlaylistDao
import com.spotifry.music.data.db.SongDao
import com.spotifry.music.data.listeningStats
import com.spotifry.music.ui.listening.listenerTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class ProfileState(
    val name: String, val bio: String, val photo: String, val banner: String,
    /** "Evening listener" and the like; null while the log is empty. */
    val title: String?,
    val since: LocalDate?,
    val plays: Int, val songs: Int, val artists: Int, val daysPlayed: Int, val longestRun: Int,
    val topArtists: List<TopArtist>,
    val topSongs: List<TopSong>,
    val badges: List<Badge>,
    val frame: FrameId = FrameId.NONE,
) {
    val earned get() = badges.filter { it.earnedAt != null }.sortedByDescending { it.earnedAt }
}

/** The six songs played most (30 s or more counts as a play); more seconds wins a tie. */
internal fun topSongsByPlays(rows: List<ListenRow>): List<TopSong> =
    rows.filter { it.song != null }.groupBy { it.songId }.values.mapNotNull { l ->
        val plays = l.count { it.secondsHeard >= LISTEN_SEC }
        if (plays == 0) null else TopSong(l.last().song!!, l.sumOf { it.secondsHeard.toLong() }, plays)
    }.sortedWith(compareByDescending<TopSong> { it.plays }.thenByDescending { it.seconds }).take(6)

class ProfileViewModel(listens: ListenDao, songs: SongDao, playlists: PlaylistDao, settings: Settings) : ViewModel() {
    private val who = combine(settings.name, settings.bio, settings.photo, settings.banner) { n, b, p, bn -> listOf(n, b, p, bn) }
    // name, bio and pictures come straight from settings; only the counts wait for the listening log
    private val empty = ProfileState(settings.name.value, settings.bio.value, settings.photo.value, settings.banner.value, null, null, 0, 0, 0, 0, 0, emptyList(), emptyList(), badges(emptyList(), emptyList(), emptyList()), settings.frame.value)

    val state: StateFlow<ProfileState> = combine(who, listens.observeAll().onStart { emit(emptyList()) }, songs.observeSaved().onStart { emit(emptyList()) }, playlists.observePlaylists().onStart { emit(emptyList()) }, settings.frame) { w, rows, saved, lists, frame ->
        val stats = listeningStats(rows)
        val all = stats?.periods?.firstOrNull { it.id == PeriodId.ALL }
        ProfileState(
            w[0], w[1], w[2], w[3],
            if (stats != null && all != null) listenerTitle(all, stats.firstDay) else null,
            stats?.firstDate,
            all?.plays ?: 0, all?.songs ?: 0, all?.artistCount ?: 0, stats?.daysPlayed ?: 0, stats?.longestRun ?: 0,
            all?.artists.orEmpty().take(3),
            topSongsByPlays(rows),
            badges(rows, saved.mapNotNull { it.savedAt }, lists.map { it.createdAt }),
            frame,
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), empty)
}
