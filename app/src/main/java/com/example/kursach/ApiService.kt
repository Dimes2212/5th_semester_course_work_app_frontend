package com.example.kursach

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class RegisterRequest(
    @SerializedName("full_name") val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val repeatedPassword: String,
    @SerializedName("device_name") val deviceName: String = "Android",
    @SerializedName("consent_version") val consentVersion: String
)

data class LegalDocuments(
    @SerializedName("privacy_url") val privacyUrl: String,
    @SerializedName("consent_url") val consentUrl: String,
    @SerializedName("consent_version") val consentVersion: String,
    @SerializedName("support_email") val supportEmail: String
)

data class ChatSafety(
    @SerializedName("blocked_by_me") val blockedByMe: Boolean,
    @SerializedName("can_send") val canSend: Boolean
)

data class ChatReportRequest(
    @SerializedName("message_id") val messageId: String?,
    val reason: String
)

data class ModerationReport(
    val id: String,
    val kind: String,
    val reason: String,
    val excerpt: String? = null,
    @SerializedName("target_user_id") val targetUserId: String,
    @SerializedName("target_user_name") val targetUserName: String? = null
)

data class ModerationDecision(val action: String)

data class LoginRequest(
    val email: String,
    val password: String,
    @SerializedName("device_name") val deviceName: String = "Android"
)

data class RefreshRequest(@SerializedName("refresh_token") val refreshToken: String)
data class NameRequest(@SerializedName("full_name") val name: String)
data class MessageRequest(val text: String)

data class User(
    val id: String,
    @SerializedName("full_name") val name: String,
    val email: String,
    val role: String,
    @SerializedName("deleted_at") val deletedAt: String? = null,
    @SerializedName("blocked_at") val blockedAt: String? = null
)

data class Tokens(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String
)

data class AuthResponse(val user: User, val tokens: Tokens)

data class Category(val id: Int, val slug: String, val name: String)

data class Location(
    val id: Int,
    val name: String,
    val address: String? = null
)

data class ListingPhoto(
    val id: String,
    val url: String,
    val position: Int
)

data class Listing(
    val id: String,
    @SerializedName("author_id") val authorId: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("location_details") val locationDetails: String? = null,
    val kind: String,
    val title: String,
    val description: String,
    @SerializedName("event_at") val eventAt: String,
    val status: String,
    val photos: List<ListingPhoto> = emptyList(),
    @SerializedName("deleted_at") val deletedAt: String? = null,
    val reported: Boolean = false
)

data class ListingFeed(
    val items: List<Listing>,
    @SerializedName("next_cursor") val nextCursor: String? = null,
    @SerializedName("has_more") val hasMore: Boolean
)

data class ListingWriteRequest(
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("location_details") val locationDetails: String?,
    val kind: String,
    val title: String,
    val description: String,
    @SerializedName("event_at") val eventAt: String
)

data class Conversation(
    val id: String,
    @SerializedName("listing_id") val listingId: String,
    @SerializedName("listing_title") val listingTitle: String,
    @SerializedName("last_message_text") val lastMessageText: String? = null
)

data class Message(
    val id: String,
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("sender_id") val senderId: String,
    val text: String,
    @SerializedName("created_at") val createdAt: String
)

interface ApiService {
    @GET("api/v1/legal")
    suspend fun getLegalDocuments(): LegalDocuments

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): AuthResponse

    @POST("api/v1/auth/logout")
    suspend fun logout(
        @Header("Authorization") token: String,
        @Body request: RefreshRequest
    ): Response<Unit>

    @GET("api/v1/categories")
    suspend fun getCategories(): List<Category>

    @GET("api/v1/locations")
    suspend fun getLocations(): List<Location>

    @GET("api/v1/me")
    suspend fun getProfile(@Header("Authorization") token: String): User

    @PATCH("api/v1/me")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body request: NameRequest
    ): User

    @GET("api/v1/me/listings")
    suspend fun getMyListings(@Header("Authorization") token: String): List<Listing>

    @DELETE("api/v1/me")
    suspend fun deleteAccount(@Header("Authorization") token: String)

    @GET("api/v1/listings")
    suspend fun getListings(
        @Query("cursor") cursor: String? = null,
        @Query("q") query: String? = null,
        @Query("kind") kind: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("location_id") locationId: Int? = null
    ): ListingFeed

    @GET("api/v1/listings/{id}")
    suspend fun getListing(@Path("id") id: String): Listing

    @POST("api/v1/listings/{id}/report")
    suspend fun reportListing(
        @Header("Authorization") token: String,
        @Path("id") id: String
    )

    @POST("api/v1/listings")
    suspend fun createListing(
        @Header("Authorization") token: String,
        @Body request: ListingWriteRequest
    ): Listing

    @PUT("api/v1/listings/{id}")
    suspend fun updateListing(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: ListingWriteRequest
    ): Listing

    @DELETE("api/v1/listings/{id}")
    suspend fun deleteListing(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Unit>

    @POST("api/v1/listings/{id}/resolve")
    suspend fun resolveListing(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Listing

    @Multipart
    @POST("api/v1/listings/{id}/photos")
    suspend fun uploadPhoto(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Part photo: MultipartBody.Part
    ): ListingPhoto

    @DELETE("api/v1/listings/{listingId}/photos/{photoId}")
    suspend fun deletePhoto(
        @Header("Authorization") token: String,
        @Path("listingId") listingId: String,
        @Path("photoId") photoId: String
    ): Response<Unit>

    @POST("api/v1/listings/{id}/conversations")
    suspend fun startConversation(
        @Header("Authorization") token: String,
        @Path("id") listingId: String
    ): Conversation

    @GET("api/v1/me/conversations")
    suspend fun getConversations(@Header("Authorization") token: String): List<Conversation>

    @GET("api/v1/conversations/{id}/messages")
    suspend fun getMessages(
        @Header("Authorization") token: String,
        @Path("id") conversationId: String
    ): List<Message>

    @POST("api/v1/conversations/{id}/messages")
    suspend fun sendMessage(
        @Header("Authorization") token: String,
        @Path("id") conversationId: String,
        @Body request: MessageRequest
    ): Message

    @GET("api/v1/conversations/{id}/safety")
    suspend fun getChatSafety(@Header("Authorization") token: String, @Path("id") id: String): ChatSafety

    @PUT("api/v1/conversations/{id}/block")
    suspend fun blockChatUser(@Header("Authorization") token: String, @Path("id") id: String): ChatSafety

    @DELETE("api/v1/conversations/{id}/block")
    suspend fun unblockChatUser(@Header("Authorization") token: String, @Path("id") id: String): ChatSafety

    @POST("api/v1/conversations/{id}/reports")
    suspend fun reportChat(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: ChatReportRequest
    )

    @GET("api/v1/admin/reports")
    suspend fun getModerationReports(@Header("Authorization") token: String): List<ModerationReport>

    @PATCH("api/v1/admin/reports/{id}")
    suspend fun decideModerationReport(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body decision: ModerationDecision
    )

    @GET("api/v1/admin/users")
    suspend fun getAdminUsers(@Header("Authorization") token: String): List<User>

    @PATCH("api/v1/admin/users/{id}/status")
    suspend fun setUserBlocked(
        @Header("Authorization") token: String,
        @Path("id") userId: String,
        @Query("blocked") blocked: Boolean
    ): User

    @GET("api/v1/admin/listings")
    suspend fun getAdminListings(@Header("Authorization") token: String): List<Listing>

    @DELETE("api/v1/admin/listings/{id}")
    suspend fun hideAdminListing(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Listing

    @PATCH("api/v1/admin/listings/{id}/restore")
    suspend fun restoreAdminListing(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Listing
}

object ApiClient {
    const val BASE_URL = "https://easy-jaguar-0975.a.tuna.free/"
    const val CHAT_WS_URL = "wss://easy-jaguar-0975.a.tuna.free/api/v1/ws"

    val api: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
}
