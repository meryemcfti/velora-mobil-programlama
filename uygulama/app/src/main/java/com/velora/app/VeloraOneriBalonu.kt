package com.velora.app

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class VeloraOneriBalonu(
    private val ekran: MainActivity,
    private val sohbetAc: (String) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var balon: LinearLayout? = null
    private var kapatildi = false
    private var aktif = false
    private var sira = 0

    private val oneriler = listOf(
        "Günlük bakım rutinini birlikte oluşturalım mı?",
        "Bugün cildini analiz etmek ister misin?",
        "Kozmetik ürününün içeriğini birlikte inceleyelim mi?",
        "Bakım takvimini kontrol edelim mi?",
        "Koleksiyonuna yeni bir ürün ekleyelim mi?",
        "Cildindeki gelişimi birlikte inceleyelim mi?"
    )

    private fun dp(n: Int) =
        (n * ekran.resources.displayMetrics.density).toInt()

    private val zamanlayici = object : Runnable {
        override fun run() {
            if (!aktif || kapatildi ||
                ekran.isFinishing || ekran.isDestroyed ||
                !OturumYoneticisi.oturumVarMi()) return

            if (sira >= oneriler.size) {
                durdur()
                return
            }

            if (ekran.hasWindowFocus()) {
                goster()
            }

            handler.postDelayed(this, 5000)
        }
    }

    fun baslat() {
        durdur()
        if (kapatildi || sira >= oneriler.size) return
        aktif = true
        handler.postDelayed(zamanlayici, 2000)
    }

    fun durdur() {
        aktif = false
        handler.removeCallbacks(zamanlayici)
        balonuKaldir()
    }

    private fun balonuKaldir() {
        val mevcut = balon
        (mevcut?.parent as? FrameLayout)?.removeView(mevcut)
        balon = null
    }

    private fun goster() {
        balonuKaldir()

        val kok = ekran.findViewById<FrameLayout>(
            android.R.id.content
        )

        val insets = ViewCompat.getRootWindowInsets(kok)

        if (insets?.isVisible(
            WindowInsetsCompat.Type.ime()
        ) == true) return

        val bars = insets?.getInsets(
            WindowInsetsCompat.Type.systemBars()
        )

        val kutu = LinearLayout(ekran).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(9).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FAF8F3"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#DCE5D9"))
            }
            setPadding(dp(12), dp(6), dp(4), dp(6))
        }

        val mesaj = TextView(ekran).apply {
            text = oneriler[sira % oneriler.size]
            textSize = 13f
            setTextColor(Color.parseColor("#26382E"))
            setPadding(0, dp(6), 0, dp(6))
            setOnClickListener {
                durdur()
                sohbetAc(when (text.toString()) {
                    oneriler[0] -> "Bakım rutini oluşturmak istiyorum."
                    oneriler[1] -> "Cildimi analiz etmek istiyorum."
                    oneriler[2] -> "Ürünümün içeriğini incelemek istiyorum."
                    oneriler[3] -> "Bakım takvimimi görmek istiyorum."
                    oneriler[4] -> "Koleksiyonuma ürün eklemek istiyorum."
                    else -> "Cildimdeki değişimi görmek istiyorum."
                })
            }
        }

        sira++

        val kapat = TextView(ekran).apply {
            text = "×"
            textSize = 22f
            gravity = Gravity.CENTER
            contentDescription = "Önerileri kapat"
            setTextColor(Color.parseColor("#526D5B"))
            setOnClickListener {
                kapatildi = true
                durdur()
            }
        }

        kutu.addView(mesaj,
            LinearLayout.LayoutParams(0, -2, 1f))
        kutu.addView(kapat, dp(48), dp(48))

        val genislik =
            (ekran.resources.configuration.screenWidthDp - 112)
                .coerceIn(150, 260)

        val params = FrameLayout.LayoutParams(
            dp(genislik), -2,
            Gravity.BOTTOM or Gravity.END
        ).apply {
            bottomMargin = dp(110) + (bars?.bottom ?: 0)
            rightMargin = dp(90) + (bars?.right ?: 0)
        }

        kok.addView(kutu, params)
        balon = kutu

        kutu.alpha = 0f
        kutu.translationY = dp(8).toFloat()
        kutu.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(250)
            .start()
    }
}
