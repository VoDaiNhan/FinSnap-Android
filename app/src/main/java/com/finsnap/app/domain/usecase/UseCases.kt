package com.finsnap.app.domain.usecase

import com.finsnap.app.domain.model.CategoryBreakdown
import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.DailySpendPoint
import com.finsnap.app.domain.model.DashboardSummary
import com.finsnap.app.domain.model.ExpenseTransaction
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.model.TransactionType
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Converts amounts offline using USD-anchored cached exchange rates. */
class ConvertCurrencyUseCase @Inject constructor() {

    operator fun invoke(
        amount: Double,
        from: SupportedCurrency,
        to: SupportedCurrency,
        rates: List<CurrencyRate>
    ): Double {
        if (from == to) return amount
        val rateMap = rates.associate { it.code.uppercase() to it.rateFromUsd }
        val fromRate = rateMap[from.code] ?: FALLBACK_RATES_FROM_USD[from.code] ?: 1.0
        val toRate = rateMap[to.code] ?: FALLBACK_RATES_FROM_USD[to.code] ?: 1.0
        val inUsd = amount / fromRate
        return inUsd * toRate
    }

    companion object {
        // Offline safety defaults when app is launched before first API sync
        val FALLBACK_RATES_FROM_USD = mapOf(
            "USD" to 1.0,
            "VND" to 25400.0,
            "EUR" to 0.92,
            "JPY" to 152.0,
            "SGD" to 1.34,
            "AUD" to 1.53
        )
    }
}

/** Computes monthly totals, budget ratio, category distribution, and 7-day trend. */
class BuildDashboardSummaryUseCase @Inject constructor(
    private val convertCurrency: ConvertCurrencyUseCase
) {
    operator fun invoke(
        transactions: List<ExpenseTransaction>,
        rates: List<CurrencyRate>,
        displayCurrency: SupportedCurrency,
        monthlyBudgetInUsd: Double,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardSummary {
        var totalIncome = 0.0
        var totalExpense = 0.0
        val categoryTotals = mutableMapOf<com.finsnap.app.domain.model.Category, Double>()
        val dailyTotals = mutableMapOf<Int, Double>()

        transactions.forEach { tx ->
            val converted = convertCurrency(tx.amount, tx.currency, displayCurrency, rates)
            when (tx.type) {
                TransactionType.INCOME -> totalIncome += converted
                TransactionType.EXPENSE -> {
                    totalExpense += converted
                    categoryTotals[tx.category] = (categoryTotals[tx.category] ?: 0.0) + converted
                    val day = Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zoneId).dayOfMonth
                    dailyTotals[day] = (dailyTotals[day] ?: 0.0) + converted
                }
            }
        }

        val budgetLimit = convertCurrency(
            amount = monthlyBudgetInUsd,
            from = SupportedCurrency.USD,
            to = displayCurrency,
            rates = rates
        )
        val budgetUsedRatio = if (budgetLimit > 0.0) {
            (totalExpense / budgetLimit).toFloat().coerceAtLeast(0f)
        } else {
            0f
        }

        val breakdown = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (category, total) ->
                CategoryBreakdown(
                    category = category,
                    totalInDefaultCurrency = total,
                    share = if (totalExpense > 0.0) (total / totalExpense).toFloat() else 0f
                )
            }

        val trend = dailyTotals.entries
            .sortedBy { it.key }
            .takeLast(7)
            .map { (day, total) ->
                DailySpendPoint(
                    dayOfMonth = day,
                    label = day.toString(),
                    totalExpense = total
                )
            }

        return DashboardSummary(
            displayCurrency = displayCurrency,
            netBalance = totalIncome - totalExpense,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            monthlyBudgetLimit = budgetLimit,
            budgetUsedRatio = budgetUsedRatio,
            categoryBreakdown = breakdown,
            dailyTrend = trend,
            recentTransactions = transactions.sortedByDescending { it.dateEpochMillis }.take(5)
        )
    }
}
