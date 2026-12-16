package com.spotifry.music.ui.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import com.spotifry.music.ui.home.HomeTile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.ui.Icons

/** Home's way into the Radio page: a tile. [live] is the station playing now, if one is. */
@Composable
fun RadioRow(onOpen: () -> Unit, modifier: Modifier = Modifier, live: String? = null) {
    val scheme = MaterialTheme.colorScheme
    HomeTile(
        { Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(scheme.primary.copy(alpha = .18f)), Alignment.Center) { Icon(Icons.Radio, null, Modifier.size(32.dp), tint = scheme.primary) } },
        "Radio",
        if (live == null) AnnotatedString("Live stations and nonstop music") else buildAnnotatedString {
            append(live); append("  ")
            withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = .8.sp)) { append("LIVE") }
        },
        onOpen, modifier,
    )
}
