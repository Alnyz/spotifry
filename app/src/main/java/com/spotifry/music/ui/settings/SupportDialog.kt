package com.spotifry.music.ui.settings

import android.os.Build
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.spotifry.music.R
import com.spotifry.music.ui.theme.LocalPerformance

private class Support(val name: String, val address: String, @DrawableRes val icon: Int, val tile: Color)

/** The same links as .github/FUNDING.yml. */
private val SUPPORT = listOf(
    Support("GitHub Sponsors", "github.com/sponsors/Alnyz", R.drawable.ic_sponsors, Color.White),
    Support("Ko-fi", "ko-fi.com/alnyz", R.drawable.ic_kofi, Color(0xFFFF6433)),
    Support("Buy Me a Coffee", "buymeacoffee.com/alnyz", R.drawable.ic_buymeacoffee, Color(0xFFFFDD00)),
    Support("Trakteer", "trakteer.id/alnyz", R.drawable.ic_trakteer, Color.White),
)

@Composable
internal fun SupportDialog(onDismiss: () -> Unit) {
    val links = LocalUriHandler.current
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismiss) {
        BlurBehind()
        Surface(shape = RoundedCornerShape(28.dp), color = scheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 8.dp, top = 22.dp, end = 8.dp, bottom = 8.dp)) {
                Text("Support Spotifry", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
                Text(
                    "Spotifry is free and has no ads. If you like it, you can chip in here.",
                    Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                SUPPORT.forEach { s ->
                    Row(
                        Modifier.padding(bottom = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(scheme.surfaceContainerHigh)
                            .clickable { runCatching { links.openUri("https://${s.address}") } }
                            .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
                    ) {
                        Image(painterResource(s.icon), null, Modifier.clip(RoundedCornerShape(12.dp)).background(s.tile).padding(8.dp).size(24.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.bodyLarge)
                            Text(s.address, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Text("↗", color = scheme.onSurfaceVariant)
                    }
                }
                TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

/** Blurs the app behind the dialog. Below Android 12, or in Performance mode, the dialog's usual dimming stays alone. */
@Composable
private fun BlurBehind() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || LocalPerformance.current) return
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val radius = with(LocalDensity.current) { 22.dp.roundToPx() }
    SideEffect {
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.also { it.blurBehindRadius = radius }
    }
}
