package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Play-compliant Foreground Service (foregroundServiceType="dataSync") that keeps
 * multi-project AI conversations alive in memory even when the user switches projects
 * or exits the app, and shuts itself down cleanly as soon as all AI jobs finish.
 */
class AiAgentForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALL) {
            StudioRuntime.stopAllAiTasks()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val activeCount = intent?.getIntExtra(EXTRA_ACTIVE_COUNT, 1)?.coerceAtLeast(1) ?: 1
        val activeLabel = intent?.getStringExtra(EXTRA_ACTIVE_LABEL).orEmpty()
        val notification = buildNotification(this, activeCount, activeLabel)

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        }.onFailure {
            // Fallback for any OEM edge case while keeping process clean
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ONGOING_ID = "ai_agent_running"
        const val NOTIFICATION_ID = 5201
        private const val ACTION_STOP_ALL = "com.example.action.STOP_ALL_AI"
        private const val EXTRA_ACTIVE_COUNT = "active_count"
        private const val EXTRA_ACTIVE_LABEL = "active_label"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NotificationManager::class.java) ?: return
                if (nm.getNotificationChannel(CHANNEL_ONGOING_ID) == null) {
                    val ch = NotificationChannel(
                        CHANNEL_ONGOING_ID,
                        "AI Background Tasks",
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply {
                        description = "Keeps active AI video editing conversations running when switching apps."
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(ch)
                }
            }
        }

        fun buildNotification(context: Context, activeCount: Int, activeLabel: String): Notification {
            ensureChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                5202,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val stopIntent = Intent(context, AiAgentForegroundService::class.java).apply {
                action = ACTION_STOP_ALL
            }
            val stopPi = PendingIntent.getService(
                context,
                5203,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val title = if (activeCount == 1 && activeLabel.isNotBlank()) {
                "AI working on $activeLabel"
            } else {
                "AI working on $activeCount project${if (activeCount == 1) "" else "s"}"
            }
            val body = "Running in background — you'll be notified when complete or input is needed."

            return NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(openPi)
                .addAction(0, "Stop All", stopPi)
                .build()
        }

        fun startOrUpdate(context: Context, activeCount: Int, activeLabel: String) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, AiAgentForegroundService::class.java).apply {
                putExtra(EXTRA_ACTIVE_COUNT, activeCount)
                putExtra(EXTRA_ACTIVE_LABEL, activeLabel)
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, AiAgentForegroundService::class.java))
            }
        }
    }
}
