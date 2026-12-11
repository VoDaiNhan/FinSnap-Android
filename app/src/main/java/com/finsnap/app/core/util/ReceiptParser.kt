package com.finsnap.app.core.util

import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.SupportedCurrency

data class ParsedReceipt(
    val merchant: String?,
    val amount: Double?,
    val detectedCurrency: SupportedCurrency,
    val suggestedCategory: Category
)

/**
 * Pure-Kotlin heuristic parser that extracts merchant, total amount, currency,
 * and likely category from raw ML Kit OCR text lines.
 * Easily unit-tested on the JVM without Android dependencies.
 */
object ReceiptParser {

    private val totalKeywords = listOf(
        "tong cong", "tổng cộng", "thanh toan", "thanh toán",
        "total", "amount due", "grand total", "balance due"
    )

    private val amountRegex = Regex("""(\d{1,3}(?:[.,]\d{3})+|\d+(?:[.,]\d{1,2})?)""")

    fun parse(rawText: String): ParsedReceipt {
        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.length >= 2 }

        val lowerFull = rawText.lowercase()
        val currency = detectCurrency(lowerFull)
        val merchant = lines.firstOrNull { line ->
            line.any { it.isLetter() } && !line.lowercase().contains("receipt") && !line.lowercase().contains("hoa don")
        }?.take(40)

        val prioritizedTotal = lines
            .filter { line -> totalKeywords.any { kw -> line.lowercase().contains(kw) } }
            .flatMap { extractNumbers(it, currency) }
            .maxOrNull()

        val fallbackLargest = lines
            .flatMap { extractNumbers(it, currency) }
            .maxOrNull()

        return ParsedReceipt(
            merchant = merchant,
            amount = prioritizedTotal ?: fallbackLargest,
            detectedCurrency = currency,
            suggestedCategory = suggestCategory(lowerFull)
        )
    }

    private fun detectCurrency(lowerText: String): SupportedCurrency = when {
        lowerText.contains("vnd") || lowerText.contains("vnđ") || lowerText.contains("₫") -> SupportedCurrency.VND
        lowerText.contains("eur") || lowerText.contains("€") -> SupportedCurrency.EUR
        lowerText.contains("jpy") || lowerText.contains("¥") -> SupportedCurrency.JPY
        lowerText.contains("sgd") || lowerText.contains("s$") -> SupportedCurrency.SGD
        lowerText.contains("aud") || lowerText.contains("a$") -> SupportedCurrency.AUD
        lowerText.contains("usd") || lowerText.contains("$") -> SupportedCurrency.USD
        else -> SupportedCurrency.VND
    }

    private fun extractNumbers(line: String, currency: SupportedCurrency): List<Double> {
        return amountRegex.findAll(line).mapNotNull { match ->
            val raw = match.value
            val normalized = when {
                currency == SupportedCurrency.VND || currency == SupportedCurrency.JPY -> {
                    raw.replace(".", "").replace(",", "")
                }
                raw.contains(",") && raw.contains(".") -> {
                    if (raw.lastIndexOf(',') > raw.lastIndexOf('.')) {
                        raw.replace(".", "").replace(",", ".")
                    } else {
                        raw.replace(",", "")
                    }
                }
                raw.contains(",") && raw.substringAfterLast(",").length == 2 -> {
                    raw.replace(",", ".")
                }
                raw.contains(",") -> raw.replace(",", "")
                else -> raw
            }
            normalized.toDoubleOrNull()?.takeIf { it > 0.0 }
        }.toList()
    }

    private fun suggestCategory(lowerText: String): Category = when {
        listOf("coffee", "cafe", "tea", "pho", "phở", "restaurant", "bakery", "pizza", "burger").any { it in lowerText } -> Category.FOOD
        listOf("winmart", "mart", "coop", "market", "grocery", "supermarket", "bach hoa").any { it in lowerText } -> Category.GROCERIES
        listOf("grab", "be ", "taxi", "petrol", "fuel", "shell", "parking", "uber").any { it in lowerText } -> Category.TRANSPORT
        listOf("pharmacy", "clinic", "hospital", "gym", "fitness", "health").any { it in lowerText } -> Category.HEALTH
        listOf("electric", "water", "fiber", "internet", "rent", "apartment").any { it in lowerText } -> Category.HOUSING
        listOf("software", "cloud", "google", "apple", "laptop", "tech").any { it in lowerText } -> Category.TECH
        else -> Category.OTHER
    }
}
