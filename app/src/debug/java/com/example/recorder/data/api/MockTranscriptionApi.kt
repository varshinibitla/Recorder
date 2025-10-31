package com.example.recorder.data.api

import kotlinx.coroutines.delay

class MockTranscriptionApi : TranscriptionApi() {

    override suspend fun transcribe(audioChunk: ByteArray): String {
        // Simulate network latency
        delay(500)
        return "This is a mock transcript from the mock API."
    }
}
