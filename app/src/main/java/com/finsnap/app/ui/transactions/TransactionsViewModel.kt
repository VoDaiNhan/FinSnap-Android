package com.finsnap.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.TransactionType
import com.finsnap.app.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TransactionFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expenses"),
    INCOME("Income")
}

data class TransactionsUiState(
    val items: List<ExpenseTransaction> = emptyList(),
    val query: String = "",
    val filter: TransactionFilter = TransactionFilter.ALL,
    val isLoading: Boolean = true
)

@OptIn(FlowPreview::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val rawQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(TransactionFilter.ALL)

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeAll(),
        rawQuery.debounce(200),
        rawQuery,
        selectedFilter
    ) { allItems, debouncedQuery, displayQuery, filter ->
        val normalized = debouncedQuery.trim().lowercase()
        val filtered = allItems.filter { tx ->
            val matchesFilter = when (filter) {
                TransactionFilter.ALL -> true
                TransactionFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
                TransactionFilter.INCOME -> tx.type == TransactionType.INCOME
            }
            val matchesQuery = normalized.isEmpty() ||
                tx.merchant.lowercase().contains(normalized) ||
                tx.category.displayName.lowercase().contains(normalized) ||
                tx.note.lowercase().contains(normalized)
            matchesFilter && matchesQuery
        }
        TransactionsUiState(
            items = filtered,
            query = displayQuery,
            filter = filter,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    fun onQueryChange(value: String) {
        rawQuery.value = value
    }

    fun onFilterSelect(filter: TransactionFilter) {
        selectedFilter.value = filter
    }

    fun delete(transaction: ExpenseTransaction) {
        viewModelScope.launch {
            transactionRepository.delete(transaction)
        }
    }
}
