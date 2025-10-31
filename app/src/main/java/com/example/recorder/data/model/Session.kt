package com.example.recorder.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class Session(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val startedAtEpochMs: Long,
	val endedAtEpochMs: Long? = null,
	val status: SessionStatus = SessionStatus.ACTIVE,
	val title: String? = null
)
