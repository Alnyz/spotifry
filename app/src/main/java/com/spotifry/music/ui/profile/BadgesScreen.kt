@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.spotifry.music.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.Badge
import com.spotifry.music.data.BadgeId
import com.spotifry.music.data.Tier
import com.spotifry.music.ui.theme.cardGlass
import com.spotifry.music.ui.theme.isDark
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

private fun tierBrush(t: Tier, dark: Boolean): Brush = Brush.linearGradient(
    when (t) {
        Tier.COMMON -> if (dark) listOf(Color(0xFF6B727C), Color(0xFF6B727C)) else listOf(Color(0xFF9AA1AB), Color(0xFF9AA1AB))
        Tier.RARE -> if (dark) listOf(Color(0xFFF4F6F9), Color(0xFFA9B1BC), Color(0xFF6E7783), Color(0xFFE3E7EC))
            else listOf(Color(0xFFC3CAD2), Color(0xFF8D96A2), Color(0xFF5F6873), Color(0xFFB2B9C2))
        Tier.LEGENDARY -> if (dark) listOf(Color(0xFFFBEBC0), Color(0xFFD2AA55), Color(0xFFA27A2E), Color(0xFFE7C77A))
            else listOf(Color(0xFFE3C27A), Color(0xFFC99A3E), Color(0xFF93681F), Color(0xFFD9B465))
    },
)

private fun tierInk(t: Tier, dark: Boolean) = when (t) {
    Tier.COMMON -> if (dark) Color(0xFFA6ADB6) else Color(0xFF525A64)
    Tier.RARE -> if (dark) Color(0xFFC9D0D9) else Color(0xFF56606C)
    Tier.LEGENDARY -> if (dark) Color(0xFFE6C273) else Color(0xFF8A6118)
}

/** A small gem and the tier's word, so the tier never rests on colour alone. */
@Composable
fun TierLabel(t: Tier, modifier: Modifier = Modifier, extra: String = "", big: Boolean = false, color: Color? = null) {
    val dark = isDark()
    Row(modifier, Arrangement.spacedBy(if (big) 9.dp else 6.dp), Alignment.CenterVertically) {
        Box(Modifier.size(if (big) 8.dp else 7.dp).rotate(45f).clip(RoundedCornerShape(1.5.dp)).background(tierBrush(t, dark)))
        Text(t.label + extra, color = color ?: tierInk(t, dark), fontSize = if (big) 15.sp else 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Earned tiles get a silver (Rare) or gold (Legendary) edge; Common none. */
private fun Modifier.tierRim(t: Tier, shape: Shape, dark: Boolean) =
    if (t == Tier.COMMON) this else border(if (t == Tier.LEGENDARY) 2.dp else 1.5.dp, tierBrush(t, dark), shape)

/** "9 of 29 earned", a count per tier, the earned pins newest first, the rest by tier with how far along each is, then the hidden riddles. */
@Composable
fun BadgesScreen(badges: List<Badge>, onBack: () -> Unit, modifier: Modifier = Modifier, bottom: androidx.compose.ui.unit.Dp = 0.dp) {
    val earned = badges.filter { it.earnedAt != null }.sortedByDescending { it.earnedAt }
    val todo = badges.filter { it.earnedAt == null && !it.id.hidden }
        .sortedWith(compareBy<Badge> { it.id.tier }.thenByDescending { it.progress.toFloat() / it.id.goal })
    val hidden = badges.filter { it.earnedAt == null && it.id.hidden }.sortedBy { it.id.tier }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    val dark = isDark()
    val tile = RoundedCornerShape(18.dp)
    // the list runs under the mini player and tab bar so their glass has something to blur
    LazyColumn(modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottom)) {
        item { ScreenHeader("Badges", subtitle = "${earned.size} of ${badges.size} earned", onBack = onBack) }
        item {
            Row(Modifier.padding(horizontal = 12.dp).padding(top = 6.dp).fillMaxWidth().height(IntrinsicSize.Min).cardGlass(tile)) {
                Tier.entries.forEachIndexed { i, t ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(scheme.outlineVariant))
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(3.dp)) {
                        TierLabel(t)
                        Text(buildAnnotatedString {
                            append("${earned.count { it.id.tier == t }} ")
                            withStyle(SpanStyle(fontSize = 13.sp, color = scheme.onSurfaceVariant)) { append("of ${badges.count { it.id.tier == t }}") }
                        }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (earned.isNotEmpty()) item { SectionTitle("Earned") }
        items(earned.chunked(3)) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(horizontal = 12.dp).padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) {
                for (b in row) Column(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 148.dp).cardGlass(tile).tierRim(b.id.tier, tile, dark)
                        .clickable { open = b.id.name }.padding(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 12.dp)
                        .semantics(mergeDescendants = true) {},
                    Arrangement.Top, Alignment.CenterHorizontally,
                ) {
                    BadgePin(b.id, true, 72.dp)
                    Text(b.id.title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Text(date(b.earnedAt!!, "d MMM"), Modifier.padding(top = 3.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Box(Modifier.weight(1f))
                    TierLabel(b.id.tier, Modifier.padding(top = 8.dp), extra = if (b.id.hidden) " · hidden" else "")
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        if (todo.isNotEmpty()) item { SectionTitle("Not yet") }
        for (t in Tier.entries) {
            val list = todo.filter { it.id.tier == t }
            if (list.isEmpty()) continue
            item {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    TierLabel(t, big = true, color = scheme.onSurface)
                    Text("${list.size} to go", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                }
            }
            item {
                Column(Modifier.padding(horizontal = 12.dp).fillMaxWidth().cardGlass(tile)) {
                    list.forEachIndexed { i, b ->
                        if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                        Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
                            Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            BadgePin(b.id, false, 48.dp)
                            Column(Modifier.weight(1f)) {
                                Text(b.id.title, style = MaterialTheme.typography.titleMedium)
                                Text(b.id.how, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                if (b.id == BadgeId.FIRST_OF_YEAR) {
                                    Text(b.note, Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(scheme.surfaceContainerHighest).padding(horizontal = 10.dp, vertical = 4.dp),
                                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                } else Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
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
        }
        if (hidden.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth().padding(end = 24.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                    SectionTitle("Hidden")
                    Text("${badges.count { it.id.hidden } - hidden.size} of ${badges.count { it.id.hidden }} found", Modifier.padding(bottom = 16.dp), fontSize = 13.sp, color = scheme.onSurfaceVariant)
                }
            }
            item {
                Column(Modifier.padding(horizontal = 12.dp).fillMaxWidth().cardGlass(tile)) {
                    hidden.forEachIndexed { i, b ->
                        if (i > 0) HorizontalDivider(color = scheme.outlineVariant)
                        Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
                            Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            BadgePin(b.id, false, 48.dp)
                            Column(Modifier.weight(1f)) {
                                Text(b.id.riddle!!, fontFamily = Bodoni, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp)
                                TierLabel(b.id.tier, Modifier.padding(top = 6.dp))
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
            TierLabel(b.id.tier, Modifier.padding(top = 6.dp), extra = if (b.id.hidden) " · hidden" else "")
            b.id.riddle?.let { Text(it, Modifier.padding(top = 10.dp), fontFamily = Bodoni, fontSize = 19.sp, textAlign = TextAlign.Center) }
            Text(if (b.id.hidden) "How: ${b.id.how}" else b.id.how, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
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
