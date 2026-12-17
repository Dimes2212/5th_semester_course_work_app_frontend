package com.example.kursach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale

@Composable
fun ItemDetailsScreen(
    item: LostItem,
    onBackClick: () -> Unit,
    onMessageClick: () -> Unit,
    isOwner: Boolean = false,
    onDeleteClick: () -> Unit = {},
    onResolveClick: () -> Unit = {},
    onReportClick: ((String) -> Unit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sendingReport by remember(item.id) { mutableStateOf(false) }
    var reportSent by remember(item.id) { mutableStateOf(false) }
    var reportError by remember(item.id) { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFFF5F7FB))
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Назад"
                )
                Text(" Назад")
            }
            Text("Объявление", color = Color(0xFF14213D), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(330.dp)
                .background(Color(0xFFEAF1FF), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (item.photoUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.photoUrl)
                        .memoryCacheKey(item.photoUrl.substringBefore("?"))
                        .diskCacheKey(item.photoUrl.substringBefore("?"))
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Фотография отсутствует", color = Color(0xFF2F66E9))
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            item.status,
            color = if (item.status == "Найдено") Color(0xFF268A48) else Color(0xFFD64545),
            fontWeight = FontWeight.Bold
        )
        Text(item.title, color = Color(0xFF14213D), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Место: ${item.place}", color = Color.Gray)
        Spacer(Modifier.height(18.dp))

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Описание", color = Color(0xFF14213D), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(item.description, color = Color.Gray)
            }
        }

        Spacer(Modifier.height(24.dp))
        if (isOwner) {
            Button(
                onClick = onResolveClick,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F66E9))
            ) {
                Text("Завершить объявление")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDeleteClick, modifier = Modifier.fillMaxWidth()) {
                Text("Удалить объявление", color = Color(0xFFD64545))
            }
        } else {
            Button(
                onClick = onMessageClick,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F66E9))
            ) {
                Text("Написать владельцу")
            }
            TextButton(
                enabled = !sendingReport && !reportSent,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    sendingReport = true
                    reportError = ""
                    onReportClick { error ->
                        sendingReport = false
                        reportSent = error.isEmpty()
                        reportError = error
                    }
                }
            ) {
                Text(if (reportSent) "Жалоба отправлена" else "Пожаловаться")
            }
            if (reportError.isNotEmpty()) {
                Text(reportError, color = Color.Red)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ItemDetailsPreview() {
    MaterialTheme {
        ItemDetailsScreen(mockLostItems.first(), {}, {})
    }
}
