package com.spotifry.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FramesTest {
    @Test fun knownIdIsFound() = assertEquals(FrameId.FIRE, frameOf("fire"))

    @Test fun unknownOrEmptyIsNone() {
        assertEquals(FrameId.NONE, frameOf(""))
        assertEquals(FrameId.NONE, frameOf("sparkles"))
    }

    @Test fun countsMatchTheList() {
        assertEquals(11, FrameId.entries.size)
        assertEquals(5, FrameId.entries.count { it.moves })
        assertEquals(6, FrameId.entries.count { it.decorated })
    }
}
