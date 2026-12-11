package com.finsnap.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Header

data class AuthRequest(
    val email: String,
    val password: String,
    val displayName: String? = null
)

data class UserDto(
    val id: Long,
    val email: String,
    val displayName: String,
    val defaultCurrency: String,
    val monthlyBudgetUsd: Double
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class SyncTransactionDto(
    val id: Long? = null,
    val clientId: String,
    val merchant: String,
    val amount: Double,
    val currencyCode: String,
    val type: String,
    val category: String,
    val dateEpochMillis: Long,
    val note: String,
    val scannedFromReceipt: Boolean,
    val updatedAtEpochMillis: Long = 0L,
    val deleted: Boolean = false
)

data class SyncRequest(
    val lastSyncEpochMillis: Long,
    val changes: List<SyncTransactionDto>
)

data class SyncResponse(
    val accepted: Int,
    val serverTimeMillis: Long,
    val items: List<SyncTransactionDto>
)

data class RemoteSettingsDto(
    val defaultCurrency: String,
    val monthlyBudgetUsd: Double
)

/**
 * Retrofit contract for the FinSnap Node.js + SQLite REST backend (`backend/src/server.js`).
 * Default Emulator Base URL: http://10.0.2.2:8080/api/v1/
 */
interface FinSnapApi {
    @POST("auth/register")
    suspend fun register(@Body request: AuthRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body request: AuthRequest): AuthResponse

    @GET("auth/me")
    suspend fun me(@Header("Authorization") bearer: String): UserDto

    @POST("transactions/sync")
    suspend fun syncTransactions(
        @Header("Authorization") bearer: String,
        @Body request: SyncRequest
    ): SyncResponse

    @PUT("settings")
    suspend fun updateSettings(
        @Header("Authorization") bearer: String,
        @Body settings: RemoteSettingsDto
    ): RemoteSettingsDto

    companion object {
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8080/api/v1/"
    }
}
