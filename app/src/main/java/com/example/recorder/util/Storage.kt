package com.example.recorder.util

import android.content.Context
import android.os.StatFs
import java.io.File

object Storage {
	fun hasEnoughSpace(context: Context, minFreeBytes: Long): Boolean {
		val dir: File = context.filesDir
		val stat = StatFs(dir.absolutePath)
		val available = stat.availableBlocksLong * stat.blockSizeLong
		return available > minFreeBytes
	}
}

