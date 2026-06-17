package com.moodnest.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moodnest.app.data.repository.PreferenceRepository
import kotlinx.coroutines.flow.first

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val preferences = PreferenceRepository(applicationContext).preferencesFlow.first()
        if (preferences.reminder.enabled) {
            ReminderNotifier.show(applicationContext, preferences.reminder.label)
            ReminderScheduler.schedule(applicationContext, preferences.reminder)
        }
        return Result.success()
    }
}
