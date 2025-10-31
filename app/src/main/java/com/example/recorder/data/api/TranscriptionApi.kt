package com.example.recorder.data.api

import kotlinx.coroutines.delay

open class TranscriptionApi {

    open suspend fun transcribe(audioChunk: ByteArray): String {
        // Simulate network latency
        delay(1000)
        return "This is a transcript for the provided audio chunk."
    }
}
