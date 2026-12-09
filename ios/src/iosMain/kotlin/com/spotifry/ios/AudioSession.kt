package com.spotifry.ios

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.setActive
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
object AudioSession {
    private var active = false

    /** Plays through the silent switch and with the screen off; asked for before the first play. */
    fun activate() {
        if (active) return
        val s = AVAudioSession.sharedInstance()
        s.setCategory(AVAudioSessionCategoryPlayback, null)
        s.setActive(true, null)
        active = true
    }

    /** A call or alarm pauses the song; when it ends and the system says so, it carries on. */
    fun observeInterruptions(player: Player) {
        var wasPlaying = false
        NSNotificationCenter.defaultCenter.addObserverForName(AVAudioSessionInterruptionNotification, null, NSOperationQueue.mainQueue) { n ->
            val info = n?.userInfo ?: return@addObserverForName
            val type = (info[AVAudioSessionInterruptionTypeKey] as? NSNumber)?.unsignedLongValue
            if (type == AVAudioSessionInterruptionTypeBegan) {
                wasPlaying = player.state.value.playing
                if (wasPlaying) player.toggle()
            } else {
                val opts = (info[AVAudioSessionInterruptionOptionKey] as? NSNumber)?.unsignedLongValue ?: 0uL
                if (wasPlaying && opts and AVAudioSessionInterruptionOptionShouldResume != 0uL && !player.state.value.playing) player.toggle()
                wasPlaying = false
            }
        }
    }
}
