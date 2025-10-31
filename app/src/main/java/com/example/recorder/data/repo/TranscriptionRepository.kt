package com.example.recorder.data.repo

import com.example.recorder.data.api.TranscriptionApi
import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.db.TranscriptDao
import com.example.recorder.data.model.Transcript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

class TranscriptionRepository @Inject constructor(
    private val transcriptionApi: TranscriptionApi,
    private val transcriptDao: TranscriptDao,
    private val chunkDao: ChunkDao
) {

    suspend fun transcribeChunk(chunkId: Long) {
        withContext(Dispatchers.IO) {
            val chunk = chunkDao.getById(chunkId).first() ?: return@withContext
            val audioData = File(chunk.filePath).readBytes()
            val transcriptText = transcriptionApi.transcribe(audioData)
            val transcript = Transcript(
                sessionId = chunk.sessionId,
                fullText = transcriptText,
                createdAtEpochMs = System.currentTimeMillis()
            )
            transcriptDao.insert(transcript)
        }
    }
}
