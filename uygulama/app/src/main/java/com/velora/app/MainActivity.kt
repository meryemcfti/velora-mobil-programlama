package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.util.Log
import android.widget.Toast

class MainActivity : GuvenliActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!OturumYoneticisi.oturumVarMi()) {
            startActivity(Intent(this, GirisActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnKoleksiyon)
            .setOnClickListener {
                startActivity(
                    Intent(this, KoleksiyonActivity::class.java)
                )
            }

        findViewById<TextView>(R.id.txtHosgeldin).text =
            "Hoş geldin, ${OturumYoneticisi.kullaniciAdi}!"

        findViewById<Button>(R.id.btnBakimAsistani).setOnClickListener {
            startActivity(Intent(this, BakimAsistaniActivity::class.java))
        }

        findViewById<Button>(R.id.btnRutinler).setOnClickListener {
            startActivity(Intent(this, RutinlerActivity::class.java))
        }

        findViewById<Button>(R.id.btnProfil).setOnClickListener {
            startActivity(Intent(this, ProfilActivity::class.java))
        }

        findViewById<Button>(R.id.btnCikis).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Çıkış yap")
                .setMessage("Oturumunuzu kapatmak istiyor musunuz?")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Çıkış yap") { _, _ ->
                    giriseDon()
                }
                .show()
        }

        Thread {
            try {
                val sonuc = VeloraApi.saglikKontrol()

                try {
                    HatirlatmaYoneticisi.senkronizeEt(applicationContext)
                } catch (e: Exception) {
                    Log.w("Velora", "Hatirlatma senkronizasyonu basarisiz")
                }


                runOnUiThread {
                    Toast.makeText(
                        this,
                        "API durumu: ${sonuc.optString("durum")}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {
                Log.e("Velora", "API baglanti hatasi", e)

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "API bağlantısı kurulamadı.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.btnCiltAnalizi).setOnClickListener {
            startActivity(Intent(this, CiltAnaliziActivity::class.java))
        }

        findViewById<Button>(R.id.btnIcerikAnalizi).setOnClickListener {
            startActivity(Intent(this, IcerikAnaliziActivity::class.java))
        }
    }



    private fun giriseDon() {
        OturumYoneticisi.oturumKapat()
        HatirlatmaYoneticisi.tumunuIptal(applicationContext)
        val intent = Intent(this, GirisActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
