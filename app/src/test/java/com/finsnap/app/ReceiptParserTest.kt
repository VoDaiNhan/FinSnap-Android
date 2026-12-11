package com.finsnap.app

import com.finsnap.app.core.util.ReceiptParser
import com.finsnap.app.domain.model.Category
import com.finsnap.app.domain.model.SupportedCurrency
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun parse_vietnameseCoffeeReceipt_extractsMerchantTotalAndFoodCategory() {
        val raw = """
            HIGHLANDS COFFEE
            123 Tran Nao, An Khanh
            Freeze Tra Xanh     55.000
            Banh Mi             14.000
            Tong cong:          69.000 VND
        """.trimIndent()

        val result = ReceiptParser.parse(raw)

        assertEquals("HIGHLANDS COFFEE", result.merchant)
        assertEquals(69_000.0, result.amount ?: 0.0, 0.01)
        assertEquals(SupportedCurrency.VND, result.detectedCurrency)
        assertEquals(Category.FOOD, result.suggestedCategory)
    }

    @Test
    fun parse_usdCloudReceipt_extractsDecimalAmountAndTechCategory() {
        val raw = """
            Google Workspace
            Invoice #4421
            Subtotal: $6.00
            Total Amount Due: $7.20 USD
        """.trimIndent()

        val result = ReceiptParser.parse(raw)

        assertEquals("Google Workspace", result.merchant)
        assertEquals(7.20, result.amount ?: 0.0, 0.001)
        assertEquals(SupportedCurrency.USD, result.detectedCurrency)
        assertEquals(Category.TECH, result.suggestedCategory)
    }
}
