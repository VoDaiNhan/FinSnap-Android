package com.finsnap.app

import com.finsnap.app.domain.model.CurrencyRate
import com.finsnap.app.domain.model.SupportedCurrency
import com.finsnap.app.domain.usecase.ConvertCurrencyUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertCurrencyUseCaseTest {

    private val useCase = ConvertCurrencyUseCase()

    @Test
    fun convert_sameCurrency_returnsExactAmount() {
        val result = useCase(150_000.0, SupportedCurrency.VND, SupportedCurrency.VND, emptyList())
        assertEquals(150_000.0, result, 0.001)
    }

    @Test
    fun convert_usesCachedRatesWhenAvailable() {
        val rates = listOf(
            CurrencyRate("USD", 1.0, 100L),
            CurrencyRate("VND", 25_000.0, 100L),
            CurrencyRate("EUR", 0.90, 100L)
        )
        val vndToUsd = useCase(500_000.0, SupportedCurrency.VND, SupportedCurrency.USD, rates)
        assertEquals(20.0, vndToUsd, 0.001)

        val usdToEur = useCase(100.0, SupportedCurrency.USD, SupportedCurrency.EUR, rates)
        assertEquals(90.0, usdToEur, 0.001)
    }

    @Test
    fun convert_fallsBackOfflineWhenRateCacheIsEmpty() {
        val result = useCase(10.0, SupportedCurrency.USD, SupportedCurrency.VND, emptyList())
        assertEquals(254_000.0, result, 0.01)
    }
}
