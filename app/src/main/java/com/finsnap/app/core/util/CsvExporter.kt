package com.finsnap.app.core.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.finsnap.app.domain.model.ExpenseTransaction
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Exports transactions to a temporary CSV file and launches the Android share sheet. */
object CsvExporter {

    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun buildCsvContent(transactions: List<ExpenseTransaction>): String = buildString {
        appendLine("ID,Date,Merchant,Type,Category,Amount,Currency,ScannedFromReceipt,Note")
        transactions.forEach { tx ->
            val date = Instant.ofEpochMilli(tx.dateEpochMillis)
                .atZone(ZoneId.systemDefault())
                .format(isoDateFormatter)
            appendLine(
                listOf(
                    tx.id.toString(),
                    date,
                    escape(tx.merchant),
                    tx.type.name,
                    tx.category.displayName,
                    tx.amount.toString(),
                    tx.currency.code,
                    tx.scannedFromReceipt.toString(),
                    escape(tx.note)
                ).joinToString(",")
            )
        }
    }

    fun exportAndShare(context: Context, transactions: List<ExpenseTransaction>): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "finsnap-ledger.csv")
        file.writeText(buildCsvContent(transactions), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FinSnap Expense Ledger (CSV)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(shareIntent, "Export FinSnap ledger").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun escape(value: String): String {
        val safe = value.replace("\"", "\"\"")
        return "\"$safe\""
    }
}
