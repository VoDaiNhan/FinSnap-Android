package com.finsnap.app.core.util

import com.finsnap.app.domain.model.SupportedCurrency
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {

    fun format(
        amount: Double,
        currency: SupportedCurrency,
        showSign: Boolean = false
    ): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = currency.decimals
            maximumFractionDigits = currency.decimals
        }
        val formattedNumber = formatter.format(abs(amount))
        val sign = when {
            amount < 0 -> "-"
            showSign && amount > 0 -> "+"
            else -> ""
        }
        return if (currency == SupportedCurrency.VND) {
            "$sign$formattedNumber ${currency.symbol}"
        } else {
            "$sign${currency.symbol}$formattedNumber"
        }
    }

    fun formatCompact(amount: Double, currency: SupportedCurrency): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            currency == SupportedCurrency.VND && absVal >= 1_000_000 ->
                "${sign}${String.format(Locale.US, "%.1f", absVal / 1_000_000)}M ₫"
            currency == SupportedCurrency.VND && absVal >= 1_000 ->
                "${sign}${String.format(Locale.US, "%.0f", absVal / 1_000)}k ₫"
            absVal >= 1_000 ->
                "${sign}${currency.symbol}${String.format(Locale.US, "%.1f", absVal / 1_000)}k"
            else -> format(amount, currency)
        }
    }

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.US)
    private val syncTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.US)

    fun formatShortDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(shortDateFormatter)

    fun formatSyncTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        if (epochMillis <= 0L) "Using offline defaults"
        else "Synced ${Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(syncTimeFormatter)}"
}
