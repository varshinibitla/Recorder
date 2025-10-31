package com.example.recorder.recording

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.recorder.work.ProcessPendingChunksWorker
import com.example.recorder.work.RecoveryWorker

class BootReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent?) {
		if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
			WorkManager.getInstance(context).enqueueUniqueWork(
				"wav_recovery",
				ExistingWorkPolicy.REPLACE,
				OneTimeWorkRequestBuilder<RecoveryWorker>().build()
			)
			ProcessPendingChunksWorker.enqueue(context)
		}
	}
}
