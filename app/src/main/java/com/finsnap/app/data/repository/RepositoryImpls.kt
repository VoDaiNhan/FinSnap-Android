package com.finsnap.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.finsnap.app.data.local.ExchangeRateDao
import com.finsnap.app.data.local.ExchangeRateEntity
import com.finsnap.app.data.local.TransactionDao
import com.finsnap.app.data.local.TransactionEntity
import com.finsnap.app.data.remote.AuthRequest
import com.finsnap.app.data.remote.ExchangeRateApi
import com.finsnap.app.data.remote.FinSnapApi
import com.finsnap.app.data.remote.SyncRequest
import com.finsnap.app.data.remote.SyncTransactionDto
import com.finsnap.app.domain.model.AppSettings
import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.repository.CloudSyncRepository
import com.finsnap.app.domain.repository.ExchangeRateRepository
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import com.finsnap.app.domain.usecase.ConvertCurrencyUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "finsnap_settings")

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao
) : TransactionRepository {

    override fun observeAll(): Flow<List<ExpenseTransaction>> =
        transactionDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<ExpenseTransaction?> =
        transactionDao.observeById(id).map { it?.toDomain() }

    override suspend fun save(transaction: ExpenseTransaction): Long =
        transactionDao.upsert(TransactionEntity.fromDomain(transaction, pendingSync = true, deleted = false))

    override suspend fun delete(transaction: ExpenseTransaction) {
        transactionDao.softDelete(transaction.id)
    }

    override suspend fun restore(transaction: ExpenseTransaction) {
        transactionDao.upsert(TransactionEntity.fromDomain(transaction, pendingSync = true, deleted = false))
    }

    override suspend fun getAllSnapshot(): List<ExpenseTransaction> =
        transactionDao.getAllSnapshot().map { it.toDomain() }
}

@Singleton
class ExchangeRateRepositoryImpl @Inject constructor(
    private val exchangeRateDao: ExchangeRateDao,
    private val api: ExchangeRateApi,
    private val settingsRepository: SettingsRepository,
    private val convertCurrencyUseCase: ConvertCurrencyUseCase
) : ExchangeRateRepository {

    override fun observeRates(): Flow<List<CurrencyRate>> =
        exchangeRateDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refreshRates(): Result<Long> = runCatching {
        val response = api.getLatestRates("USD")
        val updatedMillis = response.lastUpdateUnixSeconds * 1000L
        val supportedCodes = SupportedCurrency.entries.map { it.code }.toSet()
        val entities = response.rates
            .filterKeys { it.uppercase() in supportedCodes }
            .map { (code, value) ->
                ExchangeRateEntity(
                    code = code.uppercase(),
                    rateFromUsd = value,
                    lastUpdatedEpochMillis = updatedMillis
                )
            }
        if (entities.isNotEmpty()) {
            exchangeRateDao.upsertAll(entities)
            settingsRepository.setLastRateSyncMillis(System.currentTimeMillis())
        }
        updatedMillis
    }

    override suspend fun convert(
        amount: Double,
        from: SupportedCurrency,
        to: SupportedCurrency
    ): Double {
        val cachedRates = exchangeRateDao.getAllSnapshot().map { it.toDomain() }
        return convertCurrencyUseCase(amount, from, to, cachedRates)
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {

    private object Keys {
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val MONTHLY_BUDGET_USD = doublePreferencesKey("monthly_budget_usd")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override")
        val LAST_RATE_SYNC = longPreferencesKey("last_rate_sync")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val LAST_CLOUD_SYNC = longPreferencesKey("last_cloud_sync")
    }

    override fun observeSettings(): Flow<AppSettings> =
        context.settingsDataStore.data.map { prefs ->
            val darkOverride = when (prefs[Keys.DARK_MODE_OVERRIDE]) {
                "dark" -> true
                "light" -> false
                else -> null
            }
            AppSettings(
                defaultCurrency = SupportedCurrency.fromCode(
                    prefs[Keys.DEFAULT_CURRENCY] ?: SupportedCurrency.VND.code
                ),
                monthlyBudgetInUsd = prefs[Keys.MONTHLY_BUDGET_USD] ?: 600.0,
                biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
                darkModeOverride = darkOverride,
                lastRateSyncMillis = prefs[Keys.LAST_RATE_SYNC] ?: 0L,
                authToken = prefs[Keys.AUTH_TOKEN] ?: "",
                userEmail = prefs[Keys.USER_EMAIL] ?: "",
                userDisplayName = prefs[Keys.USER_DISPLAY_NAME] ?: "",
                lastCloudSyncMillis = prefs[Keys.LAST_CLOUD_SYNC] ?: 0L
            )
        }

    override suspend fun setDefaultCurrency(currency: SupportedCurrency) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_CURRENCY] = currency.code }
    }

    override suspend fun setMonthlyBudgetInUsd(amountUsd: Double) {
        context.settingsDataStore.edit { it[Keys.MONTHLY_BUDGET_USD] = amountUsd.coerceAtLeast(10.0) }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    override suspend fun setDarkModeOverride(darkMode: Boolean?) {
        context.settingsDataStore.edit {
            it[Keys.DARK_MODE_OVERRIDE] = when (darkMode) {
                true -> "dark"
                false -> "light"
                null -> "system"
            }
        }
    }

    override suspend fun setLastRateSyncMillis(epochMillis: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_RATE_SYNC] = epochMillis }
    }

    override suspend fun saveAuthSession(token: String, email: String, displayName: String) {
        context.settingsDataStore.edit {
            it[Keys.AUTH_TOKEN] = token
            it[Keys.USER_EMAIL] = email
            it[Keys.USER_DISPLAY_NAME] = displayName
        }
    }

    override suspend fun clearAuthSession() {
        context.settingsDataStore.edit {
            it.remove(Keys.AUTH_TOKEN)
            it.remove(Keys.USER_EMAIL)
            it.remove(Keys.USER_DISPLAY_NAME)
            it[Keys.LAST_CLOUD_SYNC] = 0L
        }
    }

    override suspend fun setLastCloudSyncMillis(epochMillis: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_CLOUD_SYNC] = epochMillis }
    }
}

@Singleton
class CloudSyncRepositoryImpl @Inject constructor(
    private val api: FinSnapApi,
    private val transactionDao: TransactionDao,
    private val settingsRepository: SettingsRepository
) : CloudSyncRepository {

    override suspend fun register(email: String, password: String, displayName: String): Result<Unit> =
        runCatching {
            val response = api.register(AuthRequest(email.trim(), password, displayName.trim()))
            settingsRepository.saveAuthSession(
                token = response.token,
                email = response.user.email,
                displayName = response.user.displayName
            )
            syncNow()
        }

    override suspend fun login(email: String, password: String): Result<Unit> =
        runCatching {
            val response = api.login(AuthRequest(email.trim(), password))
            settingsRepository.saveAuthSession(
                token = response.token,
                email = response.user.email,
                displayName = response.user.displayName
            )
            syncNow()
        }

    override suspend fun logout() {
        settingsRepository.clearAuthSession()
    }

    override suspend fun syncNow(): Result<Int> = runCatching {
        val settings = settingsRepository.observeSettings().first()
        if (settings.authToken.isBlank()) {
            throw IllegalStateException("Sign in first to sync with FinSnap API")
        }
        val bearer = "Bearer ${settings.authToken}"
        val pending = transactionDao.getPendingSync()
        val request = SyncRequest(
            lastSyncEpochMillis = settings.lastCloudSyncMillis,
            changes = pending.map { entity ->
                SyncTransactionDto(
                    clientId = entity.clientId,
                    merchant = entity.merchant,
                    amount = entity.amount,
                    currencyCode = entity.currencyCode,
                    type = entity.type,
                    category = entity.category,
                    dateEpochMillis = entity.dateEpochMillis,
                    note = entity.note,
                    scannedFromReceipt = entity.scannedFromReceipt,
                    updatedAtEpochMillis = entity.updatedAtEpochMillis,
                    deleted = entity.deleted
                )
            }
        )

        val response = api.syncTransactions(bearer, request)
        if (pending.isNotEmpty()) {
            transactionDao.markSynced(pending.map { it.clientId })
        }

        // Merge remote updates into local Room single source of truth
        response.items.forEach { remote ->
            val existing = transactionDao.findByClientId(remote.clientId)
            val entity = TransactionEntity(
                id = existing?.id ?: 0,
                clientId = remote.clientId,
                merchant = remote.merchant,
                amount = remote.amount,
                currencyCode = remote.currencyCode,
                type = remote.type,
                category = remote.category,
                dateEpochMillis = remote.dateEpochMillis,
                note = remote.note,
                scannedFromReceipt = remote.scannedFromReceipt,
                updatedAtEpochMillis = remote.updatedAtEpochMillis,
                pendingSync = false,
                deleted = remote.deleted
            )
            transactionDao.upsert(entity)
        }

        settingsRepository.setLastCloudSyncMillis(response.serverTimeMillis)
        response.items.size
    }
}
