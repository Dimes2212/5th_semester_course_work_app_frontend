package com.example.kursach

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class KeyboardNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun navigationHidesWhileTypingAndReturnsAfterKeyboardCloses() {
        var keyboard: SoftwareKeyboardController? = null
        compose.setContent {
            keyboard = LocalSoftwareKeyboardController.current
            MaterialTheme { MainScreen(UserStore(), onLogoutClick = {}) }
        }

        compose.onNodeWithText("Поиск").performClick()
        compose.onNodeWithText("Главная").assertIsDisplayed()
        compose.onNodeWithText("Что вы ищете?").performClick()
        val homeTab = compose.onAllNodesWithText("Главная")
        compose.waitUntil(5_000) { homeTab.fetchSemanticsNodes().isEmpty() }

        compose.runOnIdle { checkNotNull(keyboard).hide() }
        compose.waitUntil(5_000) { homeTab.fetchSemanticsNodes().isNotEmpty() }
    }
}
