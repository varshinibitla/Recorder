package com.example.recorder.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
	tableName = "summaries",
	indices = [Index(value = ["sessionId"], unique = true)]
)
data class Summary(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val sessionId: Long,
	val title: String,
	val summary: String,
	val actionItems: List<String>,
	val keyPoints: List<String>,
	val status: SummaryStatus = SummaryStatus.COMPLETED,
	val createdAtEpochMs: Long
)

enum class SummaryStatus { PENDING, IN_PROGRESS, COMPLETED, FAILED }

