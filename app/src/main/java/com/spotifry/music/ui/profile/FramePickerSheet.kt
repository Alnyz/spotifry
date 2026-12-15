@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.spotifry.music.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.FrameId
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.home.Bodoni

/** Choose the frame round the profile photo. "Use this frame" only hands it back; the edit sheet keeps it until Save. */
@Composable
fun FramePickerSheet(current: FrameId, photo: ImageBitmap?, banner: ImageBitmap?, onUse: (FrameId) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) { FramePickerContent(current, photo, banner, onUse, onDismiss) }
}

@Composable
internal fun FramePickerContent(current: FrameId, photo: ImageBitmap?, banner: ImageBitmap?, onUse: (FrameId) -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var chosen by rememberSaveable { mutableStateOf(current) }
    Column(Modifier.navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Frame", style = MaterialTheme.typography.titleLarge)
            IconButton(onDismiss) { Icon(Icons.Close, "Close") }
        }
        // your own photo on your banner, in the frame tapped last, moving if it moves; it stays put while the list scrolls
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp).fillMaxWidth().height(196.dp)) {
            Box(Modifier.fillMaxWidth().height(108.dp).clip(RoundedCornerShape(18.dp)).background(scheme.surfaceVariant)) {
                banner?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
            }
            Face(photo, 112.dp, Modifier.padding(start = 22.dp, top = 62.dp).photoFrame(chosen, moving = true, pageColor = scheme.surface))
            Column(Modifier.padding(start = 160.dp, top = 120.dp)) {
                Text(chosen.label, fontFamily = Bodoni, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 30.sp)
                Text(
                    when {
                        chosen.moves -> "Moves on your profile. Still on Settings and shared pictures."
                        chosen == FrameId.NONE -> "Just your photo."
                        else -> "Looks the same everywhere."
                    },
                    Modifier.padding(top = 4.dp), color = scheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 17.sp,
                )
            }
        }
        HorizontalDivider(color = scheme.outlineVariant)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
            listOf("Rings" to false, "Decorated" to true).forEach { (title, decorated) ->
                Text(title, Modifier.padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 6.dp), color = scheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                FrameId.entries.filter { it.decorated == decorated }.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.spacedBy(4.dp)) {
                        row.forEach { f -> Tile(f, photo, f == chosen, Modifier.weight(1f)) { chosen = f } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        HorizontalDivider(color = scheme.outlineVariant)
        Button({ onUse(chosen) }, Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 34.dp).fillMaxWidth().height(52.dp)) { Text("Use this frame") }
    }
}

/** One frame, still, round your photo; the chosen one is tinted and outlined in the accent. */
@Composable
private fun Tile(frame: FrameId, photo: ImageBitmap?, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val tint = scheme.primary.copy(alpha = .12f)
    Column(
        modifier.heightIn(min = 132.dp).clip(shape).then(if (on) Modifier.background(tint).border(2.dp, scheme.primary, shape) else Modifier)
            .selectable(on, role = Role.RadioButton, onClick = onClick).padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Face(photo, 56.dp, Modifier.photoFrame(frame, moving = false, pageColor = if (on) tint.compositeOver(scheme.surface) else scheme.surface))
        Text(frame.label, Modifier.padding(top = 18.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(if (frame.moves) "Moves" else "Still", Modifier.padding(top = 2.dp), color = if (frame.moves) scheme.primary else scheme.onSurfaceVariant,
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The round photo, or a person shape when none is set. */
@Composable
private fun Face(photo: ImageBitmap?, size: Dp, modifier: Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), Alignment.Center) {
        if (photo != null) Image(photo, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Person, null, Modifier.size(size / 2), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
