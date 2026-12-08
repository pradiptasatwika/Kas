package com.example.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class InstallSessionEvent {
    data class PendingUserConfirmation(val confirmIntent: Intent) : InstallSessionEvent()
    data class Succeeded(val cleanedBytes: Long) : InstallSessionEvent()
    data class Cancelled(val cleanedBytes: Long) : InstallSessionEvent()
    data class Failed(val message: String, val cleanedBytes: Long) : InstallSessionEvent()
}

object UpdateInstallEventBus {
    private val _events = MutableSharedFlow<InstallSessionEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<InstallSessionEvent> = _events.asSharedFlow()

    fun emit(event: InstallSessionEvent) {
        _events.tryEmit(event)
    }
}

class UpdateInstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    UpdateInstallEventBus.emit(InstallSessionEvent.PendingUserConfirmation(confirmIntent))
                } else {
                    val freed = InAppUpdateManager.cleanupUpdateFilesStatic(context)
                    UpdateInstallEventBus.emit(
                        InstallSessionEvent.Failed("Gagal membuka konfirmasi pemasangan sistem.", freed)
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                val freed = InAppUpdateManager.cleanupUpdateFilesStatic(context)
                InAppUpdateManager.clearPendingCleanupMarker(context)
                UpdateInstallEventBus.emit(InstallSessionEvent.Succeeded(freed))
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                val freed = InAppUpdateManager.cleanupUpdateFilesStatic(context)
                InAppUpdateManager.clearPendingCleanupMarker(context)
                UpdateInstallEventBus.emit(InstallSessionEvent.Cancelled(freed))
            }

            else -> {
                val freed = InAppUpdateManager.cleanupUpdateFilesStatic(context)
                InAppUpdateManager.clearPendingCleanupMarker(context)
                val friendlyError = when (status) {
                    PackageInstaller.STATUS_FAILURE_CONFLICT ->
                        "Tanda tangan APK tidak cocok dengan versi terpasang (pastikan menggunakan signing key yang sama)."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                        "APK pembaruan tidak kompatibel dengan perangkat ini."
                    PackageInstaller.STATUS_FAILURE_STORAGE ->
                        "Ruang penyimpanan perangkat tidak mencukupi untuk memasang pembaruan."
                    PackageInstaller.STATUS_FAILURE_INVALID ->
                        "File APK pembaruan rusak atau tidak valid."
                    else ->
                        if (statusMessage.isNotBlank()) "Pemasangan gagal: $statusMessage"
                        else "Pemasangan pembaruan gagal (kode: $status)."
                }
                UpdateInstallEventBus.emit(InstallSessionEvent.Failed(friendlyError, freed))
            }
        }
    }
}
