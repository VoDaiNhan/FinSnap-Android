package com.finsnap.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finsnap.app.core.designsystem.FinSnapTheme
import com.finsnap.app.core.designsystem.tabular
import com.finsnap.app.core.ui.DailySpendingBarChart
import com.finsnap.app.core.ui.EmptyLedgerState
import com.finsnap.app.core.ui.SectionHeader
import com.finsnap.app.core.ui.TransactionRow
import com.finsnap.app.core.util.CurrencyFormatter
import com.finsnap.app.domain.model.DashboardSummary

@Composable
fun DashboardScreen(
    onAddClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.5.dp)
            }
        }
        state.summary == null -> {
            EmptyLedgerState(
                title = "No ledger data yet",
                subtitle = "Add your first expense or scan a receipt to see insights.",
                actionLabel = "Scan receipt",
                onAction = onScanReceiptClick
            )
        }
        else -> {
            val summary = state.summary!!
            DashboardContent(
                summary = summary,
                lastSyncMillis = state.lastSyncMillis,
                isSyncingRates = state.isSyncingRates,
                onAddClick = onAddClick,
                onScanReceiptClick = onScanReceiptClick,
                onSeeAllClick = onSeeAllClick,
                onTransactionClick = onTransactionClick,
                onSyncClick = viewModel::refreshRatesIfNeeded
            )
        }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    lastSyncMillis: Long,
    isSyncingRates: Boolean,
    onAddClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onSyncClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "FinSnap",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = CurrencyFormatter.formatSyncTime(lastSyncMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSyncClick,
                    shape = CircleShape,
                    enabled = !isSyncingRates,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = "Sync exchange rates",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSyncingRates) "Syncing" else summary.displayCurrency.code,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        item(key = "hero_balance") {
            HeroBalancePanel(
                summary = summary,
                onAddClick = onAddClick,
                onScanReceiptClick = onScanReceiptClick
            )
        }

        item(key = "budget_meter") {
            BudgetMeterPanel(summary = summary)
        }

        item(key = "trend_chart") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Spending",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = CurrencyFormatter.formatCompact(summary.totalExpense, summary.displayCurrency),
                            style = MaterialTheme.typography.labelLarge.tabular,
                            color = FinSnapTheme.colors.expense
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    DailySpendingBarChart(points = summary.dailyTrend)
                }
            }
        }

        item(key = "recent_header") {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = "See all",
                onActionClick = onSeeAllClick
            )
        }

        item(key = "recent_ledger") {
            if (summary.recentTransactions.isEmpty()) {
                EmptyLedgerState(
                    title = "Quiet ledger",
                    subtitle = "Tap Scan or Add above to record your first entry.",
                    actionLabel = "Add transaction",
                    onAction = onAddClick
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        summary.recentTransactions.forEachIndexed { index, tx ->
                            TransactionRow(
                                transaction = tx,
                                onClick = { onTransactionClick(tx.id) }
                            )
                            if (index < summary.recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeroBalancePanel(
    summary: DashboardSummary,
    onAddClick: () -> Unit,
    onScanReceiptClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Net Balance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = CurrencyFormatter.format(summary.netBalance, summary.displayCurrency),
                style = MaterialTheme.typography.displayMedium
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(
                    label = "Income",
                    value = CurrencyFormatter.formatCompact(summary.totalIncome, summary.displayCurrency),
                    valueColor = FinSnapTheme.colors.income
                )
                MetricColumn(
                    label = "Spent",
                    value = CurrencyFormatter.formatCompact(summary.totalExpense, summary.displayCurrency),
                    valueColor = FinSnapTheme.colors.expense
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onScanReceiptClick,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan receipt")
                }
                OutlinedButton(
                    onClick = onAddClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add entry")
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular,
            color = valueColor
        )
    }
}

@Composable
private fun BudgetMeterPanel(summary: DashboardSummary) {
    val ratio = summary.budgetUsedRatio.coerceIn(0f, 1f)
    val percent = (summary.budgetUsedRatio * 100).toInt()
    val meterColor = when {
        summary.budgetUsedRatio >= 1f -> FinSnapTheme.colors.expense
        summary.budgetUsedRatio >= 0.8f -> FinSnapTheme.colors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Budget",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "$percent% used",
                    style = MaterialTheme.typography.labelLarge.tabular,
                    color = meterColor
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio },
                color = meterColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${CurrencyFormatter.formatCompact(summary.totalExpense, summary.displayCurrency)} of ${CurrencyFormatter.formatCompact(summary.monthlyBudgetLimit, summary.displayCurrency)}",
                style = MaterialTheme.typography.bodyMedium.tabular,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
