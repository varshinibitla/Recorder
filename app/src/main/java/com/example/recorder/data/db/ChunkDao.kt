package com.example.recorder.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.recorder.data.model.Chunk
import kotlinx.coroutines.flow.Flow

@Dao
interface ChunkDao {
	@Insert(onConflict = OnConflictStrategy.REPLACE)
	suspend fun insert(chunk: Chunk): Long

	@Update
	suspend fun update(chunk: Chunk)

	@Query("SELECT * FROM chunks WHERE id = :id")
	fun getById(id: Long): Flow<Chunk?>

	@Query("SELECT * FROM chunks WHERE sessionId = :sessionId ORDER BY indexInSession ASC")
	fun getChunksForSession(sessionId: Long): Flow<List<Chunk>>

	@Query("SELECT * FROM chunks WHERE sessionId = :sessionId ORDER BY indexInSession ASC")
	suspend fun getChunksForSessionOnce(sessionId: Long): List<Chunk>

	@Query("SELECT * FROM chunks WHERE uploaded = 0 ORDER BY sessionId ASC, indexInSession ASC")
	fun getPendingUploads(): Flow<List<Chunk>>

	@Query("SELECT * FROM chunks WHERE uploaded = 0 ORDER BY sessionId ASC, indexInSession ASC")
	suspend fun listPendingUploads(): List<Chunk>

	@Query("UPDATE chunks SET uploaded = 1, transcriptText = :transcript WHERE id = :chunkId")
	suspend fun markUploadedWithTranscript(chunkId: Long, transcript: String)
}

