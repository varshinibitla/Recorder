package com.example.recorder.api

import java.io.File
import javax.inject.Inject

interface TranscriptionApi {
	suspend fun transcribeWav(file: File): String
}

class MockTranscriptionApi @Inject constructor() : TranscriptionApi {
	override suspend fun transcribeWav(file: File): String {
		return "Transcribed: ${file.nameWithoutExtension}"
	}
}

