package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ShieldLockApp

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ServiceController.ACTION_LOCK_NOW) {
            val app = context.applicationContext as ShieldLockApp
            app.sessionLockManager.lockAllNow()
            ServiceController.startOrRefresh(context)
        }
    }
}
