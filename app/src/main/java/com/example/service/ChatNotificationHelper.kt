package com.example.service

import android.Manifest
import android.annotation.SuppressLint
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

/**
 * Notificações locais do Android para mensagens recebidas em segundo plano
 * (chat da sala ativa e mensagens privadas do casal), respeitando POST_NOTIFICATIONS
 * e abrindo diretamente a sala/conversa correspondente ao tocar.
 */
class ChatNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "syncwave_chat_messages"
        const val CHANNEL_NAME = "Mensagens do SyncWave"
        const val EXTRA_OPEN_ROOM_CODE = "extra_open_room_code"
        const val EXTRA_OPEN_PRIVATE_PARTNER_ID = "extra_open_private_partner_id"
        private const val ROOM_CHAT_NOTIFICATION_ID = 4101
        private const val PRIVATE_CHAT_NOTIFICATION_ID = 4102
    }

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos de novas mensagens na sala e no espaço Só vocês dois"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyRoomChatMessage(
        roomCode: String,
        roomTitle: String,
        senderName: String,
        messageText: String
    ) {
        if (!hasPermission()) return
        ensureChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROOM_CODE, roomCode)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ROOM_CHAT_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$senderName • $roomTitle")
            .setContentText(messageText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messageText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ROOM_CHAT_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permissão POST_NOTIFICATIONS revogada pelo usuário
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyPrivateChatMessage(
        roomCode: String,
        partnerId: String,
        senderName: String,
        messagePreview: String
    ) {
        if (!hasPermission()) return
        ensureChannel()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROOM_CODE, roomCode)
            putExtra(EXTRA_OPEN_PRIVATE_PARTNER_ID, partnerId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            PRIVATE_CHAT_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$senderName (Só vocês dois)")
            .setContentText(messagePreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messagePreview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(PRIVATE_CHAT_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permissão POST_NOTIFICATIONS revogada pelo usuário
        }
    }

    fun cancelAllChatNotifications() {
        runCatching {
            val mgr = NotificationManagerCompat.from(context)
            mgr.cancel(ROOM_CHAT_NOTIFICATION_ID)
            mgr.cancel(PRIVATE_CHAT_NOTIFICATION_ID)
        }
    }
}
