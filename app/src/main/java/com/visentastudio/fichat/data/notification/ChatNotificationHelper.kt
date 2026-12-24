package com.visentastudio.fichat.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.activities.MainActivity

object ChatNotificationHelper {

    private const val CHANNEL_MESSAGES_ID = "fichat_incoming_messages_v2"
    private const val CHANNEL_SOS_ID = "fichat_sos_alerts_v2"

    fun showIncomingMessageNotification(
        context: Context,
        message: MeshMessage,
        currentUserId: String,
        notifEnabled: Boolean = true,
        soundEnabled: Boolean = true
    ) {
        if (!notifEnabled) return
        if (message.senderId == currentUserId || message.senderId.isBlank()) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val isSos = message.type == MessageType.SOS_BEACON || message.isCriticalSos
        val channelId = if (isSos) CHANNEL_SOS_ID else CHANNEL_MESSAGES_ID

        // Create Notification Channels for Android 8.0 (Oreo) +
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (isSos) {
                val sosChannel = NotificationChannel(
                    CHANNEL_SOS_ID,
                    "FiChat Emergency SOS Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High priority alerts for nearby emergency SOS signals"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 800)
                    if (soundEnabled) {
                        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        val attributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        setSound(alarmUri, attributes)
                    }
                }
                notificationManager.createNotificationChannel(sosChannel)
            } else {
                val msgChannel = NotificationChannel(
                    CHANNEL_MESSAGES_ID,
                    "FiChat Incoming Messages",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications for incoming private and public chat messages"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 100, 250)
                    if (soundEnabled) {
                        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        val attributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        setSound(defaultSoundUri, attributes)
                    }
                }
                notificationManager.createNotificationChannel(msgChannel)
            }
        }

        // Tapping notification opens MainActivity directly
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("senderId", message.senderId)
            putExtra("senderName", message.senderName)
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            message.senderId.hashCode(),
            intent,
            pendingIntentFlags
        )

        val senderTitle = if (message.senderName.isNotBlank() && message.senderName != "User") {
            message.senderName
        } else {
            "FiChat Node ${message.senderId.takeLast(4)}"
        }

        val contentSummary = when (message.type) {
            MessageType.SOS_BEACON -> "🚨 EMERGENCY SOS BEACON BROADCAST!"
            MessageType.IMAGE_FILE -> "📷 Photo received"
            MessageType.AUDIO_VOICE_NOTE -> "🎤 Voice note received"
            MessageType.LOCATION -> "📍 Location shared"
            MessageType.FILE_ATTACHMENT -> "📄 File document received"
            MessageType.PRIVATE_ENCRYPTED -> {
                if (message.isSelfDestruct) {
                    "💣 Secret message (auto-delete)"
                } else {
                    val trimmed = message.content.trim()
                    if (trimmed.startsWith("E2E2:")) {
                        val decrypted = runCatching {
                            com.visentastudio.fichat.data.security.CryptoManager().decryptMessage(trimmed, "")
                        }.getOrDefault(trimmed)
                        if (decrypted.startsWith("E2E2:") || decrypted.startsWith("E2E1:")) {
                            "🔒 Encrypted message"
                        } else {
                            decrypted
                        }
                    } else if (trimmed.startsWith("E2E1:")) {
                        "🔒 Encrypted message"
                    } else {
                        message.content
                    }
                }
            }
            else -> if (message.isSelfDestruct) "💣 Secret message (auto-delete)" else message.content
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fichat)
            .setColor(if (isSos) 0xFFEF4444.toInt() else 0xFF2563EB.toInt())
            .setContentTitle(if (isSos) "🚨 SOS ALERT: $senderTitle" else senderTitle)
            .setContentText(contentSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentSummary))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isSos) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (soundEnabled) {
            val soundUri = RingtoneManager.getDefaultUri(if (isSos) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(soundUri)
        }

        val notifId = if (isSos) 9999 else (message.senderId.hashCode() and 0x7FFFFFFF)
        notificationManager.notify(notifId, builder.build())
    }

    fun showFriendRequestNotification(
        context: Context,
        senderId: String,
        senderName: String,
        title: String = "New Friend Request",
        body: String = "$senderName wants to add you as a friend",
        notifEnabled: Boolean = true,
        soundEnabled: Boolean = true
    ) {
        if (!notifEnabled || senderId.isBlank()) return
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_MESSAGES_ID,
                "FiChat Incoming Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for incoming messages and friend requests"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("openContacts", true)
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("fr_$senderId").hashCode(),
            intent,
            pendingIntentFlags
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES_ID)
            .setSmallIcon(R.drawable.ic_stat_fichat)
            .setColor(0xFF2563EB.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (soundEnabled) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        }

        notificationManager.notify(("fr_$senderId").hashCode() and 0x7FFFFFFF, builder.build())
    }
}
