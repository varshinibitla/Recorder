
package com.example.recorder.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recorder.data.repo.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repo: SessionRepository
) : ViewModel() {

    val sessions = repo.getSessions()

    fun createNewSession(callback: (Long) -> Unit) {
        viewModelScope.launch {
            val newSessionId = repo.createNewSession()
            callback(newSessionId)
        }
    }
}
