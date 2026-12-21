package com.velora.app

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat

class AcilisActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var gecildi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_acilis)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.acilisKok)) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
        findViewById<Button>(R.id.btnAcilisGec).setOnClickListener { devamEt() }
    }

    override fun onResume() {
        super.onResume()
        if (gecildi) return
        val animasyon = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
        metin("Cildini tanı.", "Bakımına bilinçli bir başlangıç yap.")
        if (animasyon) {
            handler.postDelayed({ metin("İçeriği keşfet.", "Kullandığın ürünleri daha yakından tanı.") }, 1100L)
            handler.postDelayed({ metin("Kendine zaman ayır.", "Bakımın, senin ritminle ilerlesin.") }, 2200L)
        }
        handler.postDelayed({ devamEt() }, if (animasyon) 3400L else 400L)
    }

    override fun onPause() {
        handler.removeCallbacksAndMessages(null)
        super.onPause()
    }

    private fun metin(baslik: String, alt: String) {
        if (gecildi || isFinishing || isDestroyed) return
        findViewById<TextView>(R.id.txtAcilisBaslik).apply { text = baslik; editorial(baslik.substringAfterLast(" ")) }
        findViewById<TextView>(R.id.txtAcilisAlt).text = alt
    }

    private fun devamEt() {
        if (gecildi || isFinishing || isDestroyed) return
        gecildi = true
        handler.removeCallbacksAndMessages(null)
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }
}
