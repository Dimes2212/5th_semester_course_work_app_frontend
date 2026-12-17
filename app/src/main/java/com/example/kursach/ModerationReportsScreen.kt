package com.example.kursach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
internal fun ModerationReportsScreen(userStore: UserStore, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var reports by remember { mutableStateOf<List<ModerationReport>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var pendingDecision by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    suspend fun reload() {
        loading = true
        val (result, problem) = userStore.loadModerationReports()
        if (result != null) reports = result
        error = problem
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    pendingDecision?.let { (id, action, label) ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingDecision = null },
            title = { Text("$label?") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        val (_, problem) = userStore.decideModerationReport(id, action)
                        if (problem.isEmpty()) {
                            reports = reports.filterNot { it.id == id }
                            reload()
                        } else {
                            error = problem
                        }
                        pendingDecision = null
                        busy = false
                    }
                }) { Text("Подтвердить") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { pendingDecision = null }) { Text("Отмена") }
            }
        )
    }

    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Жалобы на сообщения и пользователей")
        TextButton(enabled = !loading && !busy, onClick = { scope.launch { reload() } }) { Text("Обновить") }
        if (loading) Text("Загружаем жалобы…")
        if (error.isNotEmpty()) Text(error, color = Color.Red)
        if (!loading && error.isEmpty() && reports.isEmpty()) Text("Нет новых жалоб")

        reports.forEach { report ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(if (report.kind == "message") "Жалоба на сообщение" else "Жалоба на пользователя")
                    Text(report.targetUserName ?: report.targetUserId)
                    Text(report.reason)
                    report.excerpt?.let { Text(it) }
                    TextButton(enabled = !busy, onClick = {
                        pendingDecision = Triple(report.id, "dismiss", "Отклонить жалобу")
                    }) { Text("Отклонить жалобу") }
                    if (report.kind == "message") {
                        TextButton(enabled = !busy, onClick = {
                            pendingDecision = Triple(report.id, "remove_message", "Удалить сообщение")
                        }) { Text("Удалить сообщение") }
                    }
                    TextButton(enabled = !busy, onClick = {
                        pendingDecision = Triple(report.id, "block_user", "Заблокировать аккаунт")
                    }) { Text("Заблокировать аккаунт") }
                }
            }
        }
    }
}
