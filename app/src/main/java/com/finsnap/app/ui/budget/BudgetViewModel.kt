package com.finsnap.app.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsnap.app.domain.model.CategoryBreakdown
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.repository.ExchangeRateRepository
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import com.finsnap.app.domain.usecase.BuildDashboardSummaryUseCase
import com.finsnap.app.domain.usecase.ConvertCurrencyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BudgetUiState(
    val displayCurrency: SupportedCurrency = SupportedCurrency.VND,
    val monthlyBudgetUsd: Double = 600.0,
    val totalExpense: Double = 0.0,
    val budgetLimitDisplay: Double = 0.0,
    val categoryBreakdown: List<CategoryBreakdown> = emptyList(),
    val converterAmountText: String = "100",
    val fromCurrency: SupportedCurrency = SupportedCurrency.USD,
    val toCurrency: SupportedCurrency = SupportedCurrency.VND,
    val convertedResult: Double = 0.0,
    val lastSyncMillis: Long = 0L
)

@HiltViewModel
class BudgetViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    exchangeRateRepository: ExchangeRateRepository,
    private val settingsRepository: SettingsRepository,
    private val buildDashboardSummary: BuildDashboardSummaryUseCase,
    private val convertCurrency: ConvertCurrencyUseCase
) : ViewModel() {

    private val converterAmountText = MutableStateFlow("100")
    private val fromCurrency = MutableStateFlow(SupportedCurrency.USD)
    private val toCurrency = MutableStateFlow(SupportedCurrency.VND)

    val uiState: StateFlow<BudgetUiState> = combine(
        transactionRepository.observeAll(),
        exchangeRateRepository.observeRates(),
        settingsRepository.observeSettings(),
        combine(converterAmountText, fromCurrency, toCurrency) { a, f, t -> Triple(a, f, t) }
    ) { transactions, rates, settings, conv ->
        val summary = buildDashboardSummary(
            transactions = transactions,
            rates = rates,
            displayCurrency = settings.defaultCurrency,
            monthlyBudgetInUsd = settings.monthlyBudgetInUsd
        )
        val inputVal = conv.first.replace(",", "").toDoubleOrNull() ?: 0.0
        val converted = convertCurrency(inputVal, conv.second, conv.third, rates)

        BudgetUiState(
            displayCurrency = settings.defaultCurrency,
            monthlyBudgetUsd = settings.monthlyBudgetInUsd,
            totalExpense = summary.totalExpense,
            budgetLimitDisplay = summary.monthlyBudgetLimit,
            categoryBreakdown = summary.categoryBreakdown,
            converterAmountText = conv.first,
            fromCurrency = conv.second,
            toCurrency = conv.third,
            convertedResult = converted,
            lastSyncMillis = settings.lastRateSyncMillis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetUiState()
    )

    fun updateBudgetUsd(amountUsd: Double) {
        viewModelScope.launch {
            settingsRepository.setMonthlyBudgetInUsd(amountUsd)
        }
    }

    fun onConverterAmountChange(value: String) {
        converterAmountText.value = value
    }

    fun onFromCurrencySelect(currency: SupportedCurrency) {
        fromCurrency.value = currency
    }

    fun onToCurrencySelect(currency: SupportedCurrency) {
        toCurrency.value = currency
    }
}
