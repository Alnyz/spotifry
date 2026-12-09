package com.spotifry.music.data.source.youtube

import io.ktor.client.HttpClient

/** Darwin on iPhone, OkHttp on the JVM. Redirects are followed (Ktor's default). */
expect fun newHttpClient(): HttpClient
