package com.example.kursach

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SearchBackground = Color(0xFFF5F7FB)
private val SearchBlue = Color(0xFF2F66E9)
private val SearchDark = Color(0xFF14213D)

@Composable
fun SearchScreen(
    userStore: UserStore,
    onItemClick: (LostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var items by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var cursors by remember { mutableStateOf<List<String?>>(listOf(null)) }
    var currentPage by remember { mutableIntStateOf(1) }
    var errorMessage by remember { mutableStateOf("") }

    fun loadPage(page: Int) {
        if (page - 1 >= cursors.size) return

        userStore.loadListings(
            cursor = cursors[page - 1],
            query = query.ifBlank { null },
            categoryId = selectedCategoryId
        ) { feed, error ->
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

    fun startNewSearch() {
        cursors = listOf(null)
        currentPage = 1
        loadPage(1)
    }

    LaunchedEffect(Unit) {
        userStore.loadLookups { loadedCategories, _, error ->
            categories = loadedCategories
            errorMessage = error
        }
        loadPage(1)
    }

    Column(
        modifier = modifier.fillMaxSize().background(SearchBackground)
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Поиск", color = SearchDark, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Что вы ищете?") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = {
                Icon(painterResource(R.drawable.ic_magnifying), contentDescription = "Поиск")
            }
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { startNewSearch() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SearchBlue)
        ) {
            Text("Найти")
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchFilter("Все", selectedCategoryId == null) {
                selectedCategoryId = null
                startNewSearch()
            }

            categories.forEach { category ->
                SearchFilter(category.name, selectedCategoryId == category.id) {
                    selectedCategoryId = category.id
                    startNewSearch()
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Результаты", color = SearchDark, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = Color.Red)
            Spacer(Modifier.height(10.dp))
        }

        if (items.isEmpty() && errorMessage.isEmpty()) {
            Text("Ничего не найдено", color = Color.Gray)
            Spacer(Modifier.height(10.dp))
        }

        items.forEach { item ->
            LostItemCard(item = item, onClick = { onItemClick(item) })
            Spacer(Modifier.height(10.dp))
        }

        PaginationControls(
            currentPage = currentPage,
            totalPages = cursors.size,
            onPageClick = { loadPage(it) }
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SearchFilter(title: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = SearchBlue)) {
            Text(title)
        }
    } else {
        OutlinedButton(onClick = onClick) { Text(title) }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchScreenPreview() {
    MaterialTheme { SearchScreen(UserStore(), onItemClick = {}) }
}
