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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale

private val MainBackgroundColor = Color(0xFFF5F7FB)
private val MainBlueColor = Color(0xFF2F66E9)
private val MainDarkColor = Color(0xFF14213D)

@Composable
fun MainScreen(userStore: UserStore, onLogoutClick: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var openedItem by remember { mutableStateOf<LostItem?>(null) }
    val currentUser by userStore.currentUser.collectAsStateWithLifecycle()
    val keyboardVisible = isKeyboardVisible()

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            if (!keyboardVisible) {
                BottomNavigationBar(
                    selectedTab = selectedTab,
                    onTabClick = {
                        selectedTab = it
                        openedItem = null
                    }
                )
            }
        }
    ) { paddingValues ->
        val screenModifier = Modifier.padding(paddingValues)

        if (openedItem != null) {
            ItemDetailsScreen(
                item = openedItem!!,
                onBackClick = { openedItem = null },
                onMessageClick = {
                    userStore.startConversation(openedItem!!.id) { error ->
                        if (error.isEmpty()) {
                            openedItem = null
                            selectedTab = 3
                        }
                    }
                },
                isOwner = openedItem!!.authorId == currentUser?.id,
                onDeleteClick = {
                    userStore.deleteListing(openedItem!!.id) { openedItem = null }
                },
                onResolveClick = {
                    userStore.resolveListing(openedItem!!.id) { openedItem = null }
                },
                onReportClick = { onResult ->
                    userStore.reportListing(openedItem!!.id, onResult)
                },
                modifier = screenModifier
            )
        } else if (selectedTab == 0) {
            HomeContent(
                userStore = userStore,
                userName = currentUser?.name ?: "Пользователь",
                onSearchClick = { selectedTab = 1 },
                onAddClick = { selectedTab = 2 },
                onItemClick = { openedItem = it },
                modifier = screenModifier
            )
        } else if (selectedTab == 1) {
            SearchScreen(
                userStore = userStore,
                onItemClick = { openedItem = it },
                modifier = screenModifier
            )
        } else if (selectedTab == 2) {
            AddItemScreen(
                userStore = userStore,
                onItemPublished = { openedItem = it },
                modifier = screenModifier
            )
        } else if (selectedTab == 3) {
            ChatScreen(userStore = userStore, modifier = screenModifier)
        } else {
            ProfileScreen(
                userStore = userStore,
                onItemClick = { openedItem = it },
                onLogoutClick = onLogoutClick,
                modifier = screenModifier
            )
        }
    }
}

@Composable
fun BottomNavigationBar(selectedTab: Int, onTabClick: (Int) -> Unit) {
    val titles = listOf("Главная", "Поиск", "Добавить", "Чаты", "Профиль")
    val icons = listOf(
        R.drawable.ic_home,
        R.drawable.ic_magnifying,
        R.drawable.ic_plus,
        R.drawable.ic_catalog,
        R.drawable.ic_user_auth
    )

    NavigationBar(containerColor = Color.White) {
        titles.forEachIndexed { index, title ->
            NavigationBarItem(
                selected = selectedTab == index,
                onClick = { onTabClick(index) },
                icon = {
                    Icon(
                        painter = painterResource(icons[index]),
                        contentDescription = title,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = { Text(title, fontSize = 10.sp) }
            )
        }
    }
}

@Composable
fun HomeContent(
    userStore: UserStore,
    userName: String,
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (LostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPage by remember { mutableIntStateOf(1) }
    var items by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var cursors by remember { mutableStateOf<List<String?>>(listOf(null)) }
    var errorMessage by remember { mutableStateOf("") }

    fun loadPage(page: Int) {
        if (page - 1 >= cursors.size) return
        val cursor = cursors[page - 1]

        userStore.loadListings(cursor = cursor) { feed, error ->
            errorMessage = error

            if (feed != null) {
                items = feed.items.map { it.toLostItem() }
                currentPage = page

                if (feed.hasMore && feed.nextCursor != null && cursors.size == page) {
                    cursors = cursors + feed.nextCursor
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadPage(1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MainBackgroundColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("CampusLost", color = MainBlueColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Привет, $userName!",
                    color = MainDarkColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onSearchClick),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_magnifying),
                    contentDescription = "Поиск",
                    tint = Color.Gray
                )
                Text("  Поиск объявлений", color = Color.Gray)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionCard("Я потерял", "Создать объявление", MainBlueColor, Modifier.weight(1f), onAddClick)
            ActionCard("Я нашёл", "Помочь владельцу", MainDarkColor, Modifier.weight(1f), onAddClick)
        }

        Spacer(Modifier.height(14.dp))
        Text("Последние объявления", color = MainDarkColor, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = Color.Red)
            Spacer(Modifier.height(6.dp))
        }

        items.forEach { item ->
            LostItemCard(
                item = item,
                onClick = { onItemClick(item) },
                compact = true
            )
            Spacer(Modifier.height(6.dp))
        }

        PaginationControls(
            currentPage = currentPage,
            totalPages = cursors.size,
            onPageClick = { loadPage(it) }
        )
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
fun PaginationControls(
    currentPage: Int,
    totalPages: Int,
    onPageClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PaginationArrow(
            enabled = currentPage > 1,
            pointsLeft = true,
            onClick = { onPageClick(currentPage - 1) }
        )

        for (page in 1..totalPages) {
            val pageIsSelected = page == currentPage

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (pageIsSelected) MainBlueColor else Color.White,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onPageClick(page) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = page.toString(),
                    color = if (pageIsSelected) Color.White else MainDarkColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        PaginationArrow(
            enabled = currentPage < totalPages,
            pointsLeft = false,
            onClick = { onPageClick(currentPage + 1) }
        )
    }
}

@Composable
private fun PaginationArrow(
    enabled: Boolean,
    pointsLeft: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_right),
            contentDescription = if (pointsLeft) "Предыдущая страница" else "Следующая страница",
            modifier = if (pointsLeft) Modifier.rotate(180f) else Modifier,
            tint = if (enabled) MainBlueColor else Color.LightGray
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(80.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(5.dp))
            Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
}

@Composable
fun LostItemCard(
    item: LostItem,
    onClick: () -> Unit,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val cardPadding = if (compact) 8.dp else 10.dp
    val photoSize = if (compact) 54.dp else 60.dp

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.padding(cardPadding), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(photoSize).background(Color(0xFFEAF1FF), RoundedCornerShape(12.dp)),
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
                        modifier = Modifier.size(photoSize)
                    )
                } else {
                    Text("Фото", color = MainBlueColor, fontSize = 12.sp)
                }
            }

            Column(modifier = Modifier.padding(start = 14.dp).weight(1f)) {
                Text(item.title, color = MainDarkColor, fontWeight = FontWeight.Bold)
                Text(item.place, color = Color.Gray, fontSize = 13.sp)
                Text(
                    item.status,
                    color = if (item.status == "Найдено") Color(0xFF268A48) else Color(0xFFD64545),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Icon(
                painter = painterResource(R.drawable.ic_right),
                contentDescription = "Открыть объявление",
                tint = Color.Gray
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MaterialTheme { MainScreen(UserStore(), onLogoutClick = {}) }
}
