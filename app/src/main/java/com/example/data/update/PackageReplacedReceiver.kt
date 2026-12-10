package com.example.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.widget.KasFloWidgetProvider

/**
 * Triggered automatically by Android OS immediately after KasFlo finishes replacing its own APK.
 * Cleans leftover installer files, refreshes all Home Screen widgets, and posts a 1-tap heads-up
 * notification so the user can reopen the updated app effortlessly right after OS self-update close.
 */
class PackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        // 1. Clean up temporary installer APK immediately
        InAppUpdateManager.cleanupUpdateFilesStatic(context)

        // 2. Refresh all Home Screen widgets with updated app version/layouts
        KasFloWidgetProvider.requestRefreshAll(context)

        // 3. Post 1-tap heads-up notification to reopen KasFlo immediately
        showUpdatedReadyNotification(context)
    }

    private fun showUpdatedReadyNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pembaruan KasFlo",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi saat pembaruan aplikasi KasFlo selesai dipasang"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            pendingFlags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_update)
            .setContentTitle("KasFlo v${BuildConfig.VERSION_NAME} Siap Dipakai!")
            .setContentText("Pembaruan berhasil dipasang. Ketuk untuk membuka kembali KasFlo.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Buka KasFlo", openPendingIntent)
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Gracefully ignore if notification permission was revoked
        }
    }

    companion object {
        const val CHANNEL_ID = "kasflo_app_updates"
        const val NOTIFICATION_ID = 4041
    }
}
