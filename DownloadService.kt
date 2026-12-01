package com.antor.boipodo.download

import com.antor.boipodo.ui.tr
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** ব্যাকগ্রাউন্ডে ডাউনলোড চালু রাখা Foreground Service (শুধু কিউ সক্রিয় থাকলে চলে) */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watcher: Job? = null

    companion object {
        private const val NOTIF_ID = 4101
        private const val ACTION_PAUSE_ALL = "com.antor.boipodo.PAUSE_ALL"

        fun createChannels(ctx: Context) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(BookDownloader.CH_PROGRESS, tr("ডাউনলোডের অগ্রগতি"), NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(BookDownloader.CH_DONE, tr("ডাউনলোড সম্পন্ন/ব্যর্থ"), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }

        fun ensureRunning(ctx: Context) {
            runCatching {
                ContextCompat.startForegroundService(ctx, Intent(ctx, DownloadService::class.java))
            }
        }

        private fun build(ctx: Context, active: List<DownloadItem>): Notification {
            val first = active.firstOrNull()
            val pct = ((first?.progress ?: 0f) * 100).toInt()
            val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
            val open = launch?.let {
                PendingIntent.getActivity(ctx, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val pause = PendingIntent.getService(
                ctx, 1,
                Intent(ctx, DownloadService::class.java).setAction(ACTION_PAUSE_ALL),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Builder(ctx, BookDownloader.CH_PROGRESS)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(if (active.size > 1) tr("{0}টি বই ডাউনলোড হচ্ছে", active.size) else tr("বই ডাউনলোড হচ্ছে"))
                .setContentText(first?.title ?: "")
                .setProgress(100, pct, first == null || first.total <= 0)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(open)
                .addAction(0, tr("সব বিরতি"), pause)
                .build()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels(this)
        val items = BookDownloader.get(this).items.value.filter { it.isActive }
        ServiceCompat.startForeground(this, NOTIF_ID, build(this, items), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val dl = BookDownloader.get(this)
        if (intent?.action == ACTION_PAUSE_ALL) dl.pauseAll()
        if (watcher == null) {
            watcher = scope.launch {
                dl.items.collect { list ->
                    val active = list.filter { it.isActive }
                    if (active.isEmpty()) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        runCatching { nm.notify(NOTIF_ID, build(this@DownloadService, active)) }
                        delay(800)
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
