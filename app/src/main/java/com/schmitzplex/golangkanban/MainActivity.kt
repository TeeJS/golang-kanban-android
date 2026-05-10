package com.schmitzplex.golangkanban

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.schmitzplex.golangkanban.data.SessionManager
import com.schmitzplex.golangkanban.ui.board.BoardScreen
import com.schmitzplex.golangkanban.ui.login.LoginScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private val KanbanDarkColors = darkColorScheme(
    primary            = Color(0xFF9D8DF1),
    onPrimary          = Color(0xFF1A1040),
    primaryContainer   = Color(0xFF1E2035),
    onPrimaryContainer = Color(0xFFE9E0FF),
    secondary          = Color(0xFF7B83A8),
    onSecondary        = Color(0xFF111827),
    background         = Color(0xFF0F111A),
    onBackground       = Color(0xFFE1E4ED),
    surface            = Color(0xFF161924),
    onSurface          = Color(0xFFE1E4ED),
    surfaceVariant     = Color(0xFF1A1E30),
    onSurfaceVariant   = Color(0xFFB0B8D0),
    outline            = Color(0xFF374060),
    outlineVariant     = Color(0xFF252A42),
    error              = Color(0xFFCF6679),
    onError            = Color(0xFF3A0817)
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startDestination = if (sessionManager.hasValidSession()) "board" else "login"

        setContent {
            MaterialTheme(colorScheme = KanbanDarkColors) {
                NavigationSetup(startDestination = startDestination)
            }
        }
    }
}

@Composable
private fun NavigationSetup(startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("board") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("board") {
            BoardScreen(
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
