package com.finsnap.app.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsnap.app.core.util.CsvExporter
import com.finsnap.app.domain.model.AppSettings
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.repository.CloudSyncRepository
import com.finsnap.app.domain.repository.ExchangeRateRepository
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val statusMessage: String? = null,
    val isSyncing: Boolean = false,
    val isCloudBusy: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val transactionRepository: TransactionRepository,
    private val exchangeRateRepository: ExchangeRateRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val isCloudBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        statusMessage,
        isSyncing,
        isCloudBusy
    ) { settings, msg, syncing, cloudBusy ->
        SettingsUiState(
            settings = settings,
            statusMessage = msg,
            isSyncing = syncing,
            isCloudBusy = cloudBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setDefaultCurrency(currency: SupportedCurrency) {
        viewModelScope.launch { settingsRepository.setDefaultCurrency(currency) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBiometricLockEnabled(enabled) }
    }

    fun setDarkModeOverride(darkMode: Boolean?) {
        viewModelScope.launch { settingsRepository.setDarkModeOverride(darkMode) }
    }

    fun syncRatesNow() {
        viewModelScope.launch {
            isSyncing.value = true
            statusMessage.value = null
            val outcome = exchangeRateRepository.refreshRates()
            isSyncing.value = false
            statusMessage.value = if (outcome.isSuccess) {
                "Exchange rates updated from ExchangeRate-API."
            } else {
                "Offline — keeping cached rates."
            }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            isCloudBusy.value = true
            statusMessage.value = null
            val result = cloudSyncRepository.login(email, password)
            isCloudBusy.value = false
            statusMessage.value = if (result.isSuccess) {
                "Signed in & synced with FinSnap API."
            } else {
                "Sign in failed: ${result.exceptionOrNull()?.localizedMessage ?: "check backend URL"}"
            }
        }
    }

    fun register(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            isCloudBusy.value = true
            statusMessage.value = null
            val result = cloudSyncRepository.register(email, password, displayName)
            isCloudBusy.value = false
            statusMessage.value = if (result.isSuccess) {
                "Account created & ledger synced."
            } else {
                "Register failed: ${result.exceptionOrNull()?.localizedMessage ?: "check backend URL"}"
            }
        }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            isCloudBusy.value = true
            statusMessage.value = null
            val result = cloudSyncRepository.syncNow()
            isCloudBusy.value = false
            statusMessage.value = if (result.isSuccess) {
                "Synced ${result.getOrDefault(0)} entries with FinSnap API."
            } else {
                "Cloud sync failed: ${result.exceptionOrNull()?.localizedMessage ?: "offline"}"
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            cloudSyncRepository.logout()
            statusMessage.value = "Signed out. Local offline ledger remains safe."
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            val all = transactionRepository.getAllSnapshot()
            if (all.isEmpty()) {
                statusMessage.value = "Nothing to export yet."
                return@launch
            }
            val result = CsvExporter.exportAndShare(context, all)
            statusMessage.value = if (result.isFailure) {
                "Export failed: ${result.exceptionOrNull()?.localizedMessage}"
            } else {
                "Prepared ${all.size} entries for CSV sharing."
            }
        }
    }
}
