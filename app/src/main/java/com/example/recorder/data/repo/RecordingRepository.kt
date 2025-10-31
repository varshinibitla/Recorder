package com.example.recorder.data.repo

import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.db.SessionDao
import com.example.recorder.data.model.Session
import com.example.recorder.data.model.SessionStatus
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class RecordingRepository @Inject constructor(
	private val sessionDao: SessionDao,
	private val chunkDao: ChunkDao
) {
	suspend fun startNewSession(title: String? = null): Long {
		return sessionDao.insert(
			Session(
				startedAtEpochMs = System.currentTimeMillis(),
				title = title
			)
		)
	}

	suspend fun updateSessionStatus(sessionId: Long, status: SessionStatus) {
		val session = sessionDao.getById(sessionId).first() ?: return
		sessionDao.update(session.copy(status = status))
	}

	suspend fun completeSession(sessionId: Long) {
		val session = sessionDao.getById(sessionId).first() ?: return
		sessionDao.update(session.copy(endedAtEpochMs = System.currentTimeMillis(), status = SessionStatus.COMPLETED))
	}
}

