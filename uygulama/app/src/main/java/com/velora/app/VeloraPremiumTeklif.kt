package com.velora.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object VeloraPremiumTeklif {

    private const val DOSYA = "velora_premium_teklif"
    private val bekleyenler = mutableSetOf<Int>()

    fun kontrolEt(activity: Activity, gecikme: Long = 0L) {
        val id = OturumYoneticisi.kullaniciId
        val token = OturumYoneticisi.tokenGetir()

        if (id <= 0 || token == null) return

        val prefs = activity.getSharedPreferences(
            DOSYA, Context.MODE_PRIVATE
        )
        val anahtar = "gosterildi_$id"

        if (prefs.getBoolean(anahtar, false)) return
        if (!bekleyenler.add(id)) return

        Thread {
            try {
                val uyelik = VeloraApi.uyelikGetir()

                activity.runOnUiThread {
                    Handler(Looper.getMainLooper()).postDelayed({
                        bekleyenler.remove(id)

                        if (!activity.isFinishing &&
                            !activity.isDestroyed &&
                            activity.hasWindowFocus() &&
                            OturumYoneticisi.kullaniciId == id &&
                            OturumYoneticisi.tokenGetir() == token &&
                            uyelik.has("premium_aktif") &&
                            !uyelik.optBoolean("premium_aktif") &&
                            !prefs.getBoolean(anahtar, false)
                        ) {
                            val paketler =
                                uyelik.optJSONObject("premium_paketler")

                            val aylik = paketler
                                ?.optJSONObject("aylik")
                                ?.optString("tutar").orEmpty()

                            val yillik = paketler
                                ?.optJSONObject("yillik")
                                ?.optString("tutar").orEmpty()

                            if (aylik.isNotBlank() &&
                                yillik.isNotBlank()
                            ) {
                                goster(activity, aylik, yillik)
                                prefs.edit()
                                    .putBoolean(anahtar, true)
                                    .apply()
                            }
                        }
                    }, gecikme)
                }
            } catch (_: Exception) {
                activity.runOnUiThread {
                    bekleyenler.remove(id)
                }
            }
        }.start()
    }

    private fun goster(
        a: Activity,
        aylik: String,
        yillik: String
    ) {
        val scroll = ScrollView(a)
        val alan = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            val p = (20 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            background = a.raporZemin(R.color.velora_canvas)
        }

        scroll.addView(alan)

        alan.addView(a.raporMetin("V E L O R A", 13f, true).apply {
            gravity = Gravity.CENTER
        })

        alan.addView(a.raporMetin(
            "Bakım yolculuğunu kişiselleştir.", 29f
        ).apply {
            editorial()
            gravity = Gravity.CENTER
        })

        alan.addView(a.raporMetin(
            "Sana uygun üyelik planını keşfet.", 14f
        ).apply {
            gravity = Gravity.CENTER
        })

        val dialog = MaterialAlertDialogBuilder(a)
            .setView(scroll)
            .setNegativeButton("Kapat", null)
            .create()

        alan.addView(
            VeloraPaketKartlari.olustur(
                a, aylik, yillik,
                secim = { plan ->
                    dialog.dismiss()
                    if (plan != "free") {
                        a.startActivity(
                            Intent(a, UyelikActivity::class.java)
                                .putExtra("premium_plan", plan)
                        )
                    }
                }
            )
        )

        alan.addView(a.raporMetin(
            "Aylık veya yıllık üyeliğini seç.", 12f
        ).apply {
            gravity = Gravity.CENTER
        })

        dialog.show()

        val ekran = a.resources.displayMetrics
        val genislik = minOf(
            (ekran.widthPixels * 0.95).toInt(),
            (1100 * ekran.density).toInt()
        )
        dialog.window?.setLayout(genislik, -2)
    }
}
