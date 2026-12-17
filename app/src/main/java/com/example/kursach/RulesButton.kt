package com.example.kursach

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler

private const val RulesUrl = "https://github.com/Dimes2212/campuslost-rules"
internal const val ModerationEmail = "dmitrijradulov6650@gmail.com"

@Composable
internal fun RulesButton() {
    var showRules by rememberSaveable { mutableStateOf(false) }

    TextButton(onClick = { showRules = true }) {
        Text("Правила CampusLost")
    }

    if (showRules) {
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val rules = remember(context) {
            context.assets.open("campuslost-rules.txt").bufferedReader().use { it.readText().trim() }
        }
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("Правила CampusLost") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(rules)
                    LegalLink("Написать модератору", "mailto:$ModerationEmail")
                }
            },
            confirmButton = {
                TextButton(onClick = { showRules = false }) {
                    Text("Закрыть")
                }
            },
            dismissButton = {
                TextButton(onClick = { uriHandler.openUri(RulesUrl) }) {
                    Text("Правила онлайн")
                }
            }
        )
    }
}
