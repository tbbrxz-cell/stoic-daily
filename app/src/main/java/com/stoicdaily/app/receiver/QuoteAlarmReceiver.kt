package com.stoicdaily.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stoicdaily.app.data.QuoteRotator
import com.stoicdaily.app.scheduler.QuoteScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuoteAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != QuoteScheduler.ACTION_ROTATE) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                QuoteRotator.rotate(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
