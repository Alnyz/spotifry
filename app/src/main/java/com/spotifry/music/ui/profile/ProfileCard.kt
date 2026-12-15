package com.spotifry.music.ui.profile

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import com.spotifry.music.ui.components.CoverBackdrop
import com.spotifry.music.ui.components.LocalImageClient
import com.spotifry.music.ui.components.coverBitmap
import com.spotifry.music.ui.components.fadeOutBottom
import com.spotifry.music.ui.components.tintOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spotifry.music.data.ProfilePictures
import com.spotifry.music.ui.Icons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The picture stored under [name], decoded off the main thread; null when none is set or the file is gone. */
@Composable
fun rememberProfilePicture(pictures: ProfilePictures, name: String): ImageBitmap? =
    produceState<ImageBitmap?>(null, name) {
        value = withContext(Dispatchers.IO) { pictures.file(name)?.let { BitmapFactory.decodeFile(it.path) }?.asImageBitmap() }
    }.value

/** The picture a profile is coloured from: the banner, or with none set, the cover of the song played most. */
@Composable
fun rememberPageArt(banner: ImageBitmap?, state: ProfileState): ImageBitmap? {
    val top = state.topSongs.firstOrNull()?.song.takeIf { banner == null }
    val client = LocalImageClient.current
    val files = LocalContext.current.contentResolver
    val art by produceState<ImageBitmap?>(null, top?.id, client) {
        value = top?.let { withContext(Dispatchers.IO) { coverBitmap(client, it.thumbnailUrl, it.thumbPath, files) }?.asImageBitmap() }
    }
    return banner ?: art
}

/** Top of Settings: banner strip, round photo, name and a line of title and badges. The whole card opens the profile. */
@Composable
fun ProfileCard(state: ProfileState, photo: ImageBitmap?, onOpen: () -> Unit, modifier: Modifier = Modifier, banner: ImageBitmap? = null) {
    val scheme = MaterialTheme.colorScheme
    val setUp = state.name.isNotEmpty() || state.photo.isNotEmpty()
    val named = state.name.isNotEmpty()
    val count = state.earned.size
    val badges = if (count == 1) "1 badge" else "$count badges"
    val line = if (!setUp) "Add a name, a photo and a banner" else state.title?.let { "$it · $badges" } ?: badges
    val art = rememberPageArt(banner, state)
    val cover = remember(art) { art?.let { tintOf(it.asAndroidBitmap()) } }
    // as on the profile page: the picture blurred behind the whole card, the banner itself fading into it at the top
    Box(modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surface).clickable(onClick = onOpen)) {
        if (art != null) CoverBackdrop(art, cover, Modifier.matchParentSize())
        else Box(Modifier.fillMaxWidth().height(96.dp).background(Brush.verticalGradient(listOf(scheme.primary.copy(alpha = .3f), Color.Transparent))))
        if (banner != null) Image(banner, null, Modifier.fillMaxWidth().height(96.dp).fadeOutBottom(.2f), contentScale = ContentScale.Crop)
        Row(Modifier.padding(start = 16.dp, end = 10.dp, top = 66.dp, bottom = 16.dp), Arrangement.spacedBy(14.dp), Alignment.Bottom) {
            Box(Modifier.size(56.dp).photoFrame(state.frame, moving = false, pageColor = Color.Transparent).clip(CircleShape).background(if (!setUp || state.name.isEmpty()) scheme.surfaceContainerHigh else scheme.primary), Alignment.Center) {
                when {
                    photo != null -> Image(photo, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    state.name.isNotEmpty() -> Text(state.name.first().uppercase(), color = scheme.onPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    else -> Icon(Icons.Person, null, Modifier.size(34.dp), tint = scheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f).padding(bottom = 2.dp)) {
                Text(if (named) state.name else "Your profile", color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontFamily = if (named) com.spotifry.music.ui.home.Bodoni else null, fontWeight = FontWeight.SemiBold, fontSize = if (named) 28.sp else 20.sp)
                Text(line, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            Icon(Icons.Chevron, null, Modifier.align(Alignment.CenterVertically), tint = scheme.onSurfaceVariant)
        }
    }
}
