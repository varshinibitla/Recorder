package com.example.recorder.di

import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.db.SessionDao
import com.example.recorder.data.db.SummaryDao
import com.example.recorder.data.db.TranscriptDao
import com.example.recorder.data.repo.RecordingRepository
import com.example.recorder.data.repo.SessionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
	@Provides
	@Singleton
	fun provideRecordingRepository(sessionDao: SessionDao, chunkDao: ChunkDao): RecordingRepository =
		RecordingRepository(sessionDao, chunkDao)

	@Provides
	@Singleton
	fun provideSessionRepository(sessionDao: SessionDao, transcriptDao: TranscriptDao, summaryDao: SummaryDao): SessionRepository =
		SessionRepository(sessionDao, transcriptDao, summaryDao)
}
