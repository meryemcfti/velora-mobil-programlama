package com.velora.app

import android.os.Bundle
import android.content.Intent
import android.widget.Button
import android.widget.TextView

class ProfilActivity : GuvenliActivity() {

    private var veloraYukleniyor = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_profil)

        veloraYenileme(
            { veloraYukleniyor },
            { profilYukle() }
        )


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

        findViewById<Button>(R.id.btnUygulamaRehberi)
            .setOnClickListener {
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("rehberi_ac", true)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                startActivity(intent)
                finish()
            }

        findViewById<Button>(R.id.btnCikis).setOnClickListener {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Çıkış yap")
                .setMessage("Oturumunuzu kapatmak istiyor musunuz?")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Çıkış yap") { _, _ ->
                    giriseDon()
                }
                .show()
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
        if (veloraYukleniyor) return

        val ad = findViewById<TextView>(R.id.txtProfilAd)
        val email = findViewById<TextView>(R.id.txtProfilEmail)
        val paket = findViewById<TextView>(R.id.txtProfilPaket)
        val durum = findViewById<TextView>(R.id.txtProfilDurum)

        durum.text = "Profil yükleniyor..."

        veloraYukleniyor = true
        Thread {
            try {
                val sonuc = VeloraApi.kullaniciBilgileri()

                runOnUiThread {
                    veloraYukleniyor = false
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
                    veloraYukleniyor = false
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
