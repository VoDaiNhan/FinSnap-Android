package com.finsnap.app

import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.model.TransactionType
import com.finsnap.app.domain.usecase.BuildDashboardSummaryUseCase
import com.finsnap.app.domain.usecase.ConvertCurrencyUseCase
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset

class DashboardSummaryUseCaseTest {

    private val convertUseCase = ConvertCurrencyUseCase()
    private val buildSummary = BuildDashboardSummaryUseCase(convertUseCase)

    @Test
    fun buildSummary_convertsMultiCurrencyEntriesAndComputesBudgetRatio() {
        val rates = listOf(
            CurrencyRate("USD", 1.0, 1L),
            CurrencyRate("VND", 25_000.0, 1L)
        )
        val transactions = listOf(
            ExpenseTransaction(
                id = 1,
                merchant = "Salary",
                amount = 1_000.0,
                currency = SupportedCurrency.USD,
                type = TransactionType.INCOME,
                category = Category.SALARY,
                dateEpochMillis = 1_700_000_000_000L
            ),
            ExpenseTransaction(
                id = 2,
                merchant = "Lunch",
                amount = 250_000.0,
                currency = SupportedCurrency.VND,
                type = TransactionType.EXPENSE,
                category = Category.FOOD,
                dateEpochMillis = 1_700_086_400_000L
            ),
            ExpenseTransaction(
                id = 3,
                merchant = "Software",
                amount = 40.0,
                currency = SupportedCurrency.USD,
                type = TransactionType.EXPENSE,
                category = Category.TECH,
                dateEpochMillis = 1_700_172_800_000L
            )
        )

        val summary = buildSummary(
            transactions = transactions,
            rates = rates,
            displayCurrency = SupportedCurrency.USD,
            monthlyBudgetInUsd = 100.0,
            zoneId = ZoneOffset.UTC
        )

        assertEquals(1_000.0, summary.totalIncome, 0.01)
        assertEquals(50.0, summary.totalExpense, 0.01)
        assertEquals(950.0, summary.netBalance, 0.01)
        assertEquals(0.5f, summary.budgetUsedRatio, 0.001f)
        assertEquals(Category.TECH, summary.categoryBreakdown.first().category)
    }
}
