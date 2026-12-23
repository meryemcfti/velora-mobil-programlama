package com.velora.app

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

abstract class GuvenliActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var yonlendiriliyor = false

    private val oturumKontrolu = object : Runnable {
        override fun run() {
            if (oturumuDogrula()) {
                handler.postDelayed(this, 1000)
            }
        }
    }


    private var veloraAiIkonu: android.widget.ImageButton? = null

    internal fun rehberAiHedefi(): android.view.View? =
        veloraAiIkonu

    private fun veloraAiGoster() {
        if (this is VeloraSohbetActivity ||
            !OturumYoneticisi.oturumVarMi() ||
            isFinishing || isDestroyed) return

        val kok = findViewById<android.widget.FrameLayout>(
            android.R.id.content
        )

        if (veloraAiIkonu?.parent == kok) return

        fun dp(n: Int): Int =
            (n * resources.displayMetrics.density).toInt()

        val ikon = android.widget.ImageButton(this).apply {
            setImageResource(R.drawable.velora_ai_maske)
            setBackgroundResource(R.drawable.velora_v2_icon_disc)
            setPadding(dp(13), dp(13), dp(13), dp(13))
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            contentDescription = "Velora AI sohbetini aç"
            elevation = dp(10).toFloat()
            setOnClickListener {
                if (OturumYoneticisi.oturumVarMi()) {
                    if (this@GuvenliActivity is MainActivity) {
                        this@GuvenliActivity.miniSohbetAc()
                        return@setOnClickListener
                    }
                    startActivity(
                        Intent(
                            this@GuvenliActivity,
                            VeloraSohbetActivity::class.java
                        )
                    )
                }
            }
        }

        val params = android.widget.FrameLayout.LayoutParams(
            dp(64), dp(64),
            android.view.Gravity.BOTTOM or android.view.Gravity.END
        )

        kok.addView(ikon, params)
        veloraAiIkonu = ikon

        fun konumGuncelle() {
            val insets = androidx.core.view.ViewCompat
                .getRootWindowInsets(kok)

            val bars = insets?.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars()
            )

            val ime = insets?.isVisible(
                androidx.core.view.WindowInsetsCompat.Type.ime()
            ) == true

            ikon.visibility = if (ime)
                android.view.View.GONE
            else android.view.View.VISIBLE

            val lp = ikon.layoutParams
                as android.widget.FrameLayout.LayoutParams

            val alt = dp(
                if (this is MainActivity) 110 else 18
            ) + (bars?.bottom ?: 0)

            val sag = dp(18) + (bars?.right ?: 0)

            if (lp.bottomMargin != alt || lp.rightMargin != sag) {
                lp.bottomMargin = alt
                lp.rightMargin = sag
                ikon.layoutParams = lp
            }
        }

        kok.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            konumGuncelle()
        }

        ikon.post { konumGuncelle() }
    }

    override fun onResume() {
        super.onResume()

        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        handler.removeCallbacks(oturumKontrolu)
        oturumKontrolu.run()
        veloraAiGoster()
    }

    override fun onPause() {
        handler.removeCallbacks(oturumKontrolu)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacks(oturumKontrolu)
        super.onDestroy()
    }

    private fun oturumuDogrula(): Boolean {
        if (isFinishing || isDestroyed || yonlendiriliyor) {
            return false
        }

        if (OturumYoneticisi.oturumVarMi()) {
            return true
        }

        yonlendiriliyor = true

        Toast.makeText(
            this,
            "Lütfen tekrar giriş yapın.",
            Toast.LENGTH_SHORT
        ).show()

        val intent = Intent(this, GirisActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()

        return false
    }
}
