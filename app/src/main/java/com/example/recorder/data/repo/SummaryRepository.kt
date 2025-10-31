package com.example.recorder.data.repo

import com.example.recorder.data.api.SummaryApi
import com.example.recorder.data.db.SummaryDao
import com.example.recorder.data.db.TranscriptDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SummaryRepository @Inject constructor(
    private val summaryApi: SummaryApi,
    private val summaryDao: SummaryDao,
    private val transcriptDao: TranscriptDao
) {

    suspend fun generateSummary(sessionId: Long) {
        withContext(Dispatchers.IO) {
            val transcripts = transcriptDao.getAllForSession(sessionId).first()
            val fullTranscript = transcripts.joinToString("\n") { it.fullText }
            val summary = summaryApi.generateSummary(fullTranscript)
            summaryDao.insert(summary.copy(sessionId = sessionId))
        }
    }
}
