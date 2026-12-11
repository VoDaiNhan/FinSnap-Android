package com.finsnap.app.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Open, keyless ExchangeRate-API response.
 * Endpoint: https://open.er-api.com/v6/latest/USD
 * Updates daily; cached locally in Room for offline-first access.
 */
data class ExchangeRateResponse(
    @SerializedName("result") val result: String,
    @SerializedName("base_code") val baseCode: String,
    @SerializedName("time_last_update_unix") val lastUpdateUnixSeconds: Long,
    @SerializedName("rates") val rates: Map<String, Double>
)

interface ExchangeRateApi {
    @GET("v6/latest/{base}")
    suspend fun getLatestRates(@Path("base") baseCurrency: String = "USD"): ExchangeRateResponse

    companion object {
        const val BASE_URL = "https://open.er-api.com/"
    }
}
