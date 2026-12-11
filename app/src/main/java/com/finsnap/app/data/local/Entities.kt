package com.finsnap.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.model.TransactionType
import java.util.UUID

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val clientId: String = UUID.randomUUID().toString(),
    val merchant: String,
    val amount: Double,
    val currencyCode: String,
    val type: String,
    val category: String,
    val dateEpochMillis: Long,
    val note: String,
    val scannedFromReceipt: Boolean,
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true,
    val deleted: Boolean = false
) {
    fun toDomain(): ExpenseTransaction = ExpenseTransaction(
        id = id,
        clientId = clientId,
        merchant = merchant,
        amount = amount,
        currency = SupportedCurrency.fromCode(currencyCode),
        type = TransactionType.valueOf(type),
        category = runCatching { Category.valueOf(category) }.getOrDefault(Category.OTHER),
        dateEpochMillis = dateEpochMillis,
        note = note,
        scannedFromReceipt = scannedFromReceipt,
        pendingSync = pendingSync
    )

    companion object {
        fun fromDomain(
            model: ExpenseTransaction,
            pendingSync: Boolean = true,
            deleted: Boolean = false
        ): TransactionEntity = TransactionEntity(
            id = model.id,
            clientId = model.clientId.ifBlank { UUID.randomUUID().toString() },
            merchant = model.merchant,
            amount = model.amount,
            currencyCode = model.currency.code,
            type = model.type.name,
            category = model.category.name,
            dateEpochMillis = model.dateEpochMillis,
            note = model.note,
            scannedFromReceipt = model.scannedFromReceipt,
            updatedAtEpochMillis = System.currentTimeMillis(),
            pendingSync = pendingSync,
            deleted = deleted
        )
    }
}

@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
    @PrimaryKey
    val code: String,
    val rateFromUsd: Double,
    val lastUpdatedEpochMillis: Long
) {
    fun toDomain(): CurrencyRate = CurrencyRate(
        code = code,
        rateFromUsd = rateFromUsd,
        lastUpdatedEpochMillis = lastUpdatedEpochMillis
    )
}
