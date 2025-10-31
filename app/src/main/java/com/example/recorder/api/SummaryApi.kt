package com.example.recorder.api

import javax.inject.Inject

interface SummaryApi {
	suspend fun generateSummary(transcript: String): SummaryResponse
}

data class SummaryResponse(
	val title: String,
	val summary: String,
	val actionItems: List<String>,
	val keyPoints: List<String>
)

class MockSummaryApi @Inject constructor() : SummaryApi {
	override suspend fun generateSummary(transcript: String): SummaryResponse {
		val title = transcript.split(' ').take(5).joinToString(" ").ifBlank { "Meeting Summary" }
		return SummaryResponse(
			title = title,
			summary = "This is a generated summary for the conversation.",
			actionItems = listOf("Follow up with client", "Share notes", "Schedule next call"),
			keyPoints = listOf("Deadline discussed", "Budget agreed", "Risks identified")
		)
	}
}

