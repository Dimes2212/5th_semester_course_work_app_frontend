package com.example.kursach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

private val chatSocketClient = OkHttpClient()

private fun chatUpdates(accessToken: String, chatId: String) = callbackFlow<Unit> {
    val request = Request.Builder()
        .url(ApiClient.CHAT_WS_URL)
        .header("Authorization", "Bearer $accessToken")
        .build()

    val socket = chatSocketClient.newWebSocket(request, object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            trySend(Unit)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val event = try {
                JSONObject(text)
            } catch (_: JSONException) {
                return
            }

            if (event.optString("type") == "message_created" &&
                event.optJSONObject("data")?.optString("conversation_id") == chatId
            ) {
                trySend(Unit)
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            close(IOException("Chat WebSocket closed"))
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (response != null && response.code in 400..499) {
                close()
            } else {
                close(IOException("Chat WebSocket failed", t))
            }
        }
    })

    awaitClose { socket.cancel() }
}.retryWhen { error, _ ->
    if (error is IOException) {
        delay(3000)
        true
    } else {
        false
    }
}.conflate()

@Composable
fun ChatScreen(userStore: UserStore, modifier: Modifier = Modifier) {
    val selectedConversation by userStore.selectedConversation.collectAsStateWithLifecycle()

    if (selectedConversation == null) {
        ChatListScreen(userStore, modifier)
    } else {
        ChatDialogScreen(userStore, selectedConversation!!, modifier)
    }
}

@Composable
private fun ChatListScreen(userStore: UserStore, modifier: Modifier = Modifier) {
    var chats by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        userStore.loadConversations { result, error ->
            chats = result
            errorMessage = error
        }
    }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FB))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Чаты", color = Color(0xFF14213D), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = Color.Red)
            Spacer(Modifier.height(10.dp))
        }

        if (chats.isEmpty() && errorMessage.isEmpty()) {
            Text("Диалогов пока нет", color = Color.Gray)
        }

        chats.forEach { chat ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { userStore.selectConversation(chat) },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(52.dp).height(52.dp)
                            .background(Color(0xFFEAF1FF), RoundedCornerShape(26.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Ч", color = Color(0xFF2F66E9), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(chat.listingTitle, color = Color(0xFF14213D), fontWeight = FontWeight.Bold)
                        Text(chat.lastMessageText ?: "Сообщений пока нет", color = Color.Gray, maxLines = 1)
                    }
                    Icon(painterResource(R.drawable.ic_right), "Открыть", tint = Color.Gray)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ChatDialogScreen(
    userStore: UserStore,
    chat: Conversation,
    modifier: Modifier = Modifier
) {
    val currentUser by userStore.currentUser.collectAsStateWithLifecycle()
    var messageText by remember { mutableStateOf("") }
    var messages by remember(chat.id) { mutableStateOf<List<Message>>(emptyList()) }
    var errorMessage by remember { mutableStateOf("") }
    val messageScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var safety by remember(chat.id) { mutableStateOf<ChatSafety?>(null) }
    var safetyError by remember(chat.id) { mutableStateOf("") }
    var safetyBusy by remember(chat.id) { mutableStateOf(false) }
    var confirmBlock by remember(chat.id) { mutableStateOf<Boolean?>(null) }
    var showingReport by remember(chat.id) { mutableStateOf(false) }
    var reportMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    var reportReason by remember(chat.id) { mutableStateOf("") }
    var reportFeedback by remember(chat.id) { mutableStateOf("") }
    var reportBusy by remember(chat.id) { mutableStateOf(false) }

    suspend fun reloadSafety() {
        val (result, error) = userStore.loadChatSafety(chat.id)
        safety = result
        safetyError = error
    }

    fun openReport(messageId: String?) {
        reportMessageId = messageId
        reportReason = ""
        reportFeedback = ""
        showingReport = true
    }

    if (showingReport) {
        AlertDialog(
            onDismissRequest = { if (!reportBusy) showingReport = false },
            title = { Text(if (reportMessageId == null) "Жалоба на собеседника" else "Жалоба на сообщение") },
            text = {
                Column {
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it.take(500) },
                        label = { Text("Причина жалобы") },
                        enabled = !reportBusy
                    )
                    if (reportFeedback.isNotEmpty()) Text(reportFeedback, color = Color.Red)
                }
            },
            confirmButton = {
                TextButton(enabled = !reportBusy && reportReason.isNotBlank(), onClick = {
                    reportBusy = true
                    scope.launch {
                        val (_, error) = userStore.reportChat(chat.id, reportMessageId, reportReason.trim())
                        reportBusy = false
                        reportFeedback = error.ifEmpty { "Жалоба отправлена" }
                        if (error.isEmpty()) showingReport = false
                    }
                }) { Text("Отправить") }
            },
            dismissButton = {
                TextButton(enabled = !reportBusy, onClick = { showingReport = false }) { Text("Отмена") }
            }
        )
    }

    confirmBlock?.let { blocking ->
        AlertDialog(
            onDismissRequest = { if (!safetyBusy) confirmBlock = null },
            title = { Text(if (blocking) "Заблокировать собеседника?" else "Разблокировать собеседника?") },
            text = { if (blocking) Text("Вы не сможете отправлять друг другу новые сообщения.") },
            confirmButton = {
                TextButton(enabled = !safetyBusy, onClick = {
                    safetyBusy = true
                    scope.launch {
                        val (result, error) = userStore.setChatBlocked(chat.id, blocking)
                        if (result != null) safety = result
                        safetyError = error
                        safetyBusy = false
                        confirmBlock = null
                    }
                }) { Text(if (blocking) "Заблокировать" else "Разблокировать") }
            },
            dismissButton = {
                TextButton(enabled = !safetyBusy, onClick = { confirmBlock = null }) { Text("Отмена") }
            }
        )
    }

    suspend fun reloadMessages() {
        userStore.loadMessages(chat.id) { result, error ->
            if (error.isEmpty()) {
                messages = (result + messages).distinctBy { it.id }
            }
            errorMessage = error
        }
    }

    LaunchedEffect(chat.id) {
        launch { reloadSafety() }
        reloadMessages()
        if (userStore.accessToken.isNotBlank()) {
            chatUpdates(userStore.accessToken, chat.id).collect {
                reloadMessages()
            }
        }

    }

    LaunchedEffect(chat.id, messages.size, messages.lastOrNull()?.id) {
        messageScroll.scrollTo(0)
    }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FB))) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { userStore.selectConversation(null) }) {
                Icon(
                    painterResource(R.drawable.ic_right),
                    "Назад",
                    modifier = Modifier.rotate(180f),
                    tint = Color(0xFF2F66E9)
                )
                Text("Назад")
            }
            Text(chat.listingTitle, color = Color(0xFF14213D), fontWeight = FontWeight.Bold)
        }

        Row(Modifier.fillMaxWidth().background(Color.White), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { openReport(null) }) { Text("Пожаловаться") }
            val chatSafety = safety
            if (chatSafety != null) {
                TextButton(enabled = !safetyBusy, onClick = { confirmBlock = !chatSafety.blockedByMe }) {
                    Text(if (chatSafety.blockedByMe) "Разблокировать" else "Заблокировать")
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(messageScroll, reverseScrolling = true).padding(16.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            if (errorMessage.isNotEmpty()) {
                Text(errorMessage, color = Color.Red)
                Spacer(Modifier.height(8.dp))
            }

            messages.forEach { message ->
                val isMine = message.senderId == currentUser?.id
                MessageBubble(message, isMine)
                if (!isMine) {
                    TextButton(onClick = { openReport(message.id) }) { Text("Пожаловаться на сообщение", fontSize = 12.sp) }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        if (!showingReport && reportFeedback.isNotEmpty()) {
            Text(reportFeedback, modifier = Modifier.padding(horizontal = 12.dp))
        }
        if (safetyError.isNotEmpty()) {
            Text(safetyError, color = Color.Red, modifier = Modifier.padding(horizontal = 12.dp))
            TextButton(onClick = { scope.launch { reloadSafety() } }) { Text("Повторить") }
        } else if (safety?.canSend == false) {
            Text("Отправка сообщений ограничена", modifier = Modifier.padding(horizontal = 12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text("Сообщение...") },
                modifier = Modifier.weight(1f),
                enabled = safety?.canSend == true && !safetyBusy,
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Button(
                enabled = safety?.canSend == true && !safetyBusy && messageText.isNotBlank(),
                onClick = {
                    if (messageText.isNotBlank()) {
                        val text = messageText.trim()
                        userStore.sendMessage(chat.id, text) { newMessage, error ->
                            errorMessage = error
                            if (newMessage == null) scope.launch { reloadSafety() }
                            if (newMessage != null) {
                                messages = (messages + newMessage).distinctBy { it.id }
                                messageText = ""
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F66E9))
            ) {
                Icon(painterResource(R.drawable.ic_right), "Отправить")
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message, isMine: Boolean) {
    val time = message.createdAt.substringAfter('T', "").take(5)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(0.78f)
                .background(
                    if (isMine) Color(0xFF2F66E9) else Color.White,
                    RoundedCornerShape(16.dp)
                ).padding(13.dp)
        ) {
            Text(message.text, color = if (isMine) Color.White else Color(0xFF14213D))
            if (time.isNotEmpty()) {
                Text(
                    text = time,
                    color = if (isMine) Color.White.copy(alpha = 0.85f) else Color(0xFF596579),
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChatScreenPreview() {
    MaterialTheme { ChatScreen(UserStore()) }
}
