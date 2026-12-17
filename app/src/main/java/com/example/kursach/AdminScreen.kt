package com.example.kursach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val AdminBlue = Color(0xFF2F66E9)
private val AdminDark = Color(0xFF14213D)
private val AdminBackground = Color(0xFFF5F7FB)

@Composable
fun AdminScreen(userStore: UserStore, onLogoutClick: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val keyboardVisible = isKeyboardVisible()

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            if (!keyboardVisible) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selectedTab == 0,
                        { selectedTab = 0 },
                        { Icon(painterResource(R.drawable.ic_user_auth), "Пользователи") },
                        label = { Text("Пользователи") }
                    )
                    NavigationBarItem(
                        selectedTab == 1,
                        { selectedTab = 1 },
                        { Icon(painterResource(R.drawable.ic_catalog), "Объявления") },
                        label = { Text("Объявления") }
                    )
                    NavigationBarItem(
                        selectedTab == 2,
                        { selectedTab = 2 },
                        { Icon(painterResource(R.drawable.ic_catalog), null) },
                        label = { Text("Жалобы") }
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().background(AdminBackground)
                .padding(paddingValues).padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CampusLost", color = AdminBlue, fontWeight = FontWeight.Bold)
                        Text("Панель администратора", color = AdminDark, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onLogoutClick,
                        Modifier.height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AdminBlue)
                    ) {
                        Text("Выйти", color = AdminBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (selectedTab == 0) {
                AdminUsersContent(userStore, Modifier.weight(1f))
            } else if (selectedTab == 1) {
                AdminListingsContent(userStore, Modifier.weight(1f))
            } else {
                ModerationReportsScreen(userStore, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AdminUsersContent(userStore: UserStore, modifier: Modifier = Modifier) {
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var errorMessage by remember { mutableStateOf("") }

    fun reload() {
        userStore.loadAdminUsers { result, error ->
            users = result
            errorMessage = error
        }
    }

    LaunchedEffect(Unit) { reload() }

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Пользователи", color = AdminDark, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (errorMessage.isNotEmpty()) Text(errorMessage, color = Color.Red)

        users.forEach { user ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(14.dp)) {
                    Text(user.name, color = AdminDark, fontWeight = FontWeight.Bold)
                    Text(user.email, color = Color.Gray)
                    Text(
                        if (user.deletedAt != null) "Удалён" else if (user.blockedAt != null) "Заблокирован" else "Активен",
                        color = if (user.deletedAt != null || user.blockedAt != null) Color(0xFFD64545) else Color(0xFF268A48)
                    )

                    if (user.role != "admin" && user.deletedAt == null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                userStore.setUserBlocked(user.id, user.blockedAt == null) { _, error ->
                                    errorMessage = error
                                    reload()
                                }
                            }
                        ) {
                            Text(if (user.blockedAt == null) "Заблокировать" else "Разблокировать")
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AdminListingsContent(userStore: UserStore, modifier: Modifier = Modifier) {
    var listings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var openedListing by remember { mutableStateOf<Listing?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    fun reload() {
        userStore.loadAdminListings { result, error ->
            listings = result
            errorMessage = error
        }
    }

    LaunchedEffect(Unit) { reload() }

    if (openedListing != null) {
        AdminListingDetails(
            listing = openedListing!!,
            onBack = { openedListing = null },
            onChangeStatus = {
                userStore.setAdminListingHidden(openedListing!!.id, openedListing!!.deletedAt == null) { result, error ->
                    errorMessage = error
                    if (result != null) openedListing = result
                    reload()
                }
            },
            modifier = modifier
        )
        return
    }

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Объявления", color = AdminDark, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (errorMessage.isNotEmpty()) Text(errorMessage, color = Color.Red)

        listings.forEach { listing ->
            Card(
                Modifier.fillMaxWidth().clickable { openedListing = listing },
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(listing.title, color = AdminDark, fontWeight = FontWeight.Bold)
                        if (listing.reported) {
                            Text(
                                "Есть жалоба",
                                color = Color(0xFF8A240C),
                                modifier = Modifier.padding(vertical = 4.dp)
                                    .background(Color(0xFFFFE6D9), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            if (listing.deletedAt == null) "Активно" else "Скрыто",
                            color = if (listing.deletedAt == null) Color(0xFF268A48) else Color(0xFFD64545)
                        )
                    }
                    Icon(painterResource(R.drawable.ic_right), "Открыть", tint = Color.Gray)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AdminListingDetails(
    listing: Listing,
    onBack: () -> Unit,
    onChangeStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        TextButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_right), "Назад", Modifier.rotate(180f), tint = AdminBlue)
            Text("Назад", color = AdminBlue)
        }
        Box(
            Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFEAF1FF), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (listing.photos.isNotEmpty()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(listing.photos.first().url)
                        .memoryCacheKey(listing.photos.first().url.substringBefore("?"))
                        .diskCacheKey(listing.photos.first().url.substringBefore("?"))
                        .build(),
                    contentDescription = listing.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("Фотография отсутствует", color = AdminBlue)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(listing.title, color = AdminDark, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(listing.locationDetails ?: "Место №${listing.locationId}", color = Color.Gray)
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Text(listing.description, Modifier.padding(14.dp), color = AdminDark)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onChangeStatus,
            Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AdminBlue)
        ) {
            Text(if (listing.deletedAt == null) "Скрыть объявление" else "Восстановить объявление")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdminScreenPreview() {
    MaterialTheme { AdminScreen(UserStore(), {}) }
}
