package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AdminCustomerAlert(
    val id: String,
    val userId: String,
    val customerName: String,
    val phone: String,
    val email: String,
    val registeredAtText: String,
    val timestampMs: Long,
    val isUnread: Boolean = true,
    val title: String = AdminNotificationHelper.NEW_CUSTOMER_TITLE,
    val body: String = ""
)

object AdminNotificationHelper {
    private const val CHANNEL_ID = "haraj_admin_new_customers_v2"
    private const val CHANNEL_NAME = "تنبيهات العملاء الجدد"
    private const val CHANNEL_DESC = "إشعارات فورية للمالك عند دخول أو تسجيل عميل في حراج الأحساء"
    private const val PREFS_NAME = "haraj_admin_alerts_prefs"
    private const val KEY_INITIALIZED_PREFIX = "initialized_"
    private const val KEY_KNOWN_IDS_PREFIX = "known_ids_"
    private const val KEY_ALERTS_PREFIX = "alerts_"
    private const val KEY_SHOWN_HEADSUP_PREFIX = "shown_headsup_"
    private const val MAX_STORED_ALERTS = 50

    const val NEW_CUSTOMER_TITLE = "دخول عميل في حراج الأحساء 🔔"

    private val dateTimeFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)

    fun formatDateTime(timeMs: Long): String = dateTimeFormat.format(Date(timeMs))

    fun isSameLocalDay(timeMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (timeMs <= 0L) return false
        val calTarget = Calendar.getInstance().apply { timeInMillis = timeMs }
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }
        return calTarget.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) &&
            calTarget.get(Calendar.DAY_OF_YEAR) == calNow.get(Calendar.DAY_OF_YEAR)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 300, 150, 300)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(
                        android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun shouldTriggerHeadsUp(context: Context, adminUid: String, notifId: String): Boolean {
        if (notifId.isBlank()) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val shown = prefs.getStringSet("$KEY_SHOWN_HEADSUP_PREFIX$adminUid", emptySet()) ?: emptySet()
        return !shown.contains(notifId)
    }

    fun markHeadsUpTriggered(context: Context, adminUid: String, notifId: String) {
        if (notifId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet("$KEY_SHOWN_HEADSUP_PREFIX$adminUid", emptySet()) ?: emptySet())
            .toMutableSet()
        updated.add(notifId)
        val trimmed = if (updated.size > 120) updated.toList().takeLast(80).toSet() else updated
        prefs.edit().putStringSet("$KEY_SHOWN_HEADSUP_PREFIX$adminUid", trimmed).apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNewCustomerSystemNotification(
        context: Context,
        alert: AdminCustomerAlert
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val phoneLabel = alert.phone.ifBlank { "غير مسجل" }
        val emailLabel = alert.email.ifBlank { "غير مسجل" }
        val body = "الاسم: ${alert.customerName}\nالجوال: $phoneLabel\nالبريد: $emailLabel\nالوقت: ${alert.registeredAtText}"

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_haraj)
            .setContentTitle(NEW_CUSTOMER_TITLE)
            .setContentText("${alert.customerName} • $phoneLabel")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 250, 150, 250))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
        }
    }

    fun showFirestoreAdminNotification(
        context: Context,
        notifId: String,
        title: String,
        body: String,
        timeFormatted: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val fullBody = "$body\nالوقت: $timeFormatted"
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_haraj)
            .setContentTitle(title.ifBlank { NEW_CUSTOMER_TITLE })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 300, 150, 300))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId.hashCode(), notification)
        }
    }

    fun loadStoredAlerts(context: Context, adminUid: String): List<AdminCustomerAlert> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_ALERTS_PREFIX$adminUid", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AdminCustomerAlert(
                            id = obj.optString("id"),
                            userId = obj.optString("userId"),
                            customerName = obj.optString("customerName"),
                            phone = obj.optString("phone"),
                            email = obj.optString("email"),
                            registeredAtText = obj.optString("registeredAtText"),
                            timestampMs = obj.optLong("timestampMs"),
                            isUnread = obj.optBoolean("isUnread", false),
                            title = obj.optString("title").ifBlank { NEW_CUSTOMER_TITLE },
                            body = obj.optString("body")
                        )
                    )
                }
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    private fun saveStoredAlerts(context: Context, adminUid: String, alerts: List<AdminCustomerAlert>) {
        val trimmed = alerts.sortedByDescending { it.timestampMs }.take(MAX_STORED_ALERTS)
        val arr = JSONArray()
        trimmed.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("userId", a.userId)
                    put("customerName", a.customerName)
                    put("phone", a.phone)
                    put("email", a.email)
                    put("registeredAtText", a.registeredAtText)
                    put("timestampMs", a.timestampMs)
                    put("isUnread", a.isUnread)
                    put("title", a.title)
                    put("body", a.body)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_ALERTS_PREFIX$adminUid", arr.toString())
            .apply()
    }

    fun markAllAlertsRead(context: Context, adminUid: String): List<AdminCustomerAlert> {
        val updated = loadStoredAlerts(context, adminUid).map { it.copy(isUnread = false) }
        saveStoredAlerts(context, adminUid, updated)
        return updated
    }

    /**
     * Diffs the latest live `/users` snapshot against locally known user IDs for this admin.
     * On first baseline sync, stores existing IDs and surfaces customers who joined today as
     * in-app alerts (without spamming system popups). Any subsequent newly registered user
     * immediately produces both an in-app alert and an Android system notification.
     */
    fun processUsersSnapshot(
        context: Context,
        adminUid: String,
        users: List<UserProfile>
    ): Pair<List<AdminCustomerAlert>, List<AdminCustomerAlert>> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialized = prefs.getBoolean("$KEY_INITIALIZED_PREFIX$adminUid", false)
        val knownIds = prefs.getStringSet("$KEY_KNOWN_IDS_PREFIX$adminUid", emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
        val existingAlerts = loadStoredAlerts(context, adminUid).toMutableList()
        val newlyDetected = mutableListOf<AdminCustomerAlert>()

        val currentIds = users.mapNotNull { u ->
            u.id.ifBlank { u.userId }.takeIf { it.isNotBlank() }
        }.toSet()

        if (!initialized) {
            knownIds.addAll(currentIds)
            // Seed today's registrations into in-app history so owner immediately sees today's sign-ups
            val nowMs = System.currentTimeMillis()
            users.filter { u ->
                val uid = u.id.ifBlank { u.userId }
                val regMs = u.createdAt?.toDate()?.time ?: 0L
                uid.isNotBlank() && uid != adminUid && isSameLocalDay(regMs, nowMs)
            }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.forEach { u ->
                val uid = u.id.ifBlank { u.userId }
                if (existingAlerts.none { it.userId == uid }) {
                    val regMs = u.createdAt?.toDate()?.time ?: nowMs
                    existingAlerts.add(
                        AdminCustomerAlert(
                            id = "new_user_$uid",
                            userId = uid,
                            customerName = u.displayName.ifBlank { "عميل جديد" },
                            phone = u.phone,
                            email = u.email,
                            registeredAtText = formatDateTime(regMs),
                            timestampMs = regMs,
                            isUnread = false
                        )
                    )
                }
            }
            prefs.edit()
                .putBoolean("$KEY_INITIALIZED_PREFIX$adminUid", true)
                .putStringSet("$KEY_KNOWN_IDS_PREFIX$adminUid", knownIds)
                .apply()
            saveStoredAlerts(context, adminUid, existingAlerts)
            return existingAlerts.sortedByDescending { it.timestampMs } to emptyList()
        }

        val unseenUsers = users.filter { u ->
            val uid = u.id.ifBlank { u.userId }
            uid.isNotBlank() && uid != adminUid && !knownIds.contains(uid)
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: System.currentTimeMillis() }

        if (unseenUsers.isNotEmpty()) {
            unseenUsers.forEach { u ->
                val uid = u.id.ifBlank { u.userId }
                knownIds.add(uid)
                val regMs = u.createdAt?.toDate()?.time
                    ?: u.updatedAt?.toDate()?.time
                    ?: System.currentTimeMillis()
                val alert = AdminCustomerAlert(
                    id = "new_user_$uid",
                    userId = uid,
                    customerName = u.displayName.ifBlank { "عميل جديد" },
                    phone = u.phone,
                    email = u.email,
                    registeredAtText = formatDateTime(regMs),
                    timestampMs = regMs,
                    isUnread = true
                )
                existingAlerts.removeAll { it.userId == uid }
                existingAlerts.add(0, alert)
                newlyDetected.add(alert)
                showNewCustomerSystemNotification(context, alert)
            }
            prefs.edit()
                .putStringSet("$KEY_KNOWN_IDS_PREFIX$adminUid", knownIds)
                .apply()
            saveStoredAlerts(context, adminUid, existingAlerts)
        }

        return existingAlerts.sortedByDescending { it.timestampMs } to newlyDetected
    }
}
