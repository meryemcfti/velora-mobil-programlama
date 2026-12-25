package com.velora.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import java.util.Locale

object VeloraPaketKartlari {

    fun olustur(
        context: Context,
        aylik: String,
        yillik: String,
        premiumAktif: Boolean = false,
        secim: (String) -> Unit
    ): LinearLayout {

        val c = context
        fun dp(n: Int) =
            (n * c.resources.displayMetrics.density).toInt()

        fun renk(id: Int) = ContextCompat.getColor(c, id)

        val yesil = renk(R.color.velora_primary)
        val genis = c.resources.configuration.screenWidthDp >= 720
        val locale = Locale.forLanguageTag("tr-TR")

        val ay = aylik.replace(',', '.').toDoubleOrNull()
        val yil = yillik.replace(',', '.').toDoubleOrNull()

        fun para(n: Double?): String =
            if (n == null) "—"
            else String.format(locale, "%,.2f", n)

        val tasarruf = if (ay != null && ay > 0 && yil != null)
            (1 - yil / (ay * 12)) * 100 else 0.0

        val alan = LinearLayout(c).apply {
            orientation = if (genis)
                LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setPadding(0, dp(12), 0, dp(12))
        }

        fun paket(
            plan: String,
            baslik: String,
            altBaslik: String,
            fiyat: String,
            sure: String,
            avantaj: String,
            ozellikler: List<String>,
            buton: String
        ) {
            val yillikPlan = plan == "yillik"

            val kutu = LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply {
                    cornerRadius = dp(22).toFloat()
                    setColor(renk(
                        if (yillikPlan) R.color.velora_sage
                        else R.color.velora_surface
                    ))
                    setStroke(
                        dp(if (yillikPlan) 2 else 1),
                        if (yillikPlan) yesil
                        else renk(R.color.velora_line)
                    )
                }
            }

            kutu.addView(c.raporMetin(
                avantaj, 12f, true
            ).apply {
                setTextColor(yesil)
                minHeight = dp(32)
            })

            kutu.addView(c.raporMetin(
                baslik, 25f
            ).apply {
                editorial()
                minHeight = dp(64)
            })

            kutu.addView(c.raporMetin(
                altBaslik, 13f, muted = true
            ))

            kutu.addView(c.raporMetin(
                fiyat, 27f, true
            ).apply {
                setTextColor(yesil)
            })

            kutu.addView(c.raporMetin(
                sure, 13f, muted = true
            ).apply {
                minHeight = dp(48)
            })

            val dugme = MaterialButton(c).apply {
                text = if (premiumAktif)
                    "Premium aktif" else buton
                textSize = 13f
                isAllCaps = false
                minHeight = dp(52)
                cornerRadius = dp(14)
                backgroundTintList = ColorStateList.valueOf(
                    if (plan == "free")
                        renk(R.color.velora_champagne)
                    else yesil
                )
                setTextColor(
                    if (plan == "free") yesil
                    else android.graphics.Color.WHITE
                )
                isEnabled = !premiumAktif &&
                    (plan == "free" ||
                    (ay != null && yil != null))
                setOnClickListener { secim(plan) }
            }

            kutu.addView(
                dugme, LinearLayout.LayoutParams(-1, -2)
            )

            val cizgi = android.view.View(c).apply {
                setBackgroundColor(renk(R.color.velora_line))
            }

            kutu.addView(
                cizgi, LinearLayout.LayoutParams(-1, dp(1)).apply {
                    topMargin = dp(14)
                    bottomMargin = dp(12)
                }
            )

            ozellikler.forEach {
                kutu.addView(c.raporMetin("✓  $it", 14f))
            }

            val lp = if (genis)
                LinearLayout.LayoutParams(0, -2, 1f)
            else LinearLayout.LayoutParams(-1, -2)

            lp.setMargins(dp(4), dp(4), dp(4), dp(8))
            alan.addView(kutu, lp)
        }

        paket(
            "free", "Free", "Temel bakım",
            "₺0", "Ücretsiz üyelik", "BAŞLANGIÇ",
            listOf(
                "Cilt analizi",
                "İçerik analizi",
                "5 ürünlük koleksiyon"
            ),
            "Free ile devam et"
        )

        paket(
            "aylik", "Premium", "Aylık üyelik",
            "₺${para(ay)}", "30 günlük erişim", "ESNEK PLAN",
            listOf(
                "Cilt analizi",
                "İçerik analizi",
                "Sınırsız koleksiyon"
            ),
            "Aylık Premium"
        )

        paket(
            "yillik", "Avantajlı Premium", "Yıllık üyelik",
            "₺${para(yil)}", "365 gün · Tek ödeme",
            if (tasarruf > 0)
                "%${String.format(locale, "%.1f", tasarruf)} TASARRUF"
            else "YILLIK PLAN",
            listOf(
                "Tüm Premium özellikleri",
                "Sınırsız koleksiyon",
                "Aylık karşılığı ₺${para(yil?.div(12))}",
                "12 aylık paket ödemesine kıyasla avantaj"
            ),
            "Yıllık Premium"
        )

        return alan
    }
}
