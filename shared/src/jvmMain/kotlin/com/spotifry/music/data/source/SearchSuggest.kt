package com.spotifry.music.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** What the search box offers while typing: search words, the artist that matches best, and songs. [plays] is "1.5B plays" by song id. */
data class Suggestions(val words: List<String> = emptyList(), val artist: PageLink? = null, val artistLine: String = "", val songs: List<Song> = emptyList(), val plays: Map<String, String> = emptyMap()) {
    val isEmpty get() = words.isEmpty() && artist == null && songs.isEmpty()
}

/** YouTube Music's own suggestions, one request per pause in typing. Any failure is just no suggestions. */
class SearchSuggest(private val client: OkHttpClient) {
    suspend fun get(query: String): Suggestions = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Suggestions()
        val body = JSONObject().put("context", JSONObject().put("client", JSONObject(CLIENT))).put("input", query).toString()
        val req = Request.Builder().url("https://music.youtube.com/youtubei/v1/music/get_search_suggestions?prettyPrint=false")
            .header("Origin", "https://music.youtube.com").post(body.toRequestBody("application/json".toMediaType())).build()
        try {
            client.newCall(req).execute().use { if (it.isSuccessful) parseSuggestions(it.body!!.string()) else Suggestions() }
        } catch (e: java.io.IOException) {
            Suggestions()
        } catch (e: org.json.JSONException) {
            Suggestions()
        }
    }

    private companion object {
        const val CLIENT = """{"clientName":"WEB_REMIX","clientVersion":"1.20241211.01.00","hl":"en","gl":"US"}"""
    }
}

private fun JSONObject.path(vararg keys: String): JSONObject? = keys.fold(this as JSONObject?) { o, k -> o?.optJSONObject(k) }
private fun runs(o: JSONObject?): List<String> = o?.optJSONArray("runs")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).optString("text") } }.orEmpty()
private fun JSONArray?.objects(): List<JSONObject> = this?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }.orEmpty()

/** The first value under [key] anywhere in [o]. */
private fun findKey(o: Any?, key: String): Any? = when (o) {
    is JSONObject -> if (o.has(key)) o.get(key) else o.keys().asSequence().firstNotNullOfOrNull { findKey(o.get(it), key) }
    is JSONArray -> (0 until o.length()).firstNotNullOfOrNull { findKey(o.get(it), key) }
    else -> null
}

/** Words come in one section, artists, songs, albums and videos in the next; only the first artist and the songs are kept. */
fun parseSuggestions(json: String): Suggestions {
    val items = JSONObject(json).optJSONArray("contents").objects().flatMap { it.path("searchSuggestionsSectionRenderer")?.optJSONArray("contents").objects() }
    val words = items.mapNotNull { it.path("searchSuggestionRenderer")?.let { r -> runs(r.optJSONObject("suggestion")).joinToString("").ifBlank { null } } }
    var artist: PageLink? = null
    var artistLine = ""
    val songs = ArrayList<Song>()
    val plays = HashMap<String, String>()
    for (it in items) {
        val r = it.optJSONObject("musicResponsiveListItemRenderer") ?: continue
        val cols = r.optJSONArray("flexColumns").objects().map { c -> runs(c.path("musicResponsiveListItemFlexColumnRenderer", "text")) }
        val name = cols.getOrNull(0)?.joinToString("").orEmpty()
        if (name.isBlank()) continue
        val sub = cols.getOrNull(1).orEmpty().filter { s -> s.isNotBlank() && s.trim() != "•" }
        val thumb = r.path("thumbnail", "musicThumbnailRenderer", "thumbnail")?.optJSONArray("thumbnails").objects().lastOrNull()?.optString("url")
        val browse = r.path("navigationEndpoint", "browseEndpoint")
        val pageType = browse?.let { b -> findKey(b, "pageType") as? String }
        when {
            (pageType == "MUSIC_PAGE_TYPE_ARTIST" || browse?.optString("browseId")?.startsWith("UC") == true) && artist == null -> {
                artist = PageLink(SearchType.ARTISTS, "https://www.youtube.com/channel/${browse.optString("browseId")}", name, "", thumb)
                artistLine = sub.joinToString(" · ")
            }
            sub.firstOrNull() == "Song" -> {
                val id = findKey(r, "videoId") as? String ?: continue
                songs += Song(id, name, sub.getOrNull(1).orEmpty(), 0, thumb ?: "https://i.ytimg.com/vi/$id/mqdefault.jpg")
                sub.getOrNull(2)?.let { p -> plays[id] = p }
            }
        }
    }
    return Suggestions(words, artist, artistLine, songs, plays)
}
