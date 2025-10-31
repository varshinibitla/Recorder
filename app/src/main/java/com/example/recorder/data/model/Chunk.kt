package com.example.recorder.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
	tableName = "chunks",
	indices = [Index(value = ["sessionId", "indexInSession"], unique = true)]
)
data class Chunk(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val sessionId: Long,
	val indexInSession: Int,
	val filePath: String,
	val startMs: Long,
	val endMs: Long,
	val uploaded: Boolean = false,
	val transcriptText: String? = null,
	val error: String? = null
)

