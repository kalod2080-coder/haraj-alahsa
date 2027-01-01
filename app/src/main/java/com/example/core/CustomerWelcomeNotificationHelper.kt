package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

data class CustomerWelcomeAlert(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String
)

object CustomerWelcomeNotificationHelper {
    private const val CHANNEL_ID = "haraj_customer_welcome_v1"
    private const val CHANNEL_NAME = "ترحيب وتنبيهات حراج الأحساء"
    private const val CHANNEL_DESC = "إشعارات الترحيب والعمولة ورصيد المحفظة للعملاء الجدد"
    private const val PREFS_NAME = "haraj_customer_welcome_prefs"
    private const val KEY_PENDING_PREFIX = "pending_welcome_"
    private const val KEY_SENT_PREFIX = "sent_welcome_"
    private const val KEY_UNREAD_COUNT_PREFIX = "unread_welcome_count_"

    val WELCOME_ALERTS = listOf(
        CustomerWelcomeAlert(
            id = "welcome_1_intro",
            title = "أهلاً بك في حراج الأحساء المحدّث 📢",
            body = "تصفح عروض الهفوف والمبرز والعيون والعمران والجفر والقرى بسرعة وسهولة.",
            timeLabel = "ترحيب"
        ),
        CustomerWelcomeAlert(
            id = "welcome_2_commission",
            title = "تذكير بعمولة التطبيق (2.5%) ✅",
            body = "عمولة حراج الأحساء 2.5% من قيمة البيع أمانة في ذمة البائع.",
            timeLabel = "ميثاق العمولة"
        ),
        CustomerWelcomeAlert(
            id = "welcome_3_points",
            title = "رصيد ترحيبي عند انضمامك لحراج الأحساء 🎁",
            body = "تمت إضافة +50 عملة ذهبية مجانية 🪙 إلى رصيد محفظتك للتثبيت.",
            timeLabel = "هدية العملات الذهبية 🪙"
        )
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 220, 120, 220)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun markPendingWelcome(context: Context, uid: String) {
        if (uid.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$KEY_PENDING_PREFIX$uid", true)
            .apply()
    }

    fun hasPendingWelcome(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_PENDING_PREFIX$uid", false)
    }

    fun hasSentWelcome(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_SENT_PREFIX$uid", false)
    }

    fun getUnreadWelcomeCount(context: Context, uid: String): Int {
        if (uid.isBlank()) return 0
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("$KEY_UNREAD_COUNT_PREFIX$uid", 0)
            .coerceIn(0, WELCOME_ALERTS.size)
    }

    fun markWelcomeAlertsRead(context: Context, uid: String): Int {
        if (uid.isBlank()) return 0
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("$KEY_UNREAD_COUNT_PREFIX$uid", 0)
            .apply()
        return 0
    }

    /**
     * Triggers the 3 welcome Android Heads-up notifications with sound & sets unread bell count = 3
     * once for a newly joined customer account.
     */
    fun triggerWelcomeNotificationsIfNeeded(
        context: Context,
        uid: String,
        forceForNewAccount: Boolean
    ): Int {
        if (uid.isBlank()) return 0
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alreadySent = prefs.getBoolean("$KEY_SENT_PREFIX$uid", false)
        val isPending = prefs.getBoolean("$KEY_PENDING_PREFIX$uid", false)
        if (alreadySent && !isPending) {
            return getUnreadWelcomeCount(context, uid)
        }
        if (!forceForNewAccount && !isPending) {
            return getUnreadWelcomeCount(context, uid)
        }

        ensureChannel(context)
        prefs.edit()
            .putBoolean("$KEY_PENDING_PREFIX$uid", false)
            .putBoolean("$KEY_SENT_PREFIX$uid", true)
            .putInt("$KEY_UNREAD_COUNT_PREFIX$uid", WELCOME_ALERTS.size)
            .apply()

        if (hasPermission(context)) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            WELCOME_ALERTS.forEachIndexed { index, alert ->
                val notifId = ("welcome_${uid}_${alert.id}").hashCode()
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_haraj)
                    .setContentTitle(alert.title)
                    .setContentText(alert.body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)

                if (index == 0) {
                    builder.setDefaults(NotificationCompat.DEFAULT_ALL)
                        .setVibrate(longArrayOf(0, 220, 120, 220))
                } else {
                    builder.setSilent(false)
                }

                runCatching {
                    NotificationManagerCompat.from(context).notify(notifId, builder.build())
                }
            }
        }
        return WELCOME_ALERTS.size
    }
}
