package com.example.kursach

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler

internal const val LocalConsentVersion = "2.0"
@Composable
internal fun LegalLink(label: String, url: String) {
    val uriHandler = LocalUriHandler.current
    TextButton(onClick = { uriHandler.openUri(url) }) { Text(label) }
}

@Composable
internal fun LegalTextButton(label: String, asset: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text(label) }
    if (open) {
        val context = LocalContext.current
        val content = remember(context, asset) {
            context.assets.open(asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        AlertDialog(onDismissRequest = { open = false }, title = { Text(label) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(content) } },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } })
    }
}

@Composable
internal fun LocalLegalInline(label: String, asset: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Text(label, modifier = Modifier.clickable { open = true },
        color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    if (open) {
        val context = LocalContext.current
        val content = remember(context, asset) {
            context.assets.open(asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        AlertDialog(onDismissRequest = { open = false }, title = { Text(label) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(content) } },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } })
    }
}

@Composable
internal fun LegalNotice() {
    Text("Перед регистрацией ознакомьтесь с документами:")
    LocalLegalInline("Политика конфиденциальности", "privacy_policy.txt")
    LocalLegalInline("Правила CampusLost", "campuslost-rules.txt")
}
