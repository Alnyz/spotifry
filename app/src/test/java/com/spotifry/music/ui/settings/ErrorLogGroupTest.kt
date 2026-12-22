package com.spotifry.music.ui.settings

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.spotifry.music.BuildConfig
import com.spotifry.music.data.ErrorLog
import com.spotifry.music.ui.theme.MusicTheme
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ErrorLogGroupTest {
    @get:Rule val compose = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val log = ErrorLog(File(Files.createTempDirectory("errorlog").toFile(), "error_log.txt"))

    private fun page() = compose.setContent { MusicTheme { ErrorLogSettings(log, {}, 0.dp) } }

    @Test fun theAboutRowOpensThePage() {
        var opened = false
        compose.setContent { MusicTheme { ErrorLogGroup { opened = true } } }
        compose.onNodeWithText("Error log").performClick()
        assertTrue(opened)
    }

    @Test fun copiesTheLogWithTheVersionsOnTop() {
        log.add("player", "song=abc ERROR_CODE_IO_BAD_HTTP_STATUS")
        page()
        compose.onNodeWithText("Copy").performClick()
        val copied = context.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString()
        assertTrue(copied.startsWith("Spotifry ${BuildConfig.VERSION_NAME} · NewPipe Extractor "))
        assertTrue(copied.endsWith("player: song=abc ERROR_CODE_IO_BAD_HTTP_STATUS\n"))
    }

    @Test fun savesTheLogToTheChosenFile() {
        log.add("player", "failed")
        val uri = Uri.parse("content://test/log.txt")
        val out = ByteArrayOutputStream()
        shadowOf(context.contentResolver).registerOutputStream(uri, out)
        val picker = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, Activity.RESULT_OK, Intent().setData(uri))
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = picker }
        compose.setContent { CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) { MusicTheme { ErrorLogSettings(log, {}, 0.dp) } } }
        compose.onNodeWithText("Save as file").performClick()
        compose.waitUntil(5_000) { shadowOf(Looper.getMainLooper()).idle(); ShadowToast.getTextOfLatestToast() == "Saved" }
        assertTrue(out.toString().endsWith("player: failed\n"))
    }

    @Test fun clearEmptiesTheLog() {
        log.add("player", "failed")
        page()
        compose.onNodeWithText("Clear").performClick()
        assertEquals("", log.text())
        compose.onNodeWithText("Clear").assertDoesNotExist()
        compose.onNodeWithText("Nothing went wrong lately.").assertExists()
    }

    @Test fun nothingLoggedDisablesBothButtons() {
        page()
        compose.onNodeWithText("Save as file").assertIsNotEnabled()
        compose.onNodeWithText("Copy").assertIsNotEnabled()
    }
}
