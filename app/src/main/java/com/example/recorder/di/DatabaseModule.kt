package com.example.recorder.di

import android.content.Context
import androidx.room.Room
import com.example.recorder.data.db.AppDatabase
import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.db.SessionDao
import com.example.recorder.data.db.SummaryDao
import com.example.recorder.data.db.TranscriptDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
	@Provides
	@Singleton
	fun provideDb(@ApplicationContext context: Context): AppDatabase =
		Room.databaseBuilder(context, AppDatabase::class.java, "recorder.db").build()

	@Provides
	fun provideSessionDao(db: AppDatabase): SessionDao = db.sessionDao()

	@Provides
	fun provideChunkDao(db: AppDatabase): ChunkDao = db.chunkDao()

	@Provides
	fun provideTranscriptDao(db: AppDatabase): TranscriptDao = db.transcriptDao()

	@Provides
	fun provideSummaryDao(db: AppDatabase): SummaryDao = db.summaryDao()
}

