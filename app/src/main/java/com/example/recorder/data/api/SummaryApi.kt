package com.example.recorder.data.api

import com.example.recorder.data.model.Summary
import kotlinx.coroutines.delay

open class SummaryApi {

    open suspend fun generateSummary(transcript: String): Summary {
        // Simulate network latency
        delay(2000)
        return Summary(
            sessionId = 0L, // Dummy value
            title = "Summary Title",
            summary = "This is a summary.",
            actionItems = listOf("Action Item 1", "Action Item 2"),
            keyPoints = listOf("Key Point 1", "Key Point 2"),
            createdAtEpochMs = System.currentTimeMillis() // Dummy value
        )
    }
}
