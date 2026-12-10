package com.spotifry.music.data

import com.spotifry.music.data.source.Song
import com.spotifry.music.data.source.isLocal
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Short playlist links: a playlist is stored on the share server and sent as one link with a 7-character code. */
object PlaylistLink {
    const val BASE = "https://spotifry.alnyz-co.workers.dev"

    /** [left] is how many phone files were left out of the link. */
    data class Made(val link: String, val left: Int)

    private val inText = Regex("(?:https?://)?" + Regex.escape(BASE.substringAfter("://")) + "/([0-9a-zA-Z]{7})(?![0-9a-zA-Z])")

    fun codeIn(text: String): String? = inText.find(text)?.groupValues?.get(1)

    suspend fun make(client: OkHttpClient, name: String, songs: List<Song>, base: String = BASE): Made {
        val (phone, linkable) = songs.partition { it.isLocal }
        require(linkable.isNotEmpty()) { "None of these songs have a link." }
        val body = buildJsonObject {
            put("name", name)
            put("songs", buildJsonArray {
                linkable.forEach { add(buildJsonObject { put("id", it.id); put("title", it.title); put("artist", it.artist) }) }
            })
        }.toString().toRequestBody("application/json".toMediaType())
        val code = withContext(Dispatchers.IO) {
            client.newCall(Request.Builder().url("$base/api/lists").post(body).build()).execute().use {
                if (!it.isSuccessful) throw IOException("The share server answered ${it.code}.")
                Json.parseToJsonElement(it.body!!.string()).jsonObject["code"]!!.jsonPrimitive.content
            }
        }
        return Made("$base/$code", phone.size)
    }

    suspend fun open(client: OkHttpClient, code: String, base: String = BASE): ShareText.Shared? = try {
        withContext(Dispatchers.IO) {
            client.newCall(Request.Builder().url("$base/api/lists/$code").build()).execute().use {
                if (!it.isSuccessful) return@use null
                val json = Json.parseToJsonElement(it.body!!.string()).jsonObject
                val songs = json["songs"]!!.jsonArray.map { s ->
                    val o = s.jsonObject
                    val id = o["id"]!!.jsonPrimitive.content
                    Song(id, o["title"]!!.jsonPrimitive.content, o["artist"]!!.jsonPrimitive.content, 0, "https://i.ytimg.com/vi/$id/mqdefault.jpg")
                }
                ShareText.Shared(json["name"]!!.jsonPrimitive.content, songs, 0)
            }
        }
    } catch (e: CancellationException) { throw e
    } catch (e: Exception) { null } // any failure (network, bad body) reads as "no such playlist"

    fun message(name: String, count: Int, made: Made) = buildString {
        append("$name · $count ${if (count == 1) "song" else "songs"}\n${made.link}")
        when (made.left) {
            0 -> {}
            1 -> append("\n1 song on your phone isn't in the link.")
            else -> append("\n${made.left} songs on your phone aren't in the link.")
        }
    }
}
