package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Conversation

object ChatNotificationHelper {
    private const val CHANNEL_ID = "haraj_chat_messages"
    private const val CHANNEL_NAME = "رسائل المحادثات الفورية"
    private const val CHANNEL_DESC = "إشعارات صوتية فورية عند استلام رسالة نصية أو صوتية أو وسائط"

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

    fun showIncomingMessageNotification(
        context: Context,
        conversation: Conversation,
        activeConversationId: String?,
        currentUserId: String
    ) {
        if (conversation.id.isBlank()) return
        if (conversation.id == activeConversationId) return
        if (conversation.lastSenderId.isBlank() || conversation.lastSenderId == currentUserId) return

        ensureChannel(context)
        if (!AdminNotificationHelper.hasNotificationPermission(context)) return

        val senderLabel = conversation.lastSenderName.ifBlank {
            if (conversation.buyerId == currentUserId) conversation.sellerName else conversation.buyerName
        }.ifBlank { "عضو حراج الأحساء" }
        val messagePreview = conversation.lastMessage.ifBlank { "رسالة جديدة" }
        val listingTitle = conversation.listingTitle.ifBlank { "محادثة حراج الأحساء" }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_conversation_id", conversation.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("chat_${conversation.id}").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_haraj)
            .setContentTitle("رسالة جديدة من $senderLabel")
            .setContentText(messagePreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$listingTitle\n$messagePreview"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 220, 120, 220))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("chat_${conversation.id}").hashCode(), notification)
        }
    }
}
