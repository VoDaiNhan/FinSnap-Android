package com.finsnap.app.data.local

import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.model.TransactionType
import java.time.ZonedDateTime

/** Realistic Vietnamese + international sample entries so the ledger feels alive on first launch. */
object SeedData {
    fun initialTransactions(): List<TransactionEntity> {
        val now = ZonedDateTime.now()
        fun daysAgo(days: Long): Long = now.minusDays(days).toInstant().toEpochMilli()

        return listOf(
            TransactionEntity(
                merchant = "Salary — Tech Studio",
                amount = 18_500_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.INCOME.name,
                category = Category.SALARY.name,
                dateEpochMillis = daysAgo(8),
                note = "Monthly paycheck",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "Highlands Coffee",
                amount = 69_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.FOOD.name,
                dateEpochMillis = daysAgo(0),
                note = "Freeze Trà Xanh & Bánh Mì",
                scannedFromReceipt = true
            ),
            TransactionEntity(
                merchant = "WinMart+ An Khánh",
                amount = 428_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.GROCERIES.name,
                dateEpochMillis = daysAgo(1),
                note = "Weekly fresh produce",
                scannedFromReceipt = true
            ),
            TransactionEntity(
                merchant = "GrabCar",
                amount = 112_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.TRANSPORT.name,
                dateEpochMillis = daysAgo(2),
                note = "Morning commute",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "Google Workspace",
                amount = 7.20,
                currencyCode = SupportedCurrency.USD.code,
                type = TransactionType.EXPENSE.name,
                category = Category.TECH.name,
                dateEpochMillis = daysAgo(3),
                note = "Personal cloud & domain",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "Phở Thìn 13 Lò Đúc",
                amount = 180_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.FOOD.name,
                dateEpochMillis = daysAgo(4),
                note = "Dinner with friends",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "Electricity & Fiber",
                amount = 1_240_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.HOUSING.name,
                dateEpochMillis = daysAgo(5),
                note = "Monthly utilities",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "California Fitness",
                amount = 850_000.0,
                currencyCode = SupportedCurrency.VND.code,
                type = TransactionType.EXPENSE.name,
                category = Category.HEALTH.name,
                dateEpochMillis = daysAgo(6),
                note = "Gym membership",
                scannedFromReceipt = false
            ),
            TransactionEntity(
                merchant = "UI Audit Mini-Project",
                amount = 120.0,
                currencyCode = SupportedCurrency.USD.code,
                type = TransactionType.INCOME.name,
                category = Category.FREELANCE.name,
                dateEpochMillis = daysAgo(7),
                note = "Weekend side gig",
                scannedFromReceipt = false
            )
        )
    }
}
