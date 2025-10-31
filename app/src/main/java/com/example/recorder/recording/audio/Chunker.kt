package com.example.recorder.recording.audio

import android.content.Context
import com.example.recorder.data.db.ChunkDao
import com.example.recorder.data.model.Chunk
import com.example.recorder.work.ProcessPendingChunksWorker
import kotlinx.coroutines.CoroutineScope
import java.io.File
import kotlin.math.sqrt

class Chunker(
	private val context: Context,
	private val chunkDao: ChunkDao,
	private val sessionId: Long,
	private val scope: CoroutineScope,
	private val sampleRate: Int = 16000,
	private val chunkSeconds: Int = 30,
	private val overlapSeconds: Int = 2
) {
	private val chunkDir: File = File(context.filesDir, "chunks/$sessionId")
	private var currentWriter: WavWriter? = null
	private var currentChunkIndex: Int = 0
	private var samplesWrittenInChunk: Int = 0
	private val maxSamplesPerChunk: Int = sampleRate * chunkSeconds
	private val overlapSamples: Int = sampleRate * overlapSeconds
	private var tailBuffer: ShortArray = ShortArray(0)
	private var startedAtMs: Long = System.currentTimeMillis()
	private var chunkStartMs: Long = startedAtMs
	private var silenceMsAccum: Long = 0
	var onSilence10s: (() -> Unit)? = null

	fun start() {
		rotateNewChunk(initial = true)
	}

	fun stop() {
		currentWriter?.close()
		currentWriter = null
	}

	suspend fun onPcm(pcm: ShortArray) {
		val rms = rms(pcm)
		if (rms < 200) {
			silenceMsAccum += (pcm.size * 1000L) / sampleRate
			if (silenceMsAccum >= 10_000) {
				onSilence10s?.invoke()
			}
		} else {
			silenceMsAccum = 0
		}

		// write
		val writer = currentWriter ?: return
		writer.writePcm16(pcm, pcm.size)
		samplesWrittenInChunk += pcm.size
		if (samplesWrittenInChunk >= maxSamplesPerChunk) {
			finalizeChunkAndRotate()
		}

		// keep tail for overlap
		if (pcm.size >= overlapSamples) {
			tailBuffer = pcm.copyOfRange(pcm.size - overlapSamples, pcm.size)
		} else {
			val newTail = ShortArray((tailBuffer.size + pcm.size).coerceAtMost(overlapSamples))
			val copyFromTail = (newTail.size - pcm.size).coerceAtLeast(0)
			if (copyFromTail > 0 && tailBuffer.isNotEmpty()) System.arraycopy(tailBuffer, tailBuffer.size - copyFromTail, newTail, 0, copyFromTail)
			System.arraycopy(pcm, 0, newTail, copyFromTail, pcm.size)
			tailBuffer = newTail
		}
	}

	private suspend fun finalizeChunkAndRotate() {
		currentWriter?.close()
		val endMs = System.currentTimeMillis()
		chunkDao.insert(
			Chunk(
				sessionId = sessionId,
				indexInSession = currentChunkIndex,
				filePath = fileForIndex(currentChunkIndex).absolutePath,
				startMs = chunkStartMs - startedAtMs,
				endMs = endMs - startedAtMs
			)
		)
		ProcessPendingChunksWorker.enqueue(context)
		currentChunkIndex += 1
		rotateNewChunk(initial = false)
	}

	private fun rotateNewChunk(initial: Boolean) {
		samplesWrittenInChunk = 0
		chunkStartMs = System.currentTimeMillis()
		val file = fileForIndex(currentChunkIndex)
		currentWriter = WavWriter(file, sampleRate, 1).also { it.start() }
		if (!initial && tailBuffer.isNotEmpty()) {
			currentWriter?.writePcm16(tailBuffer, tailBuffer.size)
			samplesWrittenInChunk += tailBuffer.size
		}
	}

	private fun fileForIndex(index: Int): File = File(chunkDir, "chunk_${index.toString().padStart(5, '0')}.wav")

	private fun rms(samples: ShortArray): Double {
		var sum = 0.0
		for (s in samples) sum += (s * s).toDouble()
		return sqrt(sum / samples.size)
	}
}

