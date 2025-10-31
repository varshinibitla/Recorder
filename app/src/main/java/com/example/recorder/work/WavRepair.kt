package com.example.recorder.work

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavRepair {
	fun tryRepair(file: File, sampleRate: Int = 16000, channels: Int = 1) {
		if (!file.exists()) return
		if (file.length() < 44) return
		RandomAccessFile(file, "rw").use { raf ->
			val totalLen = raf.length().toInt()
			val dataLen = (totalLen - 44).coerceAtLeast(0)
			runCatching {
				rvalWriteHeader(raf, dataLen, sampleRate, channels)
			}
		}
	}

	private fun rvalWriteHeader(raf: RandomAccessFile, dataLen: Int, sampleRate: Int, channels: Int) {
		val riffLen = dataLen + 36
		raf.seek(0)
		raf.write(wavHeader(riffLen, dataLen, sampleRate, channels))
	}

	private fun wavHeader(totalRiffLen: Int, dataLen: Int, sampleRate: Int, channelCount: Int): ByteArray {
		val byteRate = sampleRate * channelCount * 16 / 8
		val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
		buffer.put("RIFF".toByteArray())
		buffer.putInt(totalRiffLen)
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

