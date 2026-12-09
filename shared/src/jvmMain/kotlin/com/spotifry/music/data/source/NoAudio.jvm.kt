package com.spotifry.music.data.source

actual class NoAudioException actual constructor(message: String) : java.io.FileNotFoundException(message)
