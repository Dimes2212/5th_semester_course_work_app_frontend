package com.example.kursach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BackgroundColor = Color(0xFFF5F7FB)
private val BlueColor = Color(0xFF2F66E9)
private val TextColor = Color(0xFF14213D)

@Composable
fun RegistrationScreen(
    userStore: UserStore,
    onLoginClick: () -> Unit,
    onRegistrationSuccess: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var legal by remember { mutableStateOf<LegalDocuments?>(null) }
    var legalError by remember { mutableStateOf("") }
    var legalReload by remember { mutableStateOf(0) }
    var consentAccepted by remember { mutableStateOf(false) }

    LaunchedEffect(legalReload) {
        consentAccepted = false
        legalError = ""
        val (documents, error) = userStore.loadLegalDocuments()
        legal = documents?.takeIf { it.isReady() }
        if (legal == null) {
            legalError = error.ifEmpty { "Документы регистрации пока недоступны" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "CampusLost",
            color = BlueColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Создайте аккаунт",
            color = TextColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Заполните данные для регистрации",
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Имя") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Электронная почта") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = repeatedPassword,
            onValueChange = { repeatedPassword = it },
            label = { Text("Повторите пароль") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        Spacer(modifier = Modifier.height(28.dp))

        val documents = legal
        if (documents != null) {
            LegalLink("Политика конфиденциальности", documents.privacyUrl)
            LegalLink("Текст согласия на обработку данных", documents.consentUrl)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = consentAccepted,
                    onCheckedChange = { consentAccepted = it },
                    enabled = !isLoading
                )
                Text("Даю согласие на обработку персональных данных")
            }
        } else {
            Text(legalError.ifEmpty { "Загружаем документы регистрации…" })
            if (legalError.isNotEmpty()) {
                TextButton(onClick = { legalReload++ }) { Text("Повторить") }
            }
        }

        Button(
            onClick = {
                val version = legal?.consentVersion ?: return@Button
                if (!consentAccepted) return@Button
                message = checkRegistrationData(
                    name,
                    email,
                    password,
                    repeatedPassword
                )

                if (message == "Регистрация выполнена") {
                    isLoading = true
                    message = ""

                    userStore.register(name, email, password, repeatedPassword, version) { result ->
                        isLoading = false
                        message = result

                        if (result == "Регистрация выполнена") {
                            onRegistrationSuccess()
                        } else if (result == "Текст согласия обновился. Откройте его заново.") {
                            legalReload++
                        }
                    }
                }
            },
            enabled = !isLoading && documents != null && consentAccepted,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BlueColor)
        ) {
            Text(if (isLoading) "Регистрация..." else "Зарегистрироваться")
        }

        RulesButton()

        if (message.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = message,
                color = if (message == "Регистрация выполнена") Color(0xFF268A48) else Color.Red,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Уже есть аккаунт?",
                color = Color.Gray
            )

            TextButton(onClick = onLoginClick) {
                Text(
                    text = "Войти",
                    color = BlueColor
                )
            }
        }
    }
}

fun checkRegistrationData(
    name: String,
    email: String,
    password: String,
    repeatedPassword: String
): String {
    if (name.trim().length < 2) {
        return "Введите имя"
    }

    if (!email.contains("@") || !email.contains(".")) {
        return "Введите правильную почту"
    }

    if (password.length < 8) {
        return "Пароль должен содержать минимум 8 символов"
    }

    if (password != repeatedPassword) {
        return "Пароли не совпадают"
    }

    return "Регистрация выполнена"
}
