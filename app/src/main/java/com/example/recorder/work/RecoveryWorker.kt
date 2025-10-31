package com.example.recorder.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

@HiltWorker
class RecoveryWorker @AssistedInject constructor(
	@Assisted appContext: Context,
	@Assisted params: WorkerParameters
) : CoroutineWorker(appContext, params) {
	override suspend fun doWork(): Result {
		val base = File(applicationContext.filesDir, "chunks")
		if (!base.exists()) return Result.success()
		base.listFiles()?.forEach { sessionDir ->
			if (sessionDir.isDirectory) {
				sessionDir.listFiles { f -> f.extension.equals("wav", true) }?.forEach { wav ->
					WavRepair.tryRepair(wav)
				}
			}
		}
		return Result.success()
	}
}

