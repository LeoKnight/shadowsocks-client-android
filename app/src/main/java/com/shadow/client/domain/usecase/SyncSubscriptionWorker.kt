package com.shadow.client.domain.usecase

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.shadow.client.data.repository.SubscriptionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class SyncSubscriptionWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val subscriptionRepository: SubscriptionRepository,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "SyncSubscriptionWorker"
        private const val WORK_NAME = "sync_subscriptions"

        fun enqueuePeriodicSync(context: Context, intervalHours: Long = 24) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncSubscriptionWorker>(
                intervalHours, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    15, TimeUnit.MINUTES
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "Starting subscription sync...")

        return try {
            val subscriptions = subscriptionRepository.getAutoUpdateSubscriptions()
            var successCount = 0
            var failCount = 0

            for (sub in subscriptions) {
                val result = subscriptionRepository.syncSubscription(sub.id)
                if (result.isSuccess) {
                    successCount++
                } else {
                    failCount++
                    Log.w(TAG, "Failed to sync ${sub.name}: ${result.exceptionOrNull()?.message}")
                }
            }

            Log.i(TAG, "Sync complete: $successCount success, $failCount failed")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Sync worker failed", e)
            Result.retry()
        }
    }
}
