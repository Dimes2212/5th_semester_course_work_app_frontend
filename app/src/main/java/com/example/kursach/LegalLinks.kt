package com.example.kursach

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler

internal fun LegalDocuments.isReady(): Boolean {
    return privacyUrl.startsWith("https://") &&
        consentUrl.startsWith("https://") &&
        consentVersion.isNotBlank() &&
        supportEmail.contains("@")
}

@Composable
internal fun LegalLink(label: String, url: String) {
    val uriHandler = LocalUriHandler.current
    TextButton(onClick = { uriHandler.openUri(url) }) { Text(label) }
}
