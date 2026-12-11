package com.finsnap.app.ui.add

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsnap.app.core.util.ReceiptParser
import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.model.TransactionType
import com.finsnap.app.domain.repository.SettingsRepository
import com.finsnap.app.domain.repository.TransactionRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class AddTransactionUiState(
    val id: Long = 0,
    val merchant: String = "",
    val amountText: String = "",
    val currency: SupportedCurrency = SupportedCurrency.VND,
    val type: TransactionType = TransactionType.EXPENSE,
    val category: Category = Category.FOOD,
    val note: String = "",
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val scannedFromReceipt: Boolean = false,
    val isScanning: Boolean = false,
    val scanMessage: String? = null,
    val errorMessage: String? = null,
    val isSaved: Boolean = false,
    val isExisting: Boolean = false
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    val uiState: StateFlow<AddTransactionUiState> = _uiState.asStateFlow()

    private val editingId: Long = savedStateHandle.get<Long>("transactionId") ?: 0L

    init {
        viewModelScope.launch {
            if (editingId > 0L) {
                val existing = transactionRepository.observeById(editingId).first()
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            id = existing.id,
                            merchant = existing.merchant,
                            amountText = if (existing.currency.decimals == 0) {
                                existing.amount.toLong().toString()
                            } else {
                                existing.amount.toString()
                            },
                            currency = existing.currency,
                            type = existing.type,
                            category = existing.category,
                            note = existing.note,
                            dateEpochMillis = existing.dateEpochMillis,
                            scannedFromReceipt = existing.scannedFromReceipt,
                            isExisting = true
                        )
                    }
                    return@launch
                }
            }
            val defaultCurrency = settingsRepository.observeSettings().first().defaultCurrency
            _uiState.update { it.copy(currency = defaultCurrency) }
        }
    }

    fun onMerchantChange(value: String) = _uiState.update { it.copy(merchant = value, errorMessage = null) }
    fun onAmountChange(value: String) = _uiState.update { it.copy(amountText = value, errorMessage = null) }
    fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }
    fun onCurrencySelect(currency: SupportedCurrency) = _uiState.update { it.copy(currency = currency) }
    fun onCategorySelect(category: Category) = _uiState.update { it.copy(category = category) }

    fun onTypeSelect(type: TransactionType) {
        val defaultCategory = if (type == TransactionType.EXPENSE) Category.FOOD else Category.SALARY
        _uiState.update { it.copy(type = type, category = defaultCategory) }
    }

    /** Runs on-device ML Kit OCR on a picked receipt image and auto-fills fields. */
    fun scanReceiptImage(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanMessage = null, errorMessage = null) }
            val result = runCatching {
                val image = InputImage.fromFilePath(context, imageUri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val visionText = recognizer.process(image).await()
                ReceiptParser.parse(visionText.text)
            }
            result.onSuccess { parsed ->
                _uiState.update { state ->
                    state.copy(
                        merchant = parsed.merchant ?: state.merchant,
                        amountText = parsed.amount?.let { amt ->
                            if (parsed.detectedCurrency.decimals == 0) amt.toLong().toString() else amt.toString()
                        } ?: state.amountText,
                        currency = parsed.detectedCurrency,
                        category = parsed.suggestedCategory,
                        type = TransactionType.EXPENSE,
                        scannedFromReceipt = true,
                        isScanning = false,
                        scanMessage = if (parsed.amount != null) {
                            "Receipt scanned — please verify amount before saving."
                        } else {
                            "Text detected, but total amount was unclear. Enter it manually."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        errorMessage = "Could not read receipt: ${err.localizedMessage ?: "unknown error"}"
                    )
                }
            }
        }
    }

    fun save() {
        val state = _uiState.value
        val merchant = state.merchant.trim()
        val amount = state.amountText.replace(",", "").trim().toDoubleOrNull()

        when {
            merchant.isEmpty() -> {
                _uiState.update { it.copy(errorMessage = "Enter a merchant or title.") }
                return
            }
            amount == null || amount <= 0.0 -> {
                _uiState.update { it.copy(errorMessage = "Enter a valid positive amount.") }
                return
            }
        }

        viewModelScope.launch {
            transactionRepository.save(
                ExpenseTransaction(
                    id = state.id,
                    merchant = merchant,
                    amount = amount,
                    currency = state.currency,
                    type = state.type,
                    category = state.category,
                    dateEpochMillis = state.dateEpochMillis,
                    note = state.note.trim(),
                    scannedFromReceipt = state.scannedFromReceipt
                )
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun delete() {
        val state = _uiState.value
        if (!state.isExisting) return
        viewModelScope.launch {
            transactionRepository.delete(
                ExpenseTransaction(
                    id = state.id,
                    merchant = state.merchant,
                    amount = state.amountText.toDoubleOrNull() ?: 0.0,
                    currency = state.currency,
                    type = state.type,
                    category = state.category,
                    dateEpochMillis = state.dateEpochMillis,
                    note = state.note,
                    scannedFromReceipt = state.scannedFromReceipt
                )
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
