@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.spotifry.music.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.components.Cover
import com.spotifry.music.ui.components.ScreenHeader
import com.spotifry.music.ui.components.SectionTitle
import com.spotifry.music.ui.home.Bodoni
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun date(ms: Long, pattern: String) =
    DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH).format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

/** "5 of 12 earned", the earned pins newest first, then the rest with how far along each one is. */
@Composable
fun BadgesScreen(badges: List<Badge>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val earned = badges.filter { it.earnedAt != null }.sortedByDescending { it.earnedAt }
    val todo = badges.filter { it.earnedAt == null }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    LazyColumn(modifier) {
        item { ScreenHeader("Badges", subtitle = "${earned.size} of 12 earned", onBack = onBack) }
        item { SectionTitle("Earned") }
        items(earned.chunked(3)) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(horizontal = 12.dp).padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
                for (b in row) Column(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 148.dp).clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainer)
                        .clickable { open = b.id.name }.padding(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 14.dp),
                    Arrangement.Top, Alignment.CenterHorizontally,
                ) {
                    BadgePin(b.id, true, 72.dp)
                    Text(b.id.title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Text(date(b.earnedAt!!, "d MMM"), Modifier.padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        item { SectionTitle("Not yet") }
        item {
            Column(Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainer)) {
                todo.forEachIndexed { i, b ->
                    if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                        BadgePin(b.id, false, 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(b.id.title, style = MaterialTheme.typography.titleMedium)
                            Text(b.id.how, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(4.dp)).background(scheme.surfaceContainerHighest)) {
                                    Box(Modifier.fillMaxWidth((b.progress.toFloat() / b.id.goal).coerceIn(0f, 1f)).height(4.dp).background(scheme.onSurfaceVariant))
                                }
                                Text(b.note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        item { Box(Modifier.height(40.dp)) }
    }
    badges.firstOrNull { it.id.name == open && it.earnedAt != null }?.let { BadgeSheet(it) { open = null } }
}

@Composable
private fun BadgeSheet(b: Badge, onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDone, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = scheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BadgePin(b.id, true, 96.dp)
            Text(b.id.title, Modifier.padding(top = 18.dp), fontFamily = Bodoni, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, textAlign = TextAlign.Center)
            Text(b.id.how, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Text("Earned ${date(b.earnedAt!!, "d MMMM yyyy")}", Modifier.padding(top = 18.dp).clip(RoundedCornerShape(50)).background(scheme.surfaceContainerHighest).padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge)
            b.song?.let { s ->
                Row(Modifier.padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surfaceContainerHighest).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Cover(s.id, s.thumbnailUrl, s.thumbPath, 52.dp, radius = 8.dp)
                    Column {
                        Text(if (b.id == BadgeId.FIRST_NOTE) "Your first song" else "Played 50 times", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Text("${s.title} · ${s.artist}", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            Button(onDone, Modifier.padding(top = 22.dp).fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = scheme.onSurface, contentColor = scheme.surface)) { Text("Done") }
        }
    }
}
