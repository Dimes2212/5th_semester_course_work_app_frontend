package com.example.kursach

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

class UserStore : ViewModel() {
    private var sessionPreferences: SharedPreferences? = null
    private val _restoringSession = MutableStateFlow(false)
    val restoringSession = _restoringSession.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _selectedConversation = MutableStateFlow<Conversation?>(null)
    val selectedConversation: StateFlow<Conversation?> = _selectedConversation.asStateFlow()

    var accessToken = ""
        private set

    var refreshToken = ""
        private set

    fun restoreSession(context: Context) {
        if (sessionPreferences != null) return

        val preferences = context.getSharedPreferences("session", Context.MODE_PRIVATE)
        sessionPreferences = preferences
        val savedToken = preferences.getString("refresh_token", null) ?: return

        _restoringSession.value = true
        viewModelScope.launch {
            try {
                saveLoginData(ApiClient.api.refresh(RefreshRequest(savedToken)))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error is HttpException && error.code() == 401) {
                    preferences.edit().remove("refresh_token").apply()
                }
            } finally {
                _restoringSession.value = false
            }
        }
    }

    private fun token(): String {
        return "Bearer $accessToken"
    }

    private fun errorText(error: Exception): String {
        if (error is IOException) {
            return "Не удалось подключиться к серверу"
        }

        if (error is HttpException) {
            val serverError = error.response()?.errorBody()?.string() ?: ""

            if (serverError.contains("account_blocked")) {
                return "Этот аккаунт заблокирован"
            }

            if (serverError.contains("invalid_credentials")) {
                return "Неверная почта или пароль"
            }
            if (serverError.contains("conversation_blocked")) {
                return "Отправка сообщений в этот чат ограничена"
            }
            if (serverError.contains("consent_version_mismatch")) {
                return "Текст согласия обновился. Откройте его заново."
            }
        }

        return "Сервер отклонил запрос"
    }

    fun register(
        name: String,
        email: String,
        password: String,
        repeatedPassword: String,
        consentVersion: String,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val response = ApiClient.api.register(
                    RegisterRequest(name.trim(), email.trim(), password, repeatedPassword, consentVersion = consentVersion)
                )
                saveLoginData(response)
                onResult("Регистрация выполнена")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun login(email: String, password: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = ApiClient.api.login(LoginRequest(email.trim(), password))
                saveLoginData(response)
                onResult("Вход выполнен")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    private fun saveLoginData(response: AuthResponse) {
        accessToken = response.tokens.accessToken
        refreshToken = response.tokens.refreshToken
        sessionPreferences?.edit()?.putString("refresh_token", refreshToken)?.apply()
        _currentUser.value = response.user
    }

    fun loadLookups(onResult: (List<Category>, List<Location>, String) -> Unit) {
        viewModelScope.launch {
            try {
                val categories = ApiClient.api.getCategories()
                val locations = ApiClient.api.getLocations()
                onResult(categories, locations, "")
            } catch (error: Exception) {
                onResult(emptyList(), emptyList(), errorText(error))
            }
        }
    }

    fun loadListings(
        cursor: String? = null,
        query: String? = null,
        kind: String? = null,
        categoryId: Int? = null,
        onResult: (ListingFeed?, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val feed = ApiClient.api.getListings(cursor, query, kind, categoryId)
                onResult(feed, "")
            } catch (error: Exception) {
                onResult(null, errorText(error))
            }
        }
    }

    fun createListing(
        request: ListingWriteRequest,
        photoBytes: ByteArray?,
        onResult: (Listing?, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val listing = ApiClient.api.createListing(token(), request)

                if (photoBytes != null) {
                    val body = photoBytes.toRequestBody("image/jpeg".toMediaType())
                    val part = MultipartBody.Part.createFormData("photo", "photo.jpg", body)
                    ApiClient.api.uploadPhoto(token(), listing.id, part)
                }

                onResult(ApiClient.api.getListing(listing.id), "")
            } catch (error: Exception) {
                onResult(null, errorText(error))
            }
        }
    }

    fun loadMyListings(onResult: (List<Listing>, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.getMyListings(token()), "")
            } catch (error: Exception) {
                onResult(emptyList(), errorText(error))
            }
        }
    }

    fun updateName(newName: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                _currentUser.value = ApiClient.api.updateProfile(token(), NameRequest(newName.trim()))
                onResult("Имя сохранено")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun deleteListing(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                ApiClient.api.deleteListing(token(), id)
                onResult("Объявление удалено")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun resolveListing(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                ApiClient.api.resolveListing(token(), id)
                onResult("Объявление завершено")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun startConversation(listingId: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                _selectedConversation.value = ApiClient.api.startConversation(token(), listingId)
                onResult("")
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun selectConversation(conversation: Conversation?) {
        _selectedConversation.value = conversation
    }

    fun loadConversations(onResult: (List<Conversation>, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.getConversations(token()), "")
            } catch (error: Exception) {
                onResult(emptyList(), errorText(error))
            }
        }
    }

    suspend fun loadMessages(conversationId: String, onResult: (List<Message>, String) -> Unit) {
        try {
            onResult(ApiClient.api.getMessages(token(), conversationId), "")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            onResult(emptyList(), errorText(error))
        }
    }

    fun sendMessage(conversationId: String, text: String, onResult: (Message?, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.sendMessage(token(), conversationId, MessageRequest(text)), "")
            } catch (error: Exception) {
                onResult(null, errorText(error))
            }
        }
    }

    fun loadAdminUsers(onResult: (List<User>, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.getAdminUsers(token()), "")
            } catch (error: Exception) {
                onResult(emptyList(), errorText(error))
            }
        }
    }

    suspend fun loadLegalDocuments() = request { ApiClient.api.getLegalDocuments() }

    suspend fun loadChatSafety(id: String) = request { ApiClient.api.getChatSafety(token(), id) }

    suspend fun setChatBlocked(id: String, blocked: Boolean) = request {
        if (blocked) ApiClient.api.blockChatUser(token(), id)
        else ApiClient.api.unblockChatUser(token(), id)
    }

    suspend fun reportChat(id: String, messageId: String?, reason: String) = request {
        ApiClient.api.reportChat(token(), id, ChatReportRequest(messageId, reason))
    }

    suspend fun loadModerationReports() = request { ApiClient.api.getModerationReports(token()) }

    suspend fun decideModerationReport(id: String, action: String) = request {
        ApiClient.api.decideModerationReport(token(), id, ModerationDecision(action))
    }

    private suspend fun <T> request(block: suspend () -> T): Pair<T?, String> {
        return try {
            block() to ""
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            null to errorText(error)
        }
    }

    fun setUserBlocked(userId: String, blocked: Boolean, onResult: (User?, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.setUserBlocked(token(), userId, blocked), "")
            } catch (error: Exception) {
                onResult(null, errorText(error))
            }
        }
    }

    fun loadAdminListings(onResult: (List<Listing>, String) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(ApiClient.api.getAdminListings(token()), "")
            } catch (error: Exception) {
                onResult(emptyList(), errorText(error))
            }
        }
    }

    fun setAdminListingHidden(listingId: String, hidden: Boolean, onResult: (Listing?, String) -> Unit) {
        viewModelScope.launch {
            try {
                val listing = if (hidden) {
                    ApiClient.api.hideAdminListing(token(), listingId)
                } else {
                    ApiClient.api.restoreAdminListing(token(), listingId)
                }
                onResult(listing, "")
            } catch (error: Exception) {
                onResult(null, errorText(error))
            }
        }
    }

    fun reportListing(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                ApiClient.api.reportListing(token(), id)
                onResult("")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    fun deleteAccount(onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                ApiClient.api.deleteAccount(token())
                clearSession()
                onResult("")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onResult(errorText(error))
            }
        }
    }

    private fun clearSession() {
        sessionPreferences?.edit()?.remove("refresh_token")?.apply()
        _currentUser.value = null
        _selectedConversation.value = null
        accessToken = ""
        refreshToken = ""
    }

    fun logout(onFinished: () -> Unit = {}) {
        sessionPreferences?.edit()?.remove("refresh_token")?.apply()
        viewModelScope.launch {
            try {
                if (accessToken.isNotEmpty() && refreshToken.isNotEmpty()) {
                    ApiClient.api.logout(token(), RefreshRequest(refreshToken))
                }
            } catch (_: Exception) {
                // Даже если сервер недоступен, локально всё равно выходим.
            }

            clearSession()
            onFinished()
        }
    }
}
