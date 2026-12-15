package com.spotifry.music.data

/** The frames that can go around the profile photo. [decorated] ones carry a picture; [moves] ones animate. */
enum class FrameId(val id: String, val label: String, val decorated: Boolean, val moves: Boolean) {
    NONE("none", "None", false, false),
    SUNSET("sunset", "Sunset", false, false),
    DOUBLE("double", "Double", false, false),
    GOLD("gold", "Gold", false, false),
    HALO("halo", "Halo", false, true),
    HEADPHONES("headphones", "Headphones", true, false),
    NOTES("notes", "Notes", true, false),
    VINYL("vinyl", "Vinyl", true, true),
    WAVES("waves", "Waves", true, true),
    FIRE("fire", "Fire", true, true),
    NIGHT("night", "Night", true, true),
}

fun frameOf(id: String): FrameId = FrameId.entries.firstOrNull { it.id == id } ?: FrameId.NONE
