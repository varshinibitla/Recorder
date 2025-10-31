package com.example.recorder.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.recorder.R

class NotificationHelper(private val context: Context) {
	companion object {
		const val CHANNEL_ID = "recorder_channel"
		const val NOTIFICATION_ID = 10
	}

	fun ensureChannel() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val channel = NotificationChannel(
				CHANNEL_ID,
				context.getString(R.string.notification_channel_name),
				NotificationManager.IMPORTANCE_LOW
			).apply {
				description = context.getString(R.string.notification_channel_desc)
				lightColor = Color.RED
				setShowBadge(false)
			}
			val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
			nm.createNotificationChannel(channel)
		}
	}

	fun base(status: String, elapsedText: String, actions: List<NotificationCompat.Action> = emptyList()): Notification {
		return NotificationCompat.Builder(context, CHANNEL_ID)
			.setSmallIcon(android.R.drawable.presence_audio_online)
			.setContentTitle("Recording")
			.setContentText("$status  •  $elapsedText")
			.setStyle(NotificationCompat.BigTextStyle().bigText("$status  •  $elapsedText"))
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.apply { actions.forEach { addAction(it) } }
			.build()
	}
}

