package com.finsnap.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.finsnap.app.domain.repository.ExchangeRateRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodically refreshes cached currency exchange rates in the background
 * so offline conversions remain accurate without blocking the UI.
 */
@HiltWorker
class ExchangeRateSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val exchangeRateRepository: ExchangeRateRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val outcome = exchangeRateRepository.refreshRates()
        return if (outcome.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "finsnap_exchange_rate_sync"
    }
}
