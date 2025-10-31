package com.example.recorder.recording.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavWriter(
	private val file: File,
	private val sampleRate: Int,
	private val channelCount: Int = 1
) : AutoCloseable {
	private var raf: RandomAccessFile? = null
	private var dataBytesWritten: Int = 0

	fun start() {
		runCatching { file.parentFile?.mkdirs() }
		raf = RandomAccessFile(file, "rw").apply {
			setLength(0)
			write(wavHeaderPlaceholder())
		}
		dataBytesWritten = 0
	}

	fun writePcm16(pcm: ShortArray, length: Int) {
		val out = raf ?: return
		val buffer = ByteBuffer.allocate(length * 2).order(ByteOrder.LITTLE_ENDIAN)
		for (i in 0 until length) buffer.putShort(pcm[i])
		out.write(buffer.array())
		dataBytesWritten += length * 2
	}

	override fun close() {
		raf?.let { out ->
			val totalDataLen = dataBytesWritten
			val totalRiffLen = totalDataLen + 36
			out.seek(0)
			out.write(wavHeader(totalRiffLen, totalDataLen))
			out.close()
		}
		raf = null
	}

	private fun wavHeaderPlaceholder(): ByteArray = wavHeader(36, 0)

	private fun wavHeader(totalRiffLen: Int, dataLen: Int): ByteArray {
		val byteRate = sampleRate * channelCount * 16 / 8
		val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
		buffer.put("RIFF".toByteArray())
		buffer.order(ByteOrder.LITTLE_ENDIAN).putInt(totalRiffLen)
		buffer.put("WAVE".toByteArray())
		buffer.put("fmt ".toByteArray())
		buffer.putInt(16)
		buffer.putShort(1)
		buffer.putShort(channelCount.toShort())
		buffer.putInt(sampleRate)
		buffer.putInt(byteRate)
		buffer.putShort((channelCount * 16 / 8).toShort())
		buffer.putShort(16)
		buffer.put("data".toByteArray())
		buffer.putInt(dataLen)
		return buffer.array()
	}
}

