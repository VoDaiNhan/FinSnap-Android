package com.finsnap.app.domain.model

enum class TransactionType {
    EXPENSE,
    INCOME
}

enum class Category(val displayName: String, val shortLabel: String) {
    FOOD("Dining & Coffee", "Food"),
    TRANSPORT("Transport & Fuel", "Transit"),
    GROCERIES("Groceries", "Market"),
    HOUSING("Rent & Utilities", "Home"),
    HEALTH("Health & Wellness", "Health"),
    TECH("Software & Gear", "Tech"),
    LEISURE("Leisure", "Fun"),
    SALARY("Salary", "Salary"),
    FREELANCE("Freelance", "Client"),
    OTHER("Other", "Other");

    companion object {
        val expenseCategories = listOf(FOOD, TRANSPORT, GROCERIES, HOUSING, HEALTH, TECH, LEISURE, OTHER)
        val incomeCategories = listOf(SALARY, FREELANCE, OTHER)
    }
}

enum class SupportedCurrency(val code: String, val symbol: String, val decimals: Int) {
    VND("VND", "₫", 0),
    USD("USD", "$", 2),
    EUR("EUR", "€", 2),
    JPY("JPY", "¥", 0),
    SGD("SGD", "S$", 2),
    AUD("AUD", "A$", 2);

    companion object {
        fun fromCode(code: String): SupportedCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: VND
    }
}

data class ExpenseTransaction(
    val id: Long = 0,
    val clientId: String = "",
    val merchant: String,
    val amount: Double,
    val currency: SupportedCurrency,
    val type: TransactionType,
    val category: Category,
    val dateEpochMillis: Long,
    val note: String = "",
    val scannedFromReceipt: Boolean = false,
    val pendingSync: Boolean = true
)

data class CurrencyRate(
    val code: String,
    val rateFromUsd: Double,
    val lastUpdatedEpochMillis: Long
)

data class CategoryBreakdown(
    val category: Category,
    val totalInDefaultCurrency: Double,
    val share: Float
)

data class DailySpendPoint(
    val dayOfMonth: Int,
    val label: String,
    val totalExpense: Double
)

data class DashboardSummary(
    val displayCurrency: SupportedCurrency,
    val netBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val monthlyBudgetLimit: Double,
    val budgetUsedRatio: Float,
    val categoryBreakdown: List<CategoryBreakdown>,
    val dailyTrend: List<DailySpendPoint>,
    val recentTransactions: List<ExpenseTransaction>
)

data class AppSettings(
    val defaultCurrency: SupportedCurrency = SupportedCurrency.VND,
    val monthlyBudgetInUsd: Double = 600.0,
    val biometricLockEnabled: Boolean = false,
    val darkModeOverride: Boolean? = null,
    val lastRateSyncMillis: Long = 0L,
    val authToken: String = "",
    val userEmail: String = "",
    val userDisplayName: String = "",
    val lastCloudSyncMillis: Long = 0L
) {
    val isSignedIn: Boolean get() = authToken.isNotBlank()
}
