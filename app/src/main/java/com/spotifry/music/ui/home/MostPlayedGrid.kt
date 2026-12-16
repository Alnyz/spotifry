package com.spotifry.music.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.db.SongEntity
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.Cover
import com.spotifry.music.ui.components.LocalNowPlaying
import com.spotifry.music.ui.theme.savedMarkColor

internal const val MOST_ROWS = 5

/** Most played as two columns of five rows, filled column by column; a long press opens the song's more menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MostPlayedGrid(songs: List<SongEntity>, saved: Set<String>, onPlay: (Int) -> Unit, onMore: (Int) -> Unit) {
    Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        repeat(2) { col ->
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
                for (i in col * MOST_ROWS until minOf(songs.size, (col + 1) * MOST_ROWS)) {
                    val s = songs[i]
                    val now = LocalNowPlaying.current
                    val current = now != null && now.id == s.id
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onLongClickLabel = "More options", onLongClick = { onMore(i) }, onClick = { if (current) now!!.open() else onPlay(i) }),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Cover(s.id, s.thumbnailUrl, s.thumbPath, 48.dp, radius = 10.dp)
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(600)), color = if (current) MaterialTheme.colorScheme.primary else Color.Unspecified, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (s.id in saved) Icon(Icons.Download, "Saved on this phone", Modifier.size(14.dp).padding(end = 4.dp), tint = savedMarkColor())
                                Text(s.artist, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
