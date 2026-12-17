package com.example.kursach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ProfileScreen(
    userStore: UserStore,
    onItemClick: (LostItem) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by userStore.currentUser.collectAsStateWithLifecycle()
    var editMode by remember { mutableStateOf(false) }
    var editedName by remember(currentUser?.name) {
        mutableStateOf(currentUser?.name ?: "Пользователь")
    }
    var myListings by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var confirmAccountDeletion by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf(false) }
    var accountDeletionError by remember { mutableStateOf("") }
    var legal by remember { mutableStateOf<LegalDocuments?>(null) }
    var legalError by remember { mutableStateOf("") }
    var legalReload by remember { mutableStateOf(0) }

    LaunchedEffect(legalReload) {
        legalError = ""
        val (documents, error) = userStore.loadLegalDocuments()
        legal = documents?.takeIf { it.isReady() }
        if (legal == null) legalError = error.ifEmpty { "Документы пока недоступны" }
    }

    if (confirmAccountDeletion) {
        AlertDialog(
            onDismissRequest = { if (!deletingAccount) confirmAccountDeletion = false },
            title = { Text("Удалить аккаунт?") },
            text = { Text("Восстановить аккаунт через приложение не получится.") },
            confirmButton = {
                TextButton(
                    enabled = !deletingAccount,
                    onClick = {
                        deletingAccount = true
                        accountDeletionError = ""
                        userStore.deleteAccount { error ->
                            deletingAccount = false
                            confirmAccountDeletion = false
                            accountDeletionError = error
                        }
                    }
                ) {
                    Text(if (deletingAccount) "Удаляем…" else "Удалить", color = Color(0xFFD64545))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deletingAccount,
                    onClick = { confirmAccountDeletion = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        userStore.loadMyListings { listings, error ->
            myListings = listings.map { it.toLostItem() }
            message = error
        }
    }

    val userName = currentUser?.name ?: "Пользователь"
    val userEmail = currentUser?.email ?: "email@mail.ru"

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FB))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Профиль", color = Color(0xFF14213D), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(68.dp)
                            .background(Color(0xFFEAF1FF), RoundedCornerShape(34.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            userName.take(1).uppercase(),
                            color = Color(0xFF2F66E9),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(userName, color = Color(0xFF14213D), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(userEmail, color = Color.Gray, fontSize = 13.sp)
                    }
                }

                if (editMode) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Имя") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            userStore.updateName(editedName) { result ->
                                message = result
                                if (result == "Имя сохранено") {
                                    editMode = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F66E9))
                    ) {
                        Text("Сохранить")
                    }
                } else {
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { editMode = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Редактировать профиль")
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLogoutClick,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF2F66E9)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2F66E9))
                ) {
                    Text("Выйти из аккаунта", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { confirmAccountDeletion = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Удалить аккаунт", color = Color(0xFFD64545))
                }
                RulesButton()
                legal?.let { documents ->
                    LegalLink("Политика конфиденциальности", documents.privacyUrl)
                    LegalLink("Текст согласия", documents.consentUrl)
                }
                LegalLink("Написать модератору", "mailto:$ModerationEmail")
                if (legalError.isNotEmpty()) {
                    Text(legalError, color = Color.Red)
                    TextButton(onClick = { legalReload++ }) { Text("Обновить документы") }
                }
                if (accountDeletionError.isNotEmpty()) {
                    Text(accountDeletionError, color = Color.Red)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Мои объявления", color = Color(0xFF14213D), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        if (message.isNotEmpty()) {
            Text(message, color = if (message == "Имя сохранено") Color(0xFF268A48) else Color.Red)
            Spacer(Modifier.height(8.dp))
        }

        myListings.forEach { item ->
            LostItemCard(item = item, onClick = { onItemClick(item) })
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    MaterialTheme { ProfileScreen(UserStore(), onItemClick = {}, onLogoutClick = {}) }
}
