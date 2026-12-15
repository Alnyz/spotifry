@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.spotifry.music.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.spotifry.music.ui.components.GlassButton
import com.spotifry.music.ui.components.GlassOnPhoto
import com.spotifry.music.ui.components.glass
import com.spotifry.music.ui.home.Bodoni
import com.spotifry.music.data.BIO_MAX
import com.spotifry.music.data.FrameId
import com.spotifry.music.data.NAME_MAX
import com.spotifry.music.data.cutName
import com.spotifry.music.ui.Icons

/** One sheet for the banner, photo, frame, name and bio. Nothing is kept until Save, pictures and frame included. */
@Composable
fun EditProfileSheet(
    name: String, bio: String, photo: ImageBitmap?, banner: ImageBitmap?, frame: FrameId,
    onName: (String) -> Unit, onBio: (String) -> Unit, onSave: () -> Unit,
    onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit, onPickBanner: () -> Unit, onRemoveBanner: () -> Unit,
    onPickFrame: () -> Unit, onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) { EditProfileContent(name, bio, photo, banner, frame, onName, onBio, onSave, onPickPhoto, onRemovePhoto, onPickBanner, onRemoveBanner, onPickFrame, onDismiss) }
}

@Composable
internal fun EditProfileContent(
    name: String, bio: String, photo: ImageBitmap?, banner: ImageBitmap?, frame: FrameId,
    onName: (String) -> Unit, onBio: (String) -> Unit, onSave: () -> Unit,
    onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit, onPickBanner: () -> Unit, onRemoveBanner: () -> Unit,
    onPickFrame: () -> Unit, onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Edit profile", style = MaterialTheme.typography.titleLarge)
            IconButton(onDismiss) { Icon(Icons.Close, "Close without saving") }
        }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(18.dp)).background(scheme.surfaceVariant)) {
                banner?.let { Image(it, null, Modifier.fillMaxWidth().height(140.dp), contentScale = ContentScale.Crop) }
            }
            PicMenu(Modifier.align(Alignment.TopEnd).padding(top = 90.dp, end = 10.dp), "Your banner", "Remove banner", banner != null, onPickBanner, onRemoveBanner) { open ->
                Row(Modifier.height(40.dp).glass(GlassOnPhoto).clickable(role = Role.Button, onClick = open).padding(start = 12.dp, end = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Icon(Icons.Camera, null, Modifier.size(18.dp), tint = Color.White)
                    Text("Change banner", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
            // 22 dp in, so the widest frame (the headphones' left cup) stays inside the sheet's edge
            Box(Modifier.padding(start = 22.dp, top = 92.dp)) {
                Box(Modifier.size(96.dp).photoFrame(frame, moving = false, pageColor = scheme.surface).clip(CircleShape).background(scheme.surfaceContainerHigh), Alignment.Center) {
                    if (photo != null) Image(photo, null, Modifier.size(96.dp), contentScale = ContentScale.Crop)
                    else Text(name.firstOrNull()?.uppercase().orEmpty(), fontFamily = Bodoni, fontWeight = FontWeight.SemiBold, fontSize = 40.sp)
                }
                PicMenu(Modifier.align(Alignment.BottomEnd), "Your photo", "Remove photo", photo != null, onPickPhoto, onRemovePhoto) { open ->
                    GlassButton(open, true, 44.dp, GlassOnPhoto) { Icon(Icons.Camera, "Change photo", Modifier.size(20.dp)) }
                }
            }
        }
        // 18 dp: the row starts 66 dp under the banner, just clear of the frame round the photo
        Row(Modifier.padding(top = 18.dp).fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerHigh)
            .clickable(onClickLabel = "Change", role = Role.Button, onClick = onPickFrame).padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Frame", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(frame.label, Modifier.padding(top = 1.dp), color = scheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Icon(Icons.Chevron, null, Modifier.padding(end = 8.dp), tint = scheme.onSurfaceVariant)
        }
        Field("Name", name, NAME_MAX, "Shown here and in Spotifried", Modifier.padding(top = 22.dp), singleLine = true) { onName(cutName(it.replace('\n', ' '))) }
        Field("Bio", bio, BIO_MAX, "A line or two about you and your music", Modifier.padding(top = 18.dp), singleLine = false) { onBio(cutName(it.replace('\n', ' '), BIO_MAX)) }
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Lock, null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
            Text("Stays on this phone. Shows on pictures you share.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        Button(onSave, Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 34.dp).height(52.dp)) { Text("Save") }
    }
}

@Composable
private fun Field(label: String, value: String, max: Int, help: String, modifier: Modifier, singleLine: Boolean, onChange: (String) -> Unit) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier) {
        OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = singleLine, shape = RoundedCornerShape(12.dp))
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp), Arrangement.SpaceBetween) {
            Text(help, style = MaterialTheme.typography.bodySmall, color = dim)
            Text("${people(value)} / $max", style = MaterialTheme.typography.bodySmall, color = dim)
        }
    }
}

/** A button that opens a small bottom menu: choose a new picture, and remove it when one is set. */
@Composable
private fun PicMenu(modifier: Modifier, title: String, remove: String, hasOne: Boolean, onChoose: () -> Unit, onRemove: () -> Unit, button: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) { button { open = true } }
    if (open) ModalBottomSheet({ open = false }, containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(title, Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
            MenuRow(Icons.Picture, "Choose from your phone", MaterialTheme.colorScheme.onSurface) { open = false; onChoose() }
            if (hasOne) MenuRow(Icons.Trash, remove, MaterialTheme.colorScheme.error) { open = false; onRemove() }
        }
    }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Icon(icon, null, tint = color); Text(text, color = color, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Characters as a person counts them, the same way [cutName] cuts. */
private fun people(s: String): Int = java.text.BreakIterator.getCharacterInstance().run { setText(s); var n = 0; while (next() != java.text.BreakIterator.DONE) n++; n }
