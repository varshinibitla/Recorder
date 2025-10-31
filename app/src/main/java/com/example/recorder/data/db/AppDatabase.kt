package com.example.recorder.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.recorder.data.model.Chunk
import com.example.recorder.data.model.Session
import com.example.recorder.data.model.Summary
import com.example.recorder.data.model.Transcript

@Database(
	entities = [Session::class, Chunk::class, Transcript::class, Summary::class],
	version = 1,
	exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
	abstract fun sessionDao(): SessionDao
	abstract fun chunkDao(): ChunkDao
	abstract fun transcriptDao(): TranscriptDao
	abstract fun summaryDao(): SummaryDao
}

