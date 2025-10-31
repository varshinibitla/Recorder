package com.example.recorder.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.recorder.data.model.Transcript
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {
	@Insert(onConflict = OnConflictStrategy.REPLACE)
	suspend fun insert(transcript: Transcript): Long

	@Query("SELECT * FROM transcripts WHERE sessionId = :sessionId")
	fun getBySessionId(sessionId: Long): Flow<Transcript?>

	@Query("SELECT * FROM transcripts WHERE sessionId = :sessionId ORDER BY createdAtEpochMs ASC")
	fun getAllForSession(sessionId: Long): Flow<List<Transcript>>
}

