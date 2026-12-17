package com.example.kursach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val AppColorScheme = lightColorScheme(
    primary = Color(0xFF2F66E9),
    onPrimary = Color.White,
    secondary = Color(0xFF14213D),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF14213D),
    surface = Color.White,
    onSurface = Color(0xFF14213D),
    outline = Color(0xFF8A94A6)
)

class MainActivity : ComponentActivity() {
    private val userStore: UserStore by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        userStore.restoreSession(this)

        setContent {
            MaterialTheme(colorScheme = AppColorScheme) {
                var currentScreen by rememberSaveable { mutableStateOf("registration") }
                val currentUser by userStore.currentUser.collectAsStateWithLifecycle()
                val restoringSession by userStore.restoringSession.collectAsStateWithLifecycle()

                if (restoringSession) {
                    Text("Восстанавливаем вход…")
                } else if (currentUser == null && currentScreen == "registration") {
                    RegistrationScreen(
                        userStore = userStore,
                        onLoginClick = { currentScreen = "login" },
                        onRegistrationSuccess = { currentScreen = "login" }
                    )
                } else if (currentUser == null) {
                    LoginScreen(
                        userStore = userStore,
                        onRegistrationClick = { currentScreen = "registration" },
                        onLoginSuccess = {}
                    )
                } else if (currentUser?.role == "admin") {
                    AdminScreen(
                        userStore = userStore,
                        onLogoutClick = {
                            userStore.logout { currentScreen = "login" }
                        }
                    )
                } else {
                    MainScreen(
                        userStore = userStore,
                        onLogoutClick = {
                            userStore.logout { currentScreen = "login" }
                        }
                    )
                }
            }
        }
    }
}
