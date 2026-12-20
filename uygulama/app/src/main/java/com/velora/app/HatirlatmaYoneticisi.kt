package com.velora.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object HatirlatmaYoneticisi {

    fun tokenOzeti(token: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun bekleyenIntent(
        context: Context,
        id: Int,
        saat: Int = -1,
        dakika: Int = -1
    ): PendingIntent {
        val intent = Intent(context, HatirlatmaReceiver::class.java)
            .putExtra("hatirlatma_id", id)
            .putExtra("saat", saat)
            .putExtra("dakika", dakika)

        return PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun planla(context: Context, id: Int, saat: Int, dakika: Int) {
        val zaman = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, saat)
            set(Calendar.MINUTE, dakika)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val alarm = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        val intent = bekleyenIntent(context, id, saat, dakika)

        try {
            if (android.os.Build.VERSION.SDK_INT < 31 ||
                alarm.canScheduleExactAlarms()) {
                alarm.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    zaman.timeInMillis,
                    intent
                )
            } else {
                alarm.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    zaman.timeInMillis,
                    intent
                )
            }
        } catch (e: SecurityException) {
            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                zaman.timeInMillis,
                intent
            )
        }

        val tercihler = context.getSharedPreferences(
            "velora_hatirlatmalar", Context.MODE_PRIVATE
        )

        tercihler.edit().putString(id.toString(), OturumYoneticisi.tokenGetir()?.let { token -> tokenOzeti(token) }).apply()
    }

    fun iptal(context: Context, id: Int) {
        val alarm = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        val intent = bekleyenIntent(context, id)
        alarm.cancel(intent)
        intent.cancel()

        context.getSharedPreferences(
            "velora_hatirlatmalar", Context.MODE_PRIVATE
        ).edit().remove(id.toString()).apply()
    }


    @Synchronized
    fun senkronizeEt(context: Context) {
        val token = OturumYoneticisi.tokenGetir() ?: return
        val aktifHatirlatmalar = mutableListOf<org.json.JSONObject>()
        val rutinler = VeloraApi.rutinleriGetir()

        for (i in 0 until rutinler.length()) {
            if (OturumYoneticisi.tokenGetir() != token) return
            val rutin = rutinler.getJSONObject(i)

            if (!rutin.optBoolean("aktif")) continue

            val kayitlar = VeloraApi.hatirlatmalariGetir(
                rutin.getInt("id")
            )

            for (j in 0 until kayitlar.length()) {
                val h = kayitlar.getJSONObject(j)

                if (h.optBoolean("aktif")) {
                    aktifHatirlatmalar.add(h)
                }
            }
        }

        synchronized(OturumYoneticisi) {
            if (OturumYoneticisi.tokenGetir() != token) return

            tumunuIptal(context)

            aktifHatirlatmalar.forEach { h ->
                planla(
                    context,
                    h.getInt("id"),
                    h.getInt("saat"),
                    h.getInt("dakika")
                )
            }
        }
    }

    @Synchronized
    fun tumunuIptal(context: Context) {
        val tercihler = context.getSharedPreferences(
            "velora_hatirlatmalar", Context.MODE_PRIVATE
        )

        tercihler.all.keys.toList().forEach {
            it.toIntOrNull()?.let { id -> iptal(context, id) }
        }
    }
}
