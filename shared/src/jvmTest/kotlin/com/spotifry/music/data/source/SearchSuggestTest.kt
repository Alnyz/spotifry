package com.spotifry.music.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSuggestTest {
    // YouTube Music's answer for "bon jo" on 2026-12-17, with tracking and menus cut out
    private val reply = javaClass.getResource("/suggest-bon-jo.json")!!.readText()

    @Test fun wordsArtistAndSongsComeOutOfOneAnswer() {
        val s = parseSuggestions(reply)
        assertEquals(listOf("bon jovi", "bon jovi always", "bon jovi bed of roses", "bon jovi it's my life", "bon jovi livin on a prayer", "bon jovi full album"), s.words)
        assertEquals("Bon Jovi", s.artist?.name)
        assertEquals(SearchType.ARTISTS, s.artist?.type)
        assertEquals("https://www.youtube.com/channel/UCCL-yoaPLR-7bxZM1xlcQcQ", s.artist?.url)
        assertEquals("52.9M monthly audience", s.artistLine)
        assertEquals(listOf("Always", "Bed Of Roses", "It's My Life", "Livin' On A Prayer"), s.songs.map { it.title })
        assertTrue(s.songs.all { it.artist == "Bon Jovi" && it.id.length == 11 })
        assertEquals("1.5B plays", s.plays[s.songs[0].id])
    }

    @Test fun anAnswerWithNothingInItIsEmpty() {
        assertTrue(parseSuggestions("{}").isEmpty)
    }
}
