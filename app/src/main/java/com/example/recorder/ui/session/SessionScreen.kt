
package com.example.recorder.ui.session

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SessionScreen(
    sessionId: Long, 
    vm: SessionViewModel = hiltViewModel(),
    onGoToDashboard: () -> Unit,
) {
    val session by vm.session(sessionId).collectAsState()
    val transcript by vm.transcript(sessionId).collectAsState(initial = null)
    val summary by vm.summary(sessionId).collectAsState(initial = null)

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startService()
    }
    val notifPermLauncher = if (Build.VERSION.SDK_INT >= 33) {
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    } else null

    Surface {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(16.dp))
            Text(text = session?.title ?: "Session $sessionId", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(text = "Status: ${session?.status}")
            Spacer(Modifier.height(16.dp))
            Row {
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        notifPermLauncher?.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Record") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { vm.stopService() }) { Text("Stop") }
            }
            
            Spacer(Modifier.height(16.dp))
            Button(onClick = onGoToDashboard) { Text("Go to Dashboard") }

            Spacer(Modifier.height(24.dp))
            Text("Transcript:")
            Text(transcript?.fullText ?: "(none)")

            Spacer(Modifier.height(24.dp))
            Text("Summary:")
            when {
                summary == null -> {
                    Text("Generating summary...")
                    Button(onClick = { vm.generateSummary() }) { Text("Retry") }
                }
                else -> {
                    Text("Title: ${summary!!.title}")
                    Text("Summary: ${summary!!.summary}")
                    Text("Action Items: ${summary!!.actionItems.joinToString()}")
                    Text("Key Points: ${summary!!.keyPoints.joinToString()}")
                }
            }
        }
    }
}
