package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.model.ParcelShipment
import com.example.data.model.ParcelStatus
import com.example.data.model.sanitizeHttpsUrl
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CachedShipmentReminder(
    val id: String,
    val carrierName: String,
    val trackingNumber: String,
    val description: String,
    val status: String,
    val reminderEnabled: Boolean,
    val reminderIntervalHours: Int,
    val lastCheckedAt: Long,
    val lastNotifiedAt: Long,
    val createdAtMillis: Long
)

object ShipmentReminderManager {
    const val CHANNEL_ID = "idve_shipments_reminders"
    const val EXTRA_OPEN_DESTINATION = "open_destination"
    const val DESTINATION_SHIPMENTS = "SHIPMENTS"
    private const val PREFS_NAME = "idve_shipment_reminders"
    private const val KEY_REMINDERS_JSON = "reminders_json"
    private const val UNIQUE_WORK_NAME = "idve_shipment_reminder_work"
    private const val MILLIS_PER_HOUR = 3_600_000L

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Recordatorios de encomiendas",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Avisos periódicos para revisar el estatus de tus guías guardadas."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun findDueReminders(
        reminders: List<CachedShipmentReminder>,
        nowMillis: Long
    ): List<CachedShipmentReminder> {
        return reminders.filter { item ->
            val status = ParcelStatus.fromRaw(item.status)
            if (!item.reminderEnabled || !status.isActive) return@filter false
            val intervalMs = item.reminderIntervalHours.coerceAtLeast(1) * MILLIS_PER_HOUR
            val baseline = maxOf(item.lastNotifiedAt, item.lastCheckedAt, item.createdAtMillis)
            baseline > 0L && (nowMillis - baseline) >= intervalMs
        }
    }

    fun loadCachedReminders(context: Context): List<CachedShipmentReminder> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_REMINDERS_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        CachedShipmentReminder(
                            id = id,
                            carrierName = obj.optString("carrierName"),
                            trackingNumber = obj.optString("trackingNumber"),
                            description = obj.optString("description"),
                            status = obj.optString("status", ParcelStatus.REGISTRADO.name),
                            reminderEnabled = obj.optBoolean("reminderEnabled", false),
                            reminderIntervalHours = obj.optInt("reminderIntervalHours", 12),
                            lastCheckedAt = obj.optLong("lastCheckedAt", 0L),
                            lastNotifiedAt = obj.optLong("lastNotifiedAt", 0L),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCachedReminders(context: Context, list: List<CachedShipmentReminder>) {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("carrierName", item.carrierName)
                .put("trackingNumber", item.trackingNumber)
                .put("description", item.description)
                .put("status", item.status)
                .put("reminderEnabled", item.reminderEnabled)
                .put("reminderIntervalHours", item.reminderIntervalHours)
                .put("lastCheckedAt", item.lastCheckedAt)
                .put("lastNotifiedAt", item.lastNotifiedAt)
                .put("createdAtMillis", item.createdAtMillis)
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMINDERS_JSON, arr.toString())
            .apply()
    }

    fun syncReminders(
        context: Context,
        shipments: List<ParcelShipment>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val previous = loadCachedReminders(context).associateBy { it.id }
        val updated = shipments.mapNotNull { shipment ->
            if (shipment.id.isBlank()) return@mapNotNull null
            val prev = previous[shipment.id]
            val createdMs = shipment.createdAt.takeIf { it > 0L }
                ?: prev?.createdAtMillis?.takeIf { it > 0L }
                ?: nowMillis
            CachedShipmentReminder(
                id = shipment.id,
                carrierName = shipment.effectiveCarrierName,
                trackingNumber = shipment.trackingNumber,
                description = shipment.description,
                status = shipment.status,
                reminderEnabled = shipment.isReminderActive,
                reminderIntervalHours = shipment.reminderIntervalHours,
                lastCheckedAt = shipment.lastCheckedAt ?: 0L,
                lastNotifiedAt = prev?.lastNotifiedAt ?: 0L,
                createdAtMillis = createdMs
            )
        }
        saveCachedReminders(context, updated)

        val hasActive = updated.any { it.reminderEnabled }
        runCatching {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (hasActive) {
                val request = PeriodicWorkRequestBuilder<ShipmentReminderWorker>(
                    1, TimeUnit.HOURS
                ).build()
                wm.enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            } else {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    fun markNotified(
        context: Context,
        ids: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (ids.isEmpty()) return
        val updated = loadCachedReminders(context).map { item ->
            if (item.id in ids) item.copy(lastNotifiedAt = nowMillis) else item
        }
        saveCachedReminders(context, updated)
    }

    private fun openShipmentsPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DESTINATION_SHIPMENTS)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showReminderNotification(context: Context, reminder: CachedShipmentReminder): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val statusText = when (ParcelStatus.fromRaw(reminder.status)) {
            ParcelStatus.REGISTRADO -> "Registrado"
            ParcelStatus.EN_TRANSITO -> "En tránsito"
            ParcelStatus.EN_AGENCIA -> "En agencia"
            ParcelStatus.ENTREGADO -> "Entregado"
            ParcelStatus.NOVEDAD -> "Con novedad"
        }
        val title = "Revisa tu envío ${reminder.carrierName}"
        val body = "${reminder.description} · Guía ${reminder.trackingNumber} ($statusText)"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_idgital_isotipo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openShipmentsPendingIntent(context, reminder.id.hashCode()))
            .build()
        return runCatching {
            NotificationManagerCompat.from(context).notify(reminder.id.hashCode(), notification)
            true
        }.getOrDefault(false)
    }

    fun showTestNotification(context: Context, sample: ParcelShipment? = null): Boolean {
        val reminder = if (sample != null) {
            CachedShipmentReminder(
                id = sample.id.ifBlank { "test_shipment" },
                carrierName = sample.effectiveCarrierName,
                trackingNumber = sample.trackingNumber,
                description = sample.description,
                status = sample.status,
                reminderEnabled = true,
                reminderIntervalHours = sample.reminderIntervalHours,
                lastCheckedAt = 0L,
                lastNotifiedAt = 0L,
                createdAtMillis = System.currentTimeMillis()
            )
        } else {
            CachedShipmentReminder(
                id = "test_shipment",
                carrierName = "idMax Encomiendas",
                trackingNumber = "RECORDATORIO",
                description = "Los avisos periódicos para revisar tus guías están activos.",
                status = ParcelStatus.EN_TRANSITO.name,
                reminderEnabled = true,
                reminderIntervalHours = 12,
                lastCheckedAt = 0L,
                lastNotifiedAt = 0L,
                createdAtMillis = System.currentTimeMillis()
            )
        }
        return showReminderNotification(context, reminder)
    }

    fun openCarrierTrackingSafely(
        context: Context,
        rawUrl: String,
        trackingNumber: String,
        copiedFeedback: String
    ): Boolean {
        val safeUrl = sanitizeHttpsUrl(rawUrl)
        if (trackingNumber.isNotBlank()) {
            ShareHelper.copyToClipboard(context, "Guía", trackingNumber, copiedFeedback)
        }
        if (safeUrl.isEmpty()) {
            return false
        }
        AppLockGuard.suppressNextRelock()
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

class ShipmentReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val now = System.currentTimeMillis()
        val reminders = ShipmentReminderManager.loadCachedReminders(applicationContext)
        val due = ShipmentReminderManager.findDueReminders(reminders, now)
        if (due.isEmpty()) return Result.success()
        if (!ShipmentReminderManager.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        val notifiedIds = mutableSetOf<String>()
        due.forEach { item ->
            if (ShipmentReminderManager.showReminderNotification(applicationContext, item)) {
                notifiedIds.add(item.id)
            }
        }
        ShipmentReminderManager.markNotified(applicationContext, notifiedIds, now)
        return Result.success()
    }
}
