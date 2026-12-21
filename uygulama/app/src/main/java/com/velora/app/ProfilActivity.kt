package com.velora.app

import android.os.Bundle
import android.content.Intent
import android.widget.Button
import android.widget.TextView

class ProfilActivity : GuvenliActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_profil)

        findViewById<Button>(R.id.btnAnalizGecmisi)
            .setOnClickListener {
                startActivity(Intent(this, GecmisActivity::class.java))
            }

        findViewById<Button>(R.id.btnKisiselFiltreler)
            .setOnClickListener {
                startActivity(Intent(this, FiltrelerActivity::class.java))
            }

        findViewById<Button>(R.id.btnCiltProfil)
            .setOnClickListener {
                startActivity(Intent(this, CiltProfiliActivity::class.java))
            }

        findViewById<Button>(R.id.btnUyelikYonet)
            .setOnClickListener {
                startActivity(Intent(this, UyelikActivity::class.java))
            }

        findViewById<Button>(R.id.btnProfilGeri)
            .setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()

        if (!isFinishing && OturumYoneticisi.oturumVarMi()) {
            profilYukle()
        }
    }

    private fun profilYukle() {
        val ad = findViewById<TextView>(R.id.txtProfilAd)
        val email = findViewById<TextView>(R.id.txtProfilEmail)
        val paket = findViewById<TextView>(R.id.txtProfilPaket)
        val durum = findViewById<TextView>(R.id.txtProfilDurum)

        durum.text = "Profil yükleniyor..."

        Thread {
            try {
                val sonuc = VeloraApi.kullaniciBilgileri()

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        ad.text = sonuc.optString("ad")
                        email.text = sonuc.optString("email")

                        paket.text =
                            if (sonuc.optString("paket") == "premium")
                                "Premium üyelik"
                            else "Free üyelik"

                        durum.text = ""
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        if (!OturumYoneticisi.oturumVarMi()) {
                            finish()
                        } else {
                            durum.text = "Profil bilgileri alınamadı."
                        }
                    }
                }
            }
        }.start()
    }
}
