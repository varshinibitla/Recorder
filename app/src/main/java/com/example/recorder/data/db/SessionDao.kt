package com.example.recorder.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.recorder.data.model.Session
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
	@Insert(onConflict = OnConflictStrategy.REPLACE)
	suspend fun insert(session: Session): Long

	@Update
	suspend fun update(session: Session)

	@Query("SELECT * FROM sessions ORDER BY startedAtEpochMs DESC")
	fun getAll(): Flow<List<Session>>

	@Query("SELECT * FROM sessions WHERE id = :id")
	fun getById(id: Long): Flow<Session?>

	@Query("SELECT * FROM sessions WHERE status = 'ACTIVE' OR status = 'PAUSED' ORDER BY startedAtEpochMs DESC LIMIT 1")
	fun getLatestOngoing(): Flow<Session?>
}

