package com.example.recorder.data.api

import com.example.recorder.data.model.Summary
import kotlinx.coroutines.delay

class MockSummaryApi : SummaryApi() {

    override suspend fun generateSummary(transcript: String): Summary {
        // Simulate network latency
        delay(1000)
        return Summary(
            sessionId = 0L, // Dummy value
            title = "Mock Summary Title from Mock API",
            summary = "This is a mock summary from the mock API.",
            actionItems = listOf("Action Item 1", "Action Item 2"),
            keyPoints = listOf("Key Point 1", "Key Point 2"),
            createdAtEpochMs = System.currentTimeMillis() // Dummy value
        )
    }
}
