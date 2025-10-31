package com.example.recorder.recording.audio

import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.annotation.RequiresPermission
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AudioRecorder(
	private val sampleRate: Int = 16000,
	private val channelConfig: Int = AudioFormat.CHANNEL_IN_MONO,
	private val audioFormat: Int = AudioFormat.ENCODING_PCM_16BIT
) {
	private var audioRecord: AudioRecord? = null
	private var bufferSize: Int = 0

	@RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun start(): Flow<ShortArray> {
		bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat).coerceAtLeast(sampleRate / 5)
		audioRecord = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelConfig, audioFormat, bufferSize)
		val record = audioRecord ?: error("AudioRecord init failed")
		record.startRecording()

		return flow {
			try {
				val buf = ShortArray(bufferSize)
				while (true) {
					val read = record.read(buf, 0, buf.size)
					if (read > 0) emit(buf.copyOf(read))
				}
			} catch (_: CancellationException) {
			} finally {
				try { record.stop() } catch (_: Throwable) {}
				try { record.release() } catch (_: Throwable) {}
				audioRecord = null
			}
		}
	}
}

