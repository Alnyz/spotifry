package com.spotifry.music.player

import kotlinx.coroutines.delay
import kotlin.math.ln
import kotlin.math.exp

/** Where the badge show takes the playing song: muffled and a little quieter. */
val MUFFLED = Voice(0.7f, FILTER_LOWPASS, 400f)
private val OPEN = Voice(1f, FILTER_OFF, 0f)
/** The low-pass starts from here, above hearing, so the sweep down has no jump. */
private const val TOP_HZ = 20_000f

/**
 * The badge show's dip: [set] (true) sweeps the song down to [MUFFLED] over 150 ms, (false) opens it back within 80 ms.
 * Nothing happens while [busy] (two songs overlapping own the filter); opening always runs, so the song is never left muffled.
 */
class Muffle(private val apply: (Voice) -> Unit, private val busy: () -> Boolean) {
    var voice = OPEN; private set

    suspend fun set(on: Boolean) {
        if (on && busy()) return
        val from = voice
        val to = if (on) MUFFLED else OPEN
        if (from == to) return
        val steps = if (on) 9 else 5
        for (i in 1..steps) {
            val k = i.toFloat() / steps
            voice = if (i == steps) to else between(from, to, k)
            apply(voice)
            if (i < steps) delay(16)
        }
    }

    private fun between(a: Voice, b: Voice, k: Float): Voice {
        val ha = if (a.mode == FILTER_LOWPASS) a.hz else TOP_HZ
        val hb = if (b.mode == FILTER_LOWPASS) b.hz else TOP_HZ
        return Voice(a.gain + (b.gain - a.gain) * k, FILTER_LOWPASS, exp(ln(ha) + (ln(hb) - ln(ha)) * k))
    }
}
