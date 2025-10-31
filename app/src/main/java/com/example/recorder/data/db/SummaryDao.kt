package com.example.recorder.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.recorder.data.model.Summary
import kotlinx.coroutines.flow.Flow

@Dao
interface SummaryDao {
	@Insert(onConflict = OnConflictStrategy.REPLACE)
	suspend fun insert(summary: Summary): Long

	@Update
	suspend fun update(summary: Summary)

	@Query("SELECT * FROM summaries WHERE sessionId = :sessionId LIMIT 1")
	fun forSession(sessionId: Long): Flow<Summary?>
}

