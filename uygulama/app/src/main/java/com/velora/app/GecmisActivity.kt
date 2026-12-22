package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class GecmisActivity : GuvenliActivity() {

    private var veloraCiltSecili = true

    private lateinit var liste: LinearLayout
    private lateinit var durum: TextView
    private lateinit var ciltButon: Button
    private lateinit var kozmetikButon: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_gecmis)

        veloraYenileme(
            { !ciltButon.isEnabled },
            { gecmisiYukle(veloraCiltSecili) }
        )


        liste = findViewById(R.id.gecmisListesi)
        durum = findViewById(R.id.txtGecmisDurum)
        ciltButon = findViewById(R.id.btnGecmisCilt)
        kozmetikButon = findViewById(R.id.btnGecmisKozmetik)

        ciltButon.setOnClickListener {
            gecmisiYukle(true)
        }

        kozmetikButon.setOnClickListener {
            gecmisiYukle(false)
        }

        findViewById<Button>(R.id.btnGecmisGeri)
            .setOnClickListener { finish() }

        findViewById<Button>(R.id.btnCiltGelisimi)
            .setOnClickListener {
                startActivity(android.content.Intent(
                    this, CiltGelisimiActivity::class.java
                ))
            }

        gecmisiYukle(true)
    }

    private fun gecmisiYukle(cilt: Boolean) {
        if (!ciltButon.isEnabled) return
        veloraCiltSecili = cilt

        ciltButon.isEnabled = false
        kozmetikButon.isEnabled = false

        liste.removeAllViews()
        durum.text = "Analizler yükleniyor..."

        Thread {
            try {
                val sonuc = VeloraApi.analizGecmisiGetir(cilt)

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {

                        listeyiGoster(sonuc, cilt)
                        (ciltButon as? com.google.android.material.button.MaterialButton)?.apply {
                            if (cilt) veloraAnaEylem() else veloraIkincilEylem()
                        }
                        (kozmetikButon as? com.google.android.material.button.MaterialButton)?.apply {
                            if (!cilt) veloraAnaEylem() else veloraIkincilEylem()
                        }

                        val tur = if (cilt)
                            "Cilt" else "Kozmetik"

                        durum.text =
                            "$tur analizi: ${sonuc.length()} kayıt"

                        ciltButon.isEnabled = true
                        kozmetikButon.isEnabled = true
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {

                        if (!OturumYoneticisi.oturumVarMi()) {
                            finish()
                        } else {
                            durum.text = "Geçmiş yüklenemedi."
                            ciltButon.isEnabled = true
                            kozmetikButon.isEnabled = true
                        }
                    }
                }
            }
        }.start()
    }

    private fun listeyiGoster(
        veriler: JSONArray,
        cilt: Boolean
    ) {
        liste.removeAllViews()

        if (veriler.length() == 0) {
            liste.addView(TextView(this).apply {
                text = "Henüz kayıtlı analiziniz bulunmuyor."
                textSize = 16f
            })
            return
        }

        for (i in 0 until veriler.length()) {

            val kayit = veriler.getJSONObject(i)

            val tarih = raporTarih(raporKayitAn(kayit))

            val baslik = if (cilt)
                "Cilt analizi" else "Kozmetik analizi"

            val kart = android.widget.LinearLayout(this).apply { veloraKartDuzeni() }
            liste.addView(kart)
            raporBaslik(kart, baslik, 25f)
            kart.addView(raporMetin(tarih, 14f, muted = true))
            if (cilt) {
                val count = raporGorunum(kayit.optJSONObject("gorunum")).count { (_, ms) -> ms.any { it.second != "Ölçüm yok" } }
                kart.addView(raporMetin("$count / 7 bölge ölçüldü", 14f, true))
            } else {
                val o = kayit.optJSONObject("analiz_sonucu")
                if (o?.has("toplam_icerik") == true) kart.addView(raporMetin("${o.optInt("toplam_icerik")} içerik incelendi", 14f, true))
            }

            kart.addView(veloraKartButonu(this).apply {
                text = "Analiz detayları"

                setOnClickListener {
                    detayGoster(kayit, cilt)
                }
            })
        }
    }


    private fun detayGoster(kayit: JSONObject, cilt: Boolean) {
        raporDetay(kayit, cilt)
    }
}
