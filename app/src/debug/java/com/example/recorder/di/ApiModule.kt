package com.example.recorder.di

import com.example.recorder.data.api.MockSummaryApi
import com.example.recorder.data.api.MockTranscriptionApi
import com.example.recorder.data.api.SummaryApi
import com.example.recorder.data.api.TranscriptionApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides
    fun provideTranscriptionApi(): TranscriptionApi = MockTranscriptionApi()

    @Provides
    fun provideSummaryApi(): SummaryApi = MockSummaryApi()
}
