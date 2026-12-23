package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class AppPermissionStatus(
    val micGranted: Boolean,
    val notificationsGranted: Boolean,
    val notificationsRequiredOnOs: Boolean,
    val hasReviewedConsent: Boolean,
) {
    val allRuntimeGranted: Boolean
        get() = micGranted && (!notificationsRequiredOnOs || notificationsGranted)

    val pendingRuntimeCount: Int
        get() = (if (micGranted) 0 else 1) +
            (if (notificationsRequiredOnOs && !notificationsGranted) 1 else 0)
}

/**
 * Centralized runtime permission inspector & consent state manager.
 *
 * Google Play Policy compliant:
 * - Only declares/requests runtime permissions strictly needed (RECORD_AUDIO, POST_NOTIFICATIONS on API 33+).
 * - Never requests broad storage permissions (READ_EXTERNAL_STORAGE / READ_MEDIA_IMAGES / READ_MEDIA_VIDEO);
 *   media & documents use Android Photo Picker & SAF pickers with per-item user consent.
 */
object AppPermissionsHelper {
    private const val PREFS = "veai_permissions_v1"
    private const val KEY_REVIEWED = "permissions_reviewed"

    fun getStatus(context: Context): AppPermissionStatus {
        val mic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val notifRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val notif = if (notifRequired) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val reviewed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_REVIEWED, false)

        return AppPermissionStatus(
            micGranted = mic,
            notificationsGranted = notif,
            notificationsRequiredOnOs = notifRequired,
            hasReviewedConsent = reviewed,
        )
    }

    fun markReviewed(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REVIEWED, true)
            .apply()
    }

    fun runtimePermissionsToRequest(): Array<String> = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
