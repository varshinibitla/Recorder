package com.example.recorder.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.repo.TranscriptionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class ProcessPendingChunksWorker @AssistedInject constructor(
	@Assisted appContext: Context,
	@Assisted params: WorkerParameters,
	private val chunkDao: ChunkDao,
	private val transcriptionRepository: TranscriptionRepository
) : CoroutineWorker(appContext, params) {
	override suspend fun doWork(): Result {
		val pending = chunkDao.listPendingUploads()
		if (pending.isEmpty()) return Result.success()

		pending.forEach { chunk ->
			runCatching { transcriptionRepository.transcribeChunk(chunk.id) }
				.onFailure { return Result.retry() }
		}

		return Result.success()
	}

	companion object {
		const val UNIQUE_NAME = "process_pending_chunks"
		fun enqueue(context: Context) {
			val req = OneTimeWorkRequestBuilder<ProcessPendingChunksWorker>()
				.setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
				.build()
			WorkManager.getInstance(context).enqueueUniqueWork(
				UNIQUE_NAME,
				ExistingWorkPolicy.APPEND_OR_REPLACE,
				req
			)
		}
	}
}
