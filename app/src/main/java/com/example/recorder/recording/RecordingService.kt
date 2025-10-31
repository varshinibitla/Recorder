@file:Suppress("DEPRECATION")

package com.example.recorder.recording

import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.model.SessionStatus
import com.example.recorder.data.repo.RecordingRepository
import com.example.recorder.recording.audio.AudioRecorder
import com.example.recorder.recording.audio.Chunker
import com.example.recorder.util.Storage
import com.example.recorder.work.ProcessPendingChunksWorker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService : Service() {
	private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
	@Inject
	lateinit var recordingRepository: RecordingRepository
	@Inject lateinit var chunkDao: ChunkDao

	private lateinit var notifications: NotificationHelper
	private var tickJob: Job? = null
	private var startedAt: Long = 0L
	private var status: String = "Recording"
	private var statusDetail: String? = null

	private var audioJob: Job? = null
	private var sessionId: Long = -1

	private var audioManager: AudioManager? = null
	private var telephonyManager: TelephonyManager? = null

	private var focusListener: AudioManager.OnAudioFocusChangeListener? = null
	private var audioFocusRequest: AudioFocusRequest? = null
	private var deviceCallback: AudioDeviceCallback? = null

	private var pausedByCall: Boolean = false
	private var pausedByFocusLoss: Boolean = false

	override fun onCreate() {
		super.onCreate()
		notifications = NotificationHelper(this)
		notifications.ensureChannel()
		audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
		telephonyManager = getSystemService(TELEPHONY_SERVICE) as TelephonyManager
		registerCallState()
		registerDeviceCallback()
	}

	override fun onDestroy() {
		unregisterCallState()
		unregisterDeviceCallback()
		serviceScope.cancel()
		super.onDestroy()
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		when (intent?.action) {
			ACTION_START -> {
				val providedSessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
				serviceScope.launch { startRecording(providedSessionId) }
			}
			ACTION_PAUSE -> pauseRecording(reason = null)
			ACTION_RESUME -> resumeRecording()
			ACTION_STOP -> stopRecording()
		}
		return START_STICKY
	}

	private suspend fun startRecording(providedSessionId: Long = -1L) {
		if (audioJob != null) return
		if (!Storage.hasEnoughSpace(this, 100L * 1024L * 1024L)) {
			status = "Recording stopped - Low storage"
			statusDetail = null
			startForeground(
				NotificationHelper.NOTIFICATION_ID,
				notifications.base(status, "00:00", listOf(stopAction()))
			)
			stopSelf()
			return
		}

		startedAt = System.currentTimeMillis()
		status = "Recording"
		statusDetail = null
		startForeground(
			NotificationHelper.NOTIFICATION_ID,
			notifications.base(statusText(), elapsedText(), listOf(stopAction(), pauseAction()))
		)
		startTicker()

		sessionId = if (providedSessionId != -1L) providedSessionId else recordingRepository.startNewSession()
		recordingRepository.updateSessionStatus(sessionId, SessionStatus.RECORDING)

		val audioRecorder = AudioRecorder(sampleRate = 16000)
		val chunker = Chunker(this, chunkDao, sessionId, serviceScope)
		chunker.onSilence10s = {
			serviceScope.launch { // Ensure UI updates are on the main thread
				statusDetail = "No audio detected - Check microphone"
				updateForeground(currentActions())
			}
		}

		audioJob = serviceScope.launch(Dispatchers.IO) @androidx.annotation.RequiresPermission(
            android.Manifest.permission.RECORD_AUDIO
        ) {
			chunker.start()
			try {
				audioRecorder.start().collect { pcm ->
					if (!Storage.hasEnoughSpace(this@RecordingService, 30L * 1024L * 1024L)) {
						launch(Dispatchers.Main) {
							status = "Recording stopped - Low storage"
							statusDetail = null
							updateForeground(listOf(stopAction()))
							stopSelf()
						}
						cancel()
						return@collect
					}
					chunker.onPcm(pcm)
				}
			} finally {
				chunker.stop()
			}
		}

		requestAudioFocus()
	}

	private fun pauseRecording(reason: String?) {
		status = "Paused"
		statusDetail = reason
		stopTicker()
		audioJob?.cancel()
		audioJob = null
		abandonAudioFocus()
		updateForeground(listOf(resumeAction(), stopAction()))
		serviceScope.launch { recordingRepository.updateSessionStatus(sessionId, SessionStatus.PAUSED) }
	}

	private fun resumeRecording() {
		if (audioJob != null) return
		status = "Recording"
		statusDetail = null
		startTicker()
		serviceScope.launch { recordingRepository.updateSessionStatus(sessionId, SessionStatus.RECORDING) }
		val audioRecorder = AudioRecorder(sampleRate = 16000)
		val chunker = Chunker(this, chunkDao, sessionId, serviceScope)
		chunker.onSilence10s = {
			serviceScope.launch {
				statusDetail = "No audio detected - Check microphone"
				updateForeground(currentActions())
			}
		}
		audioJob = serviceScope.launch(Dispatchers.IO) @androidx.annotation.RequiresPermission(
            android.Manifest.permission.RECORD_AUDIO
        ) {
			chunker.start()
			try { audioRecorder.start().collect { pcm ->
				if (!Storage.hasEnoughSpace(this@RecordingService, 30L * 1024L * 1024L)) {
					launch(Dispatchers.Main) {
						status = "Recording stopped - Low storage"
						statusDetail = null
						updateForeground(listOf(stopAction()))
						stopSelf()
					}
					cancel()
					return@collect
				}
				chunker.onPcm(pcm)
			} } finally {
				chunker.stop()
			}
		}
		requestAudioFocus()
		updateForeground(listOf(stopAction(), pauseAction()))
	}

	@OptIn(DelicateCoroutinesApi::class)
    private fun stopRecording() {
		stopTicker()
		abandonAudioFocus()
		stopForeground(STOP_FOREGROUND_REMOVE)
		stopSelf()

		val currentSessionId = this.sessionId
		val currentAudioJob = this.audioJob
		this.audioJob = null

		if (currentSessionId != -1L && currentAudioJob != null) {
			GlobalScope.launch(Dispatchers.IO) {
				currentAudioJob.cancel()
				currentAudioJob.join()
				recordingRepository.completeSession(currentSessionId)
				ProcessPendingChunksWorker.enqueue(this@RecordingService)
			}
		}
	}

	private fun startTicker() {
		if (tickJob != null) return
		tickJob = serviceScope.launch {
			while (isActive) {
				updateForeground(currentActions())
				delay(1000)
			}
		}
	}

	private fun stopTicker() {
		tickJob?.cancel()
		tickJob = null
	}

	private fun currentActions(): List<NotificationCompat.Action> =
		if (status == "Recording") listOf(stopAction(), pauseAction()) else listOf(resumeAction(), stopAction())

	private fun updateForeground(actions: List<NotificationCompat.Action>) {
		val notif = notifications.base(statusText(), elapsedText(), actions)
		startForeground(NotificationHelper.NOTIFICATION_ID, notif)
	}

	private fun statusText(): String = buildString {
		append(status)
		statusDetail?.let { append(" - ").append(it) }
	}

	private fun elapsedText(): String {
		val secs = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0)
		val m = secs / 60
		val s = secs % 60
		return String.format("%02d:%02d", m, s)
	}

	private fun pauseAction(): NotificationCompat.Action = NotificationCompat.Action.Builder(0, "Pause",
		Intent(this, RecordingService::class.java).apply { action = ACTION_PAUSE }.let {
			android.app.PendingIntent.getService(this, 2, it, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
		}
	).build()

	private fun resumeAction(): NotificationCompat.Action = NotificationCompat.Action.Builder(0, "Resume",
		Intent(this, RecordingService::class.java).apply { action = ACTION_RESUME }.let {
			android.app.PendingIntent.getService(this, 3, it, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
		}
	).build()

	private fun stopAction(): NotificationCompat.Action = NotificationCompat.Action.Builder(0, "Stop",
		Intent(this, RecordingService::class.java).apply { action = ACTION_STOP }.let {
			android.app.PendingIntent.getService(this, 1, it, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
		}
	).build()


	private fun requestAudioFocus() {
		val am = audioManager ?: return
		val listener = AudioManager.OnAudioFocusChangeListener { change ->
			when (change) {
				AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
					pausedByFocusLoss = true
					pauseRecording("Audio focus lost")
				}

				AudioManager.AUDIOFOCUS_GAIN -> {
					if (pausedByFocusLoss) {
						pausedByFocusLoss = false
						resumeRecording()
					}
				}
			}
		}
		focusListener = listener

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val audioAttributes = AudioAttributes.Builder()
				.setUsage(AudioAttributes.USAGE_MEDIA)
				.setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
				.build()
			val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
				.setAudioAttributes(audioAttributes)
				.setOnAudioFocusChangeListener(listener)
				.build()
			audioFocusRequest = request
			am.requestAudioFocus(request)
		} else {
			@Suppress("DEPRECATION")
			am.requestAudioFocus(
				listener,
				AudioManager.STREAM_MUSIC,
				AudioManager.AUDIOFOCUS_GAIN
			)
		}
	}

	private fun abandonAudioFocus() {
		val am = audioManager ?: return
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
			audioFocusRequest = null
		} else {
			@Suppress("DEPRECATION")
			focusListener?.let { am.abandonAudioFocus(it) }
		}
		focusListener = null
	}


	private var phoneStateListener: PhoneStateListener? = null
	private var telephonyCallback: TelephonyCallback? = null

	private fun registerCallState() {
		val tm = telephonyManager ?: return
		if (Build.VERSION.SDK_INT >= 31) {
			telephonyCallback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
				override fun onCallStateChanged(state: Int) {
					when (state) {
						TelephonyManager.CALL_STATE_OFFHOOK, TelephonyManager.CALL_STATE_RINGING -> {
							pausedByCall = true
							pauseRecording("Phone call")
						}
						TelephonyManager.CALL_STATE_IDLE -> {
							if (pausedByCall) {
								pausedByCall = false
								resumeRecording()
							}
						}
					}
				}
			}
			try { tm.registerTelephonyCallback(mainExecutor, telephonyCallback as TelephonyCallback) } catch (_: Throwable) {}
		} else {
			@Suppress("DEPRECATION")
			phoneStateListener = object : PhoneStateListener() {
				@Suppress("DEPRECATION")
				override fun onCallStateChanged(state: Int, phoneNumber: String?) {
					when (state) {
						TelephonyManager.CALL_STATE_OFFHOOK, TelephonyManager.CALL_STATE_RINGING -> {
							pausedByCall = true
							pauseRecording("Phone call")
						}
						TelephonyManager.CALL_STATE_IDLE -> {
							if (pausedByCall) {
								pausedByCall = false
								resumeRecording()
							}
						}
					}
				}
			}
			@Suppress("DEPRECATION")
			try { tm.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE) } catch (_: Throwable) {}
		}
	}

	private fun unregisterCallState() {
		val tm = telephonyManager ?: return
		if (Build.VERSION.SDK_INT >= 31) {
			telephonyCallback?.let { runCatching { tm.unregisterTelephonyCallback(it) } }
			telephonyCallback = null
		} else {
			@Suppress("DEPRECATION")
			phoneStateListener?.let { runCatching { tm.listen(it, PhoneStateListener.LISTEN_NONE) } }
			phoneStateListener = null
		}
	}


	private fun registerDeviceCallback() {
		val am = audioManager ?: return
		deviceCallback = object : AudioDeviceCallback() {
			override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
				statusDetail = "Mic source changed"
				updateForeground(currentActions())
			}
			override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
				statusDetail = "Mic source changed"
				updateForeground(currentActions())
			}
		}
		try { am.registerAudioDeviceCallback(deviceCallback!!, null) } catch (_: Throwable) {}
	}

	private fun unregisterDeviceCallback() {
		val am = audioManager ?: return
		deviceCallback?.let { runCatching { am.unregisterAudioDeviceCallback(it) } }
		deviceCallback = null
	}

	override fun onBind(intent: Intent): IBinder? = null

	companion object {
		const val ACTION_START = "com.example.recorder.action.START"
		const val ACTION_STOP = "com.example.recorder.action.STOP"
		const val ACTION_PAUSE = "com.example.recorder.action.PAUSE"
		const val ACTION_RESUME = "com.example.recorder.action.RESUME"
		const val EXTRA_SESSION_ID = "session_id"
	}
}
