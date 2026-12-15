package com.spotifry.music.ui.profile

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.spotifry.music.data.FrameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FramesDrawTest {
    private fun draw(frame: FrameId, radius: Float, time: Float): PixelMap {
        val bitmap = ImageBitmap(200, 200)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(200f, 200f)) {
            drawFrame(frame, Offset(100f, 100f), radius, Color.Red, Color.White, Color.Blue, time)
        }
        return bitmap.toPixelMap()
    }

    @Test fun everyFrameDrawsAroundThePhotoNotOnIt() {
        for (frame in FrameId.entries) for (radius in listOf(70f, 28f)) for (time in listOf(0f, 1.3f)) {
            val px = draw(frame, radius, time)
            val at = "$frame at r $radius, ${time}s"
            if (frame == FrameId.NONE) assertNotEquals(at, 0f, px[100 + radius.toInt() + 2, 100].alpha)
            else {
                assertEquals(at, 0f, px[100, 100].alpha)
                assertTrue(at, (0 until 200).any { x -> (0 until 200).any { y -> px[x, y].alpha > 0f } })
            }
        }
    }
}
