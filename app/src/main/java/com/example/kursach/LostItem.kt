package com.example.kursach

data class LostItem(
    val id: String = "",
    val title: String,
    val place: String,
    val status: String,
    val description: String,
    val photoUrl: String? = null,
    val authorId: String = ""
)

fun Listing.toLostItem(): LostItem {
    return LostItem(
        id = id,
        title = title,
        place = locationDetails ?: "Место №$locationId",
        status = if (kind == "found") "Найдено" else "Потеряно",
        description = description,
        photoUrl = photos.firstOrNull()?.url,
        authorId = authorId
    )
}

val mockLostItems = listOf(
    LostItem(
        title = "Найдены ключи",
        place = "В86, 1 этаж",
        status = "Найдено",
        description = "Связка из трёх ключей найдена возле аудитории."
    ),
    LostItem(
        title = "Потерян рюкзак",
        place = "В78",
        status = "Потеряно",
        description = "Чёрный рюкзак с тетрадями и зарядным устройством."
    ),
    LostItem(
        title = "Найдены наушники",
        place = "В78, аудитория 204",
        status = "Найдено",
        description = "Беспроводные наушники в белом чехле."
    )
)

val mockSearchItems = mockLostItems + LostItem(
    title = "Потерян студенческий билет",
    place = "Главный корпус",
    status = "Потеряно",
    description = "Студенческий билет в синей обложке. Возможно, оставлен возле гардероба."
)
