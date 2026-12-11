package com.finsnap.app.domain.repository

import com.finsnap.app.domain.model.AppSettings
import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<ExpenseTransaction>>
    fun observeById(id: Long): Flow<ExpenseTransaction?>
    suspend fun save(transaction: ExpenseTransaction): Long
    suspend fun delete(transaction: ExpenseTransaction)
    suspend fun restore(transaction: ExpenseTransaction)
    suspend fun getAllSnapshot(): List<ExpenseTransaction>
}

interface ExchangeRateRepository {
    fun observeRates(): Flow<List<CurrencyRate>>
    suspend fun refreshRates(): Result<Long>
    suspend fun convert(amount: Double, from: SupportedCurrency, to: SupportedCurrency): Double
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setDefaultCurrency(currency: SupportedCurrency)
    suspend fun setMonthlyBudgetInUsd(amountUsd: Double)
    suspend fun setBiometricLockEnabled(enabled: Boolean)
    suspend fun setDarkModeOverride(darkMode: Boolean?)
    suspend fun setLastRateSyncMillis(epochMillis: Long)
    suspend fun saveAuthSession(token: String, email: String, displayName: String)
    suspend fun clearAuthSession()
    suspend fun setLastCloudSyncMillis(epochMillis: Long)
}

interface CloudSyncRepository {
    suspend fun register(email: String, password: String, displayName: String): Result<Unit>
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun logout()
    suspend fun syncNow(): Result<Int>
}
