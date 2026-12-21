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

    override fun onResume() {
        super.onResume()

        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        handler.removeCallbacks(oturumKontrolu)
        oturumKontrolu.run()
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
