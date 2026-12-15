package com.tobirama.terrarium.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tobirama.terrarium.data.PortfolioRepository
import com.tobirama.terrarium.data.SnapshotCache
import java.util.concurrent.TimeUnit

/**
 * Every 15 minutes (WorkManager's minimum): fetch the connected wallet's snapshot through the
 * proxy, save it to the widget cache and redraw the widgets. Widgets themselves never fetch.
 * In sample mode there is nothing to fetch, but the redraw still moves day/night with the clock.
 */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val feed = SnapshotCache.load(applicationContext)
        val wallet = feed.wallet
        if (wallet != null) {
            when (val outcome = PortfolioRepository(applicationContext).load(wallet)) {
                is PortfolioRepository.Outcome.Live, is PortfolioRepository.Outcome.Cached ->
                    SnapshotCache.save(applicationContext, feed.copy(snapshot = outcome.snapshot))
                // Never replace a real (if old) snapshot with sample data in the background.
                is PortfolioRepository.Outcome.Sample -> Unit
            }
        }
        TerrariumWidgets.refreshAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "terrarium-refresh"

        /** Idempotent: keeps the existing schedule if one is already queued. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}
