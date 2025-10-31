package com.example.recorder.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.recorder.data.api.SummaryApi
import com.example.recorder.data.db.SummaryDao
import com.example.recorder.data.db.TranscriptDao
import com.example.recorder.data.model.Summary
import com.example.recorder.data.model.SummaryStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class SummaryWorker @AssistedInject constructor(
	@Assisted appContext: Context,
	@Assisted params: WorkerParameters,
	private val transcriptDao: TranscriptDao,
	private val summaryDao: SummaryDao,
	private val summaryApi: SummaryApi
) : CoroutineWorker(appContext, params) {
	override suspend fun doWork(): Result {
		val sessionId = inputData.getLong(KEY_SESSION_ID, -1L)
		if (sessionId == -1L) return Result.failure()
		val transcript = transcriptDao.getBySessionId(sessionId).first()?.fullText ?: return Result.retry()

		val summaryId = summaryDao.insert(
			Summary(
				sessionId = sessionId,
				title = "",
				summary = "Generating summary...",
				actionItems = emptyList(),
				keyPoints = emptyList(),
				status = SummaryStatus.IN_PROGRESS,
				createdAtEpochMs = System.currentTimeMillis()
			)
		)

		val resp = runCatching { summaryApi.generateSummary(transcript) }.getOrElse { return Result.retry() }
		summaryDao.update(
			Summary(
				id = summaryId,
				sessionId = sessionId,
				title = resp.title,
				summary = resp.summary,
				actionItems = resp.actionItems,
				keyPoints = resp.keyPoints,
				status = SummaryStatus.COMPLETED,
				createdAtEpochMs = System.currentTimeMillis()
			)
		)
		return Result.success()
	}

	companion object {
		private const val KEY_SESSION_ID = "session_id"
		const val UNIQUE_PREFIX = "summary_session_"
		fun enqueue(context: Context, sessionId: Long) {
			val data = Data.Builder().putLong(KEY_SESSION_ID, sessionId).build()
			val req = OneTimeWorkRequestBuilder<SummaryWorker>().setInputData(data).build()
			WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_PREFIX + sessionId, ExistingWorkPolicy.REPLACE, req)
		}
	}
}
