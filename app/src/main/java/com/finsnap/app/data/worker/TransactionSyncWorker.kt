package com.finsnap.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.finsnap.app.domain.repository.CloudSyncRepository
import com.finsnap.app.domain.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Offline-first background worker that pushes pending Room mutations
 * (create/update/soft-delete) and pulls remote updates from the FinSnap API.
 */
@HiltWorker
class TransactionSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = settingsRepository.observeSettings().first()
        if (!settings.isSignedIn) return Result.success()
        val outcome = cloudSyncRepository.syncNow()
        return if (outcome.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "finsnap_cloud_transaction_sync"
    }
}
