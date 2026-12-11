package com.finsnap.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsnap.app.domain.model.DashboardSummary
import com.finsnap.app.domain.repository.ExchangeRateRepository
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import com.finsnap.app.domain.usecase.BuildDashboardSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val summary: DashboardSummary? = null,
    val lastSyncMillis: Long = 0L,
    val isSyncingRates: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    private val exchangeRateRepository: ExchangeRateRepository,
    settingsRepository: SettingsRepository,
    private val buildDashboardSummary: BuildDashboardSummaryUseCase
) : ViewModel() {

    private val isSyncing = MutableStateFlow(false)

    val uiState: StateFlow<DashboardUiState> = combine(
        transactionRepository.observeAll(),
        exchangeRateRepository.observeRates(),
        settingsRepository.observeSettings(),
        isSyncing
    ) { transactions, rates, settings, syncing ->
        DashboardUiState(
            isLoading = false,
            summary = buildDashboardSummary(
                transactions = transactions,
                rates = rates,
                displayCurrency = settings.defaultCurrency,
                monthlyBudgetInUsd = settings.monthlyBudgetInUsd
            ),
            lastSyncMillis = settings.lastRateSyncMillis,
            isSyncingRates = syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    init {
        refreshRatesIfNeeded()
    }

    fun refreshRatesIfNeeded() {
        viewModelScope.launch {
            isSyncing.value = true
            exchangeRateRepository.refreshRates()
            isSyncing.value = false
        }
    }
}
