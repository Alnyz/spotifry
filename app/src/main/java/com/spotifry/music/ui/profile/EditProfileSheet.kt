package com.spotifry.music.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.spotifry.music.data.BIO_MAX
import com.spotifry.music.data.NAME_MAX
import com.spotifry.music.data.cleanName
import com.spotifry.music.data.cutName
import com.spotifry.music.ui.Icons

/** One sheet for the banner, photo, name and bio. Nothing is kept until Save; picking or removing a picture applies at once. */
@Composable
fun EditProfileSheet(
    name: String, bio: String, photo: ImageBitmap?, banner: ImageBitmap?,
    onSave: (name: String, bio: String) -> Unit,
    onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit, onPickBanner: () -> Unit, onRemoveBanner: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) { EditProfileContent(name, bio, photo, banner, onSave, onPickPhoto, onRemovePhoto, onPickBanner, onRemoveBanner, onDismiss) }
}

@Composable
internal fun EditProfileContent(
    name: String, bio: String, photo: ImageBitmap?, banner: ImageBitmap?,
    onSave: (name: String, bio: String) -> Unit,
    onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit, onPickBanner: () -> Unit, onRemoveBanner: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var nameText by remember { mutableStateOf(name) }
    var bioText by remember { mutableStateOf(bio) }
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Edit profile", style = MaterialTheme.typography.titleLarge)
            IconButton(onDismiss) { Icon(Icons.Close, "Close without saving") }
        }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(18.dp)).background(scheme.surfaceVariant)) {
                banner?.let { Image(it, null, Modifier.fillMaxWidth().height(140.dp), contentScale = ContentScale.Crop) }
            }
            PicMenu(Modifier.align(Alignment.BottomEnd).padding(10.dp), "Choose banner", "Remove banner", banner != null, onPickBanner, onRemoveBanner) { open ->
                Button(open) { Icon(Icons.Edit, null, Modifier.size(18.dp)); Text("Change banner", Modifier.padding(start = 8.dp)) }
            }
            Box(Modifier.padding(start = 16.dp, top = 92.dp)) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(scheme.surfaceContainerHigh), Alignment.Center) {
                    if (photo != null) Image(photo, null, Modifier.size(96.dp), contentScale = ContentScale.Crop)
                    else Text(name.firstOrNull()?.uppercase().orEmpty(), style = MaterialTheme.typography.headlineLarge)
                }
                PicMenu(Modifier.align(Alignment.BottomEnd), "Choose photo", "Remove photo", photo != null, onPickPhoto, onRemovePhoto) { open ->
                    IconButton(open, Modifier.size(40.dp).background(scheme.primary, CircleShape)) { Icon(Icons.Edit, "Change photo", Modifier.size(18.dp), tint = scheme.onPrimary) }
                }
            }
        }
        Field("Name", nameText, NAME_MAX, "Shown here and in Spotifried", Modifier.padding(top = 64.dp), singleLine = true) { nameText = cutName(it.replace('\n', ' ')) }
        Field("Bio", bioText, BIO_MAX, "A line or two about you and your music", Modifier.padding(top = 18.dp), singleLine = false) { bioText = cutName(it.replace('\n', ' '), BIO_MAX) }
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Lock, null, Modifier.size(16.dp), tint = scheme.onSurfaceVariant)
            Text("Stays on this phone. Shows on pictures you share.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        Button({ onSave(cleanName(nameText), cleanName(bioText, BIO_MAX)) }, Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 34.dp).height(52.dp)) { Text("Save") }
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

/** A button that opens a small menu: choose a new picture, and remove it when one is set. */
@Composable
private fun PicMenu(modifier: Modifier, choose: String, remove: String, hasOne: Boolean, onChoose: () -> Unit, onRemove: () -> Unit, button: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        button { open = true }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text(choose) }, { open = false; onChoose() }, leadingIcon = { Icon(Icons.Picture, null) })
            if (hasOne) DropdownMenuItem({ Text(remove) }, { open = false; onRemove() }, leadingIcon = { Icon(Icons.Trash, null) })
        }
    }
}

/** Characters as a person counts them, the same way [cutName] cuts. */
private fun people(s: String): Int = java.text.BreakIterator.getCharacterInstance().run { setText(s); var n = 0; while (next() != java.text.BreakIterator.DONE) n++; n }
