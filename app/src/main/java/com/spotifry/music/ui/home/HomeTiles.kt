package com.spotifry.music.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A wide tile for one of Home's ways in (Your rotation, Radio): a 64 dp [art] box, then the title and a line. The accent glows in its top right corner. */
@Composable
fun HomeTile(art: @Composable () -> Unit, title: String, line: AnnotatedString, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.heightIn(min = 156.dp).clip(RoundedCornerShape(22.dp)).background(scheme.surface)
            .drawBehind { drawRect(Brush.radialGradient(listOf(scheme.primary.copy(alpha = .22f), Color.Transparent), Offset(size.width, 0f), size.width * .75f)) }
            .clickable(onClickLabel = "Open $title", onClick = onClick)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Box(Modifier.size(64.dp), Alignment.Center) { art() }
        Text(title, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight(650)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun HomeTile(art: @Composable () -> Unit, title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    HomeTile(art, title, AnnotatedString(line), onClick, modifier)

/** Two tiles of equal width and height, or [left] alone at full width when [right] is null. Each gets the weight and height to fill its half. */
@Composable
fun TilePair(left: @Composable (Modifier) -> Unit, right: (@Composable (Modifier) -> Unit)?) {
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp).fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val half = Modifier.weight(1f).fillMaxHeight()
        left(half)
        right?.invoke(half)
    }
}
