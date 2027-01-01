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

object SubscriptionNotificationHelper {
    private const val CHANNEL_ID = "haraj_vip_subscription_v1"
    private const val CHANNEL_NAME = "اشتراكات وتوثيق حراج الأحساء"
    private const val CHANNEL_DESC = "تنبيهات تفعيل الباقات وشارة التوثيق الخضراء وانتهاء الصلاحية"
    const val ACTIVATED_TITLE = "تم تفعيل اشتراكك بنجاح لمدة 30 يوماً ✅"
    const val PENDING_TITLE = "طلبك قيد المراجعة ⏳"
    const val APPROVED_TITLE = "تم اعتماد توثيق حسابك بنجاح ✅"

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

    fun showVerificationPendingNotification(
        context: Context,
        tier: SubscriptionTier
    ) {
        val body = "تم خصم ${tier.pointsCost} عملة ذهبية 🪙 لطلب التوثيق (${tier.titleAr}). طلب توثيق بانتظار اعتماد الإدارة وسيتم إشعارك فور التفعيل."
        postNotification(
            context = context,
            notifId = ("vip_pending_${tier.storageKey}_${System.currentTimeMillis() / 1000L}").hashCode(),
            title = PENDING_TITLE,
            body = body
        )
    }

    fun showVerificationApprovedNotification(
        context: Context,
        tier: SubscriptionTier
    ) {
        val body = "تم اعتماد طلب التوثيق وتفعيل شارة التوثيق الخضراء ✓ (${tier.titleAr}) لمدة 30 يوماً."
        postNotification(
            context = context,
            notifId = ("vip_approved_${tier.storageKey}_${System.currentTimeMillis() / 1000L}").hashCode(),
            title = APPROVED_TITLE,
            body = body
        )
    }

    fun showSubscriptionActivatedNotification(
        context: Context,
        tier: SubscriptionTier
    ) {
        val body = "تم خصم ${tier.pointsCost} عملة ذهبية 🪙 لـ ${tier.titleAr} وتفعيل شارة التوثيق الخضراء ✓ في ملفك وجميع إعلاناتك."
        postNotification(
            context = context,
            notifId = ("vip_${tier.storageKey}_${System.currentTimeMillis() / 1000L}").hashCode(),
            title = ACTIVATED_TITLE,
            body = body
        )
    }

    fun showPaymentNotification(
        context: Context,
        notifId: String,
        title: String,
        body: String
    ) {
        postNotification(
            context = context,
            notifId = ("pay_$notifId").hashCode(),
            title = title,
            body = body
        )
    }

    private fun postNotification(
        context: Context,
        notifId: Int,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        if (!hasPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_haraj)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 220, 120, 220))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }
}
