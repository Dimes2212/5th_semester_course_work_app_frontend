package com.example.kursach

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val AddBackground = Color(0xFFF5F7FB)
private val AddBlue = Color(0xFF2F66E9)
private val AddDark = Color(0xFF14213D)
private const val MaxPhotoBytes = 5 * 1024 * 1024

@Composable
fun AddItemScreen(
    userStore: UserStore,
    onItemPublished: (LostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var itemType by remember { mutableStateOf("Потерял") }
    var title by remember { mutableStateOf("") }
    var placeDetails by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var locations by remember { mutableStateOf<List<Location>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var selectedLocation by remember { mutableStateOf<Location?>(null) }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var readingPhoto by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            readingPhoto = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val buffer = ByteArray(MaxPhotoBytes + 1)
                            var size = 0
                            while (size < buffer.size) {
                                val count = input.read(buffer, size, buffer.size - size)
                                if (count == -1) break
                                size += count
                            }
                            buffer.copyOf(size)
                        }
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        message = "Не удалось прочитать фотографию"
                    } else if (bytes.size > MaxPhotoBytes) {
                        message = "Фотография должна быть не больше 5 МБ"
                    } else {
                        photoBytes = bytes
                        message = ""
                    }
                } catch (_: IOException) {
                    message = "Не удалось прочитать фотографию"
                } catch (_: SecurityException) {
                    message = "Не удалось открыть выбранную фотографию"
                } finally {
                    readingPhoto = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        userStore.loadLookups { loadedCategories, loadedLocations, error ->
            categories = loadedCategories
            locations = loadedLocations
            selectedCategory = loadedCategories.firstOrNull()
            selectedLocation = loadedLocations.firstOrNull()
            message = error
        }
    }

    Column(
        modifier = modifier.fillMaxSize().background(AddBackground)
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Новое объявление", color = AddDark, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Text("Тип объявления", color = AddDark, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            TypeButton("Потерял", itemType == "Потерял", Modifier.weight(1f)) { itemType = "Потерял" }
            Spacer(Modifier.width(8.dp))
            TypeButton("Нашёл", itemType == "Нашёл", Modifier.weight(1f)) { itemType = "Нашёл" }
        }

        Spacer(Modifier.height(16.dp))
        Text("Категория", color = AddDark, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                TypeButton(category.name, selectedCategory?.id == category.id) {
                    selectedCategory = category
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Место", color = AddDark, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            locations.forEach { location ->
                TypeButton(location.name, selectedLocation?.id == location.id) {
                    selectedLocation = location
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Фотография", color = AddDark, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(120.dp)
                .background(Color.White, RoundedCornerShape(14.dp))
                .clickable(enabled = !readingPhoto && !isLoading) {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (photoBytes != null) {
                AsyncImage(
                    model = photoBytes,
                    contentDescription = "Заменить фотографию",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(painterResource(R.drawable.ic_plus), null, tint = AddBlue)
                    Text(
                        if (readingPhoto) "Открываем фото…" else "Выбрать фото из галереи",
                        color = AddBlue,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(title, { title = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            placeDetails,
            { placeDetails = it },
            label = { Text("Уточнение места") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            description,
            { description = it },
            label = { Text("Описание") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(message, color = Color.Red)
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (title.isBlank() || description.isBlank() || selectedCategory == null || selectedLocation == null) {
                    message = "Заполните поля и выберите категорию с местом"
                } else {
                    isLoading = true
                    message = ""
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                    dateFormat.timeZone = TimeZone.getTimeZone("UTC")

                    val request = ListingWriteRequest(
                        categoryId = selectedCategory!!.id,
                        locationId = selectedLocation!!.id,
                        locationDetails = placeDetails.ifBlank { null },
                        kind = if (itemType == "Нашёл") "found" else "lost",
                        title = title.trim(),
                        description = description.trim(),
                        eventAt = dateFormat.format(Date())
                    )

                    userStore.createListing(request, photoBytes) { listing, error ->
                        isLoading = false
                        message = error

                        if (listing != null) {
                            onItemPublished(listing.toLostItem())
                        }
                    }
                }
            },
            enabled = !isLoading && !readingPhoto,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AddBlue)
        ) {
            Text(if (isLoading) "Публикация..." else "Опубликовать")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TypeButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (selected) {
        Button(onClick, modifier, colors = ButtonDefaults.buttonColors(containerColor = AddBlue)) {
            Text(title)
        }
    } else {
        OutlinedButton(onClick, modifier) { Text(title) }
    }
}

@Preview(showBackground = true)
@Composable
fun AddItemScreenPreview() {
    MaterialTheme { AddItemScreen(UserStore(), onItemPublished = {}) }
}
