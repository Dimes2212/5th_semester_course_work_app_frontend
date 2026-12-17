package com.example.kursach

import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun correctDataReturnsSuccess() {
        val result = checkRegistrationData(
            name = "Иван",
            email = "ivan@mail.ru",
            password = "12345678",
            repeatedPassword = "12345678"
        )

        assertEquals("Регистрация выполнена", result)
    }

    @Test
    fun shortPasswordReturnsError() {
        val result = checkRegistrationData(
            name = "Иван",
            email = "ivan@mail.ru",
            password = "123",
            repeatedPassword = "123"
        )

        assertEquals("Пароль должен содержать минимум 8 символов", result)
    }

    @Test
    fun differentPasswordsReturnError() {
        val result = checkRegistrationData(
            name = "Иван",
            email = "ivan@mail.ru",
            password = "12345678",
            repeatedPassword = "87654321"
        )

        assertEquals("Пароли не совпадают", result)
    }

}
