package com.moodnest.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.moodnest.app.data.repository.PreferenceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("ReminderReceiver", "Received reminder broadcast: action=${intent?.action}")
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = PreferenceRepository(context).preferencesFlow.first()
                Log.d("ReminderReceiver", "Reminder enabled=${preferences.reminder.enabled}, label=${preferences.reminder.label}")
                if (preferences.reminder.enabled) {
                    ReminderNotifier.show(context, preferences.reminder.label)
                    ReminderScheduler.schedule(context, preferences.reminder)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
