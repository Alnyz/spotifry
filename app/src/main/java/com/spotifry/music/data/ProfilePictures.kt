package com.spotifry.music.data

import android.graphics.Bitmap
import java.io.File
import kotlin.math.min

/** The profile photo and banner the user chose: JPEGs in [dir], named in settings. */
class ProfilePictures(private val dir: File) {
    /** The file for a stored name, or null when none is set or the file is gone (e.g. restored from a backup on another phone). */
    fun file(name: String): File? = name.takeIf { it.isNotEmpty() }?.let { File(dir, it) }?.takeIf { it.exists() }

    /** Keeps [bitmap] as a new [kind] ("photo" or "banner") picture and returns the name to store. */
    fun save(kind: String, bitmap: Bitmap): String {
        dir.mkdirs()
        val name = "$kind-${System.currentTimeMillis()}.jpg"
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return name
    }

    fun delete(name: String) { if (name.isNotEmpty()) File(dir, name).delete() }
}

/** The centre of this picture cut to 2:1, shrunk so the long side is at most 1600 px. */
fun Bitmap.bannerCrop(): Bitmap {
    val h = min(height, width / 2)
    val w = h * 2
    val cut = Bitmap.createBitmap(this, (width - w) / 2, (height - h) / 2, w, h)
    return if (w > 1600) Bitmap.createScaledBitmap(cut, 1600, 800, true) else cut
}
