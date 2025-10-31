package com.example.recorder.data.db

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

object Converters {
	private val moshi: Moshi = Moshi.Builder().build()
	private val listOfStringType = Types.newParameterizedType(List::class.java, String::class.java)
	private val listAdapter = moshi.adapter<List<String>>(listOfStringType)

	@TypeConverter
	@JvmStatic
	fun fromStringList(value: List<String>?): String? = value?.let { listAdapter.toJson(it) }

	@TypeConverter
	@JvmStatic
	fun toStringList(value: String?): List<String>? = value?.let { listAdapter.fromJson(it) }
}

