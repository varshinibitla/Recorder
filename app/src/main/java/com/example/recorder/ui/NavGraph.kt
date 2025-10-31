
package com.example.recorder.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recorder.ui.dashboard.DashboardScreen
import com.example.recorder.ui.session.SessionScreen

const val SESSION_ID = "sessionId"

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "dashboard") {
        composable("dashboard") {
            DashboardScreen(
                onSessionClick = { sessionId ->
                    navController.navigate("session/$sessionId")
                }
            )
        }
        composable(
            "session/{$SESSION_ID}",
            arguments = listOf(navArgument(SESSION_ID) { type = NavType.LongType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getLong(SESSION_ID) ?: return@composable
            SessionScreen(
                sessionId = sessionId,
                onGoToDashboard = { navController.navigate("dashboard") }
            )
        }
    }
}
