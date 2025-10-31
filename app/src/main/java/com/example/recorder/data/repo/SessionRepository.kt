
package com.example.recorder.data.repo

import com.example.recorder.data.db.SessionDao
import com.example.recorder.data.db.SummaryDao
import com.example.recorder.data.db.TranscriptDao
import com.example.recorder.data.model.Session
import com.example.recorder.data.model.SessionStatus
import com.example.recorder.data.model.Summary
import com.example.recorder.data.model.Transcript
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SessionRepository @Inject constructor(
    private val sessionDao: SessionDao,
    private val transcriptDao: TranscriptDao,
    private val summaryDao: SummaryDao
) {
    fun getSessions(): Flow<List<Session>> = sessionDao.getAll()
    fun getSession(id: Long): Flow<Session?> = sessionDao.getById(id)
    fun latestTranscript(sessionId: Long): Flow<Transcript?> = transcriptDao.getBySessionId(sessionId)
    fun summary(sessionId: Long): Flow<Summary?> = summaryDao.forSession(sessionId)

    suspend fun createNewSession(): Long {
        val newSession = Session(startedAtEpochMs = System.currentTimeMillis(), title = "New Recording", status = SessionStatus.ACTIVE)
        return sessionDao.insert(newSession)
    }

    suspend fun createProcessingTranscript(sessionId: Long) {
        val transcript = Transcript(
            sessionId = sessionId,
            fullText = "Mock Transcript",
            createdAtEpochMs = System.currentTimeMillis()
        )
        transcriptDao.insert(transcript)
    }
}
