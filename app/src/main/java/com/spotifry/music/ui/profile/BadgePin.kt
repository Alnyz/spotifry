package com.spotifry.music.ui.profile

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.spotifry.music.data.BadgeId
import com.spotifry.music.ui.theme.isDark

/** One badge's pin, from the drawables `badge_<art>[_locked][_light]`: coloured once earned, grey before; the light set on a light page. A hidden badge not yet earned shows the "?" pin. */
@SuppressLint("DiscouragedApi") // the names are built from BadgeId.art, checked by BadgeArtTest
@Composable
fun BadgePin(id: BadgeId, earned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val name = "badge_${if (id.hidden && !earned) "hidden" else id.art}${if (earned) "" else "_locked"}${if (isDark()) "" else "_light"}"
    Image(painterResource(context.resources.getIdentifier(name, "drawable", context.packageName)), null, modifier.size(size))
}
