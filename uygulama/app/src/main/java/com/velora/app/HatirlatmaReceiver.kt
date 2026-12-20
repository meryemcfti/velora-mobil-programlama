package com.velora.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class HatirlatmaReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("hatirlatma_id", -1)

        if (id <= 0) return

        val token = OturumYoneticisi.tokenGetir() ?: return

        val kayit = context.getSharedPreferences(
            "velora_hatirlatmalar", Context.MODE_PRIVATE
        ).all[id.toString()] as? String

        if (kayit != HatirlatmaYoneticisi.tokenOzeti(token)) return

        val saat = intent.getIntExtra("saat", -1)
        val dakika = intent.getIntExtra("dakika", -1)

        if (saat in 0..23 && dakika in 0..59) {
            HatirlatmaYoneticisi.planla(context, id, saat, dakika)
        }


        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) return

        val yonetici = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val kanalId = "velora_bakim"

        if (Build.VERSION.SDK_INT >= 26) {
            yonetici.createNotificationChannel(
                NotificationChannel(
                    kanalId,
                    "Bakım hatırlatmaları",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val acilis = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val bildirim = NotificationCompat.Builder(context, kanalId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Velora")
            .setContentText("Günlük bakım rutininizin zamanı geldi.")
            .setContentIntent(acilis)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        yonetici.notify(id, bildirim)
    }
}
