
package com.example.recorder.ui.session

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.recorder.data.model.Session
import com.example.recorder.data.model.Summary
import com.example.recorder.data.model.Transcript
import com.example.recorder.data.repo.SessionRepository
import com.example.recorder.data.repo.SummaryRepository
import com.example.recorder.recording.RecordingService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    app: Application,
    private val repo: SessionRepository,
    private val summaryRepository: SummaryRepository
) : AndroidViewModel(app) {
    private var currentSessionId: Long? = null

    fun session(id: Long): StateFlow<Session?> {
        currentSessionId = id
        return repo.getSession(id)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun transcript(id: Long): Flow<Transcript?> = repo.latestTranscript(id)
    fun summary(id: Long): Flow<Summary?> = repo.summary(id)

    fun startService() {
        val sessionId = currentSessionId ?: return
        val intent = Intent(getApplication(), RecordingService::class.java).apply {
            action = RecordingService.ACTION_START
            putExtra(RecordingService.EXTRA_SESSION_ID, sessionId)
        }
        getApplication<Application>().startService(intent)
    }

    fun stopService() {
        val intent = Intent(getApplication(), RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)

        viewModelScope.launch {
            val sessionId = currentSessionId ?: return@launch
            repo.createProcessingTranscript(sessionId)
        }
    }

    fun generateSummary() {
        viewModelScope.launch {
            summaryRepository.generateSummary(currentSessionId ?: return@launch)
        }
    }
}
