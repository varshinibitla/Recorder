package com.example.recorder.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
	tableName = "transcripts",
	indices = [Index(value = ["sessionId"])]
)
data class Transcript(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val sessionId: Long,
	val fullText: String,
	val createdAtEpochMs: Long
)

