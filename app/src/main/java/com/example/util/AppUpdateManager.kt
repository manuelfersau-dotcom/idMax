package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R

/**
 * Minimal local snapshot of the active signed-in session so that after an app update
 * (or temporary auth reload delay), the user remains on the biometric lock screen and
 * immediately regains access to their intact local Room vault with fingerprint or PIN.
 * Cleared ONLY when the user explicitly taps Sign Out.
 */
data class PersistedSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String?,
    val isGoogleUser: Boolean,
    val hasPasswordProvider: Boolean
)

/**
 * Detects app version upgrades both in the background (MY_PACKAGE_REPLACED) and on launch,
 * notifies the user with a push notification ("La app ha sido actualizada a la versión más reciente."),
 * and persists the active local session metadata across updates without touching Room data or attachments.
 */
object AppUpdateManager {
    const val UPDATES_CHANNEL_ID = "idve_app_updates"
    const val UPDATE_NOTIFICATION_ID = 41001

    private const val PREFS_NAME = "idve_app_state"
    private const val KEY_LAST_VERSION_CODE = "last_seen_version_code"
    private const val KEY_PENDING_UPDATE_VERSION = "pending_update_banner_version"

    private const val KEY_SESSION_UID = "session_uid"
    private const val KEY_SESSION_EMAIL = "session_email"
    private const val KEY_SESSION_NAME = "session_display_name"
    private const val KEY_SESSION_PHOTO = "session_photo_url"
    private const val KEY_SESSION_IS_GOOGLE = "session_is_google"
    private const val KEY_SESSION_HAS_PASSWORD = "session_has_password"

    private const val DATABASE_NAME = "idve_local_vault.db"
    private const val LOCK_PREFS_NAME = "idve_lock_prefs"

    const val DEFAULT_UPDATE_TITLE_ES = "idMax actualizado"
    const val DEFAULT_UPDATE_BODY_ES = "La app ha sido actualizada a la versión más reciente."

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(UPDATES_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    UPDATES_CHANNEL_ID,
                    "Actualizaciones de la app",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisos cuando idMax se actualiza a una nueva versión."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    // --- Persisted Session Snapshot ---

    fun saveActiveSession(context: Context, session: PersistedSession) {
        if (session.uid.isBlank()) return
        prefs(context).edit()
            .putString(KEY_SESSION_UID, session.uid)
            .putString(KEY_SESSION_EMAIL, session.email)
            .putString(KEY_SESSION_NAME, session.displayName)
            .putString(KEY_SESSION_PHOTO, session.photoUrl)
            .putBoolean(KEY_SESSION_IS_GOOGLE, session.isGoogleUser)
            .putBoolean(KEY_SESSION_HAS_PASSWORD, session.hasPasswordProvider)
            .apply()
    }

    fun loadActiveSession(context: Context): PersistedSession? {
        val p = prefs(context)
        val uid = p.getString(KEY_SESSION_UID, null).orEmpty()
        if (uid.isBlank()) return null
        return PersistedSession(
            uid = uid,
            email = p.getString(KEY_SESSION_EMAIL, "").orEmpty(),
            displayName = p.getString(KEY_SESSION_NAME, "").orEmpty(),
            photoUrl = p.getString(KEY_SESSION_PHOTO, null)?.takeIf { it.isNotBlank() },
            isGoogleUser = p.getBoolean(KEY_SESSION_IS_GOOGLE, true),
            hasPasswordProvider = p.getBoolean(KEY_SESSION_HAS_PASSWORD, false)
        )
    }

    fun clearActiveSession(context: Context) {
        prefs(context).edit()
            .remove(KEY_SESSION_UID)
            .remove(KEY_SESSION_EMAIL)
            .remove(KEY_SESSION_NAME)
            .remove(KEY_SESSION_PHOTO)
            .remove(KEY_SESSION_IS_GOOGLE)
            .remove(KEY_SESSION_HAS_PASSWORD)
            .apply()
    }

    // --- Version Upgrade Detection & Notification ---

    private fun hasExistingLocalData(context: Context): Boolean {
        val appCtx = context.applicationContext
        val dbFile = appCtx.getDatabasePath(DATABASE_NAME)
        if (dbFile.exists() && dbFile.length() > 0L) return true
        val lockPrefs = appCtx.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE)
        if (lockPrefs.all.isNotEmpty()) return true
        if (loadActiveSession(appCtx) != null) return true
        return false
    }

    /**
     * Checks whether the installed app version is newer than the last recorded version.
     * Fires the update push notification at most once per versionCode upgrade.
     * Returns true if an upgrade was detected on this call.
     */
    fun checkAndNotifyAppUpdate(
        context: Context,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        forcePackageReplaced: Boolean = false
    ): Boolean {
        val p = prefs(context)
        val lastSeen = p.getInt(KEY_LAST_VERSION_CODE, -1)

        val isUpgrade = when {
            forcePackageReplaced && lastSeen < currentVersionCode -> true
            lastSeen in 1 until currentVersionCode -> true
            lastSeen == -1 && hasExistingLocalData(context) -> true
            else -> false
        }

        if (isUpgrade) {
            p.edit()
                .putInt(KEY_LAST_VERSION_CODE, currentVersionCode)
                .putString(KEY_PENDING_UPDATE_VERSION, currentVersionName)
                .apply()
            showAppUpdatedNotification(context, currentVersionName)
            return true
        }

        if (lastSeen < currentVersionCode) {
            // Genuine fresh install: record baseline version without showing an update notice.
            p.edit().putInt(KEY_LAST_VERSION_CODE, currentVersionCode).apply()
        }
        return false
    }

    fun getPendingUpdateVersion(context: Context): String? =
        prefs(context).getString(KEY_PENDING_UPDATE_VERSION, null)?.takeIf { it.isNotBlank() }

    fun clearPendingUpdateNotice(context: Context) {
        prefs(context).edit().remove(KEY_PENDING_UPDATE_VERSION).apply()
    }

    fun showAppUpdatedNotification(
        context: Context,
        versionName: String = BuildConfig.VERSION_NAME
    ): Boolean {
        if (!ShipmentReminderManager.hasNotificationPermission(context)) return false
        ensureChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UPDATES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_idgital_isotipo)
            .setContentTitle(DEFAULT_UPDATE_TITLE_ES)
            .setContentText(DEFAULT_UPDATE_BODY_ES)
            .setSubText("v$versionName")
            .setStyle(NotificationCompat.BigTextStyle().bigText(DEFAULT_UPDATE_BODY_ES))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}

/**
 * Triggered immediately by Android when the app is updated in place (MY_PACKAGE_REPLACED),
 * preserving all local data and pushing the update confirmation notification right away.
 */
class AppUpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        AppUpdateManager.checkAndNotifyAppUpdate(
            context = context,
            forcePackageReplaced = true
        )
    }
}
