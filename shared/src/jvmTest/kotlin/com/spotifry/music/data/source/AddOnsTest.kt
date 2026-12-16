package com.spotifry.music.data.source

import com.spotifry.music.data.MemoryPrefs
import com.spotifry.music.data.Settings
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class AddOnsTest {
    private val settings = Settings(MemoryPrefs()).apply {
        setMonochrome(true)
        addAddOn(AddOn("a", "https://a.example", "Box A"))
        addAddOn(AddOn("b", "https://b.example", "Box B", wifiOnly = true))
    }
    private var metered = false
    private val addOns = AddOns(OkHttpClient(), settings, { null }, { metered })
    private fun order() = addOns.inOrder().map { it.origin }

    @Test fun orderFollowsSettings() {
        assertEquals(listOf("monochrome", "addon-a", "addon-b"), order())
        settings.moveLossless("addon-b", 0)
        assertEquals(listOf("addon-b", "monochrome", "addon-a"), order())
    }

    @Test fun onlyWhatMayBeAskedNow() {
        settings.setMonochrome(false)
        assertEquals(listOf("addon-a", "addon-b"), order())
        metered = true
        assertEquals(listOf("addon-a"), order())
        settings.setAddOn(settings.addOns.value.first().copy(on = false))
        assertEquals(emptyList<String>(), order())
        metered = false
        assertEquals(listOf("addon-b"), order())
    }

    @Test fun aRemovedAddOnKeepsItsName() {
        settings.removeAddOn("a")
        assertEquals("Box A · removed add-on", addOns.label("a"))
        assertEquals("Box B · add-on", addOns.label("b"))
        assertEquals("Removed add-on", originName("addon-zzz", "", "", addOns::label))
    }

    @Test fun summaryAndStatusInPlainWords() {
        assertEquals("FLAC from Monochrome · On", losslessSummary(true, emptyList()))
        assertEquals("FLAC from Monochrome and 2 add-ons · 3 on", losslessSummary(true, settings.addOns.value))
        val a = settings.addOns.value.first()
        assertEquals("Not answering · tries again in 8 min", addOnStatusText(a, AddOnStatus.NotAnswering(8 * 60_000L), false, 1L).first)
        assertEquals("Waiting for Wi-Fi", addOnStatusText(a.copy(wifiOnly = true), AddOnStatus.Working, true, 0L).first)
        assertEquals("Off", addOnStatusText(a.copy(on = false), AddOnStatus.Working, false, 0L).first)
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "22nd"), listOf(1, 2, 3, 4, 11, 22).map(::ordinal))
    }

    @Test fun aRestoredListGetsTheChecksOfAddingByHand() {
        val prefs = MemoryPrefs()
        prefs.edit().putString(Settings.ADD_ONS, """[
            {"key":"ok","base":"https://ok.example","name":"Ok"},
            {"key":"home","base":"http://192.168.1.9:8080","name":"Home"},
            {"key":"plain","base":"http://evil.example","name":"Plain"},
            {"key":"../x","base":"https://x.example","name":"Bad key"}
        ]""").apply()
        assertEquals(listOf("ok", "home"), Settings(prefs).addOns.value.map { it.key })
    }
}
