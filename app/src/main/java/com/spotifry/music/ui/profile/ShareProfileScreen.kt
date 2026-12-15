package com.spotifry.music.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spotifry.music.data.ProfilePictures
import com.spotifry.music.ui.Icons
import com.spotifry.music.ui.components.LocalImageClient
import com.spotifry.music.ui.components.Pill
import com.spotifry.music.ui.components.coverBitmap
import com.spotifry.music.ui.components.tintOf
import com.spotifry.music.ui.settings.Segments
import com.spotifry.music.ui.share.CardBackground
import com.spotifry.music.ui.share.savePicture
import com.spotifry.music.ui.share.sharePicture
import com.spotifry.music.ui.theme.LocalAccent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Art(val photo: Bitmap?, val banner: Bitmap?, val tint: androidx.compose.ui.graphics.Color?, val covers: List<Bitmap?>)

/** Share your profile: a live preview of the picture, its background, and Save / Send. */
@Composable
fun ShareProfileScreen(state: ProfileState, pictures: ProfilePictures, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val client = LocalImageClient.current
    val accent = LocalAccent.current.dark
    val scope = rememberCoroutineScope()
    var bg by remember { mutableStateOf(CardBackground.COVER) }

    val art by produceState<Art?>(null, state.photo, state.banner, state.topSongs.take(3).map { it.song.id }) {
        value = withContext(Dispatchers.IO) {
            fun load(name: String) = pictures.file(name)?.let { BitmapFactory.decodeFile(it.path) }
            val banner = load(state.banner)
            val covers = state.topSongs.take(3).map { coverBitmap(client, it.song.thumbnailUrl, it.song.thumbPath, context.contentResolver) }
            Art(load(state.photo), banner, banner?.let(::tintOf), covers)
        }
    }
    // only what the picture draws; the 10 s listening ticks change the seconds, not the picture
    val drawn = listOf(state.name, state.bio, state.title, state.since, state.plays, state.songs, state.artists, state.daysPlayed,
        state.earned.take(6).map { it.id }, state.topSongs.take(3).map { it.song.id to it.song.title })
    val card by produceState<Bitmap?>(null, art, drawn, bg, accent) {
        val a = art ?: return@produceState
        value = withContext(Dispatchers.Default) { drawProfilePicture(context, state, a.photo, a.banner, bg, a.tint, accent, a.covers) }
    }

    BackHandler(onBack = onBack)
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) { // the bottom gap comes from the caller's inset, which already holds the navigation bar
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                IconButton(onBack, Modifier.size(48.dp)) { Icon(Icons.Close, "Close") }
                Text("Share your profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 2.dp, bottom = 14.dp), Alignment.Center) {
                    val img = card
                    if (img != null) Image(img.asImageBitmap(), "Picture preview", Modifier.aspectRatio(9f / 16).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                    else Box(Modifier.aspectRatio(9f / 16).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                }
                Segments(listOf("From banner", "Your colour", "Black"), bg.ordinal, Modifier.fillMaxWidth(), fill = true) { bg = CardBackground.entries[it] }
                val scheme = MaterialTheme.colorScheme
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
                    Pill(Icons.Download, "Save", scheme.surfaceContainerHigh, scheme.onSurface, {
                        card?.let { b ->
                            scope.launch {
                                // saving to the gallery without a permission needs Android 10; before that the share list offers it
                                if (Build.VERSION.SDK_INT < 29) { sharePicture(context, b); return@launch }
                                val ok = try { savePicture(context, b, "spotifry-profile"); true } catch (e: CancellationException) { throw e } catch (e: Exception) { false }
                                Toast.makeText(context, if (ok) "Saved to your photos" else "Couldn't save the picture", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }, Modifier.weight(1f))
                    Pill(Icons.Share, "Send", scheme.onSurface, scheme.background, { card?.let { scope.launch { sharePicture(context, it) } } }, Modifier.weight(1f))
                }
            }
        }
    }
}
