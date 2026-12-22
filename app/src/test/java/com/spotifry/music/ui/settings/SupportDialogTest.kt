package com.spotifry.music.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spotifry.music.ui.theme.MusicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SupportDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun eachRowOpensItsOwnPage() {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler { override fun openUri(uri: String) { opened += uri } }
        compose.setContent { MusicTheme { CompositionLocalProvider(LocalUriHandler provides handler) { SupportDialog {} } } }
        listOf("GitHub Sponsors", "Ko-fi", "Buy Me a Coffee", "Trakteer").forEach { compose.onNodeWithText(it).performScrollTo().performClick() }
        assertEquals(
            listOf("https://github.com/sponsors/Alnyz", "https://ko-fi.com/alnyz", "https://buymeacoffee.com/alnyz", "https://trakteer.id/alnyz"),
            opened,
        )
    }
}
