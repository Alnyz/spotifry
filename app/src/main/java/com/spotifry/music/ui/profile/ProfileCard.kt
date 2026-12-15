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
import androidx.compose.foundation.layout.offset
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

/** Top of Settings: banner strip, round photo, name and a line of title and badges. The whole card opens the profile. */
@Composable
fun ProfileCard(state: ProfileState, photo: ImageBitmap?, onOpen: () -> Unit, modifier: Modifier = Modifier, banner: ImageBitmap? = null) {
    val scheme = MaterialTheme.colorScheme
    val setUp = state.name.isNotEmpty() || state.photo.isNotEmpty()
    val named = state.name.isNotEmpty()
    val count = state.earned.size
    val badges = if (count == 1) "1 badge" else "$count badges"
    val line = if (!setUp) "Add a name, a photo and a banner" else state.title?.let { "$it · $badges" } ?: badges
    Column(modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(scheme.surface).clickable(onClick = onOpen)) {
        Box(Modifier.fillMaxWidth().height(96.dp)) {
            if (banner != null) Image(banner, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(scheme.primary.copy(alpha = .34f), scheme.primary.copy(alpha = .1f)))))
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, scheme.surface))))
        }
        Row(Modifier.padding(start = 16.dp, end = 10.dp, bottom = 16.dp).offset(y = (-30).dp), Arrangement.spacedBy(14.dp), Alignment.Bottom) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(if (!setUp || state.name.isEmpty()) scheme.surfaceContainerHigh else scheme.primary), Alignment.Center) {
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
