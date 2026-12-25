package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class GecmisActivity : GuvenliActivity() {

    private var veloraCiltSecili = true
    private var sonVeriler: JSONArray? = null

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

    override fun onResume() {
        super.onResume()
        if (::ciltButon.isInitialized && ciltButon.isEnabled &&
            OturumYoneticisi.oturumVarMi()) {
            sonVeriler?.let { listeyiGoster(it, veloraCiltSecili) }
        }
    }

    private fun gecmisiYukle(cilt: Boolean) {
        if (!ciltButon.isEnabled) return
        veloraCiltSecili = cilt
        sonVeriler = null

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

        sonVeriler = veriler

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
            val isimGorunumu = raporBaslik(
                kart, analizAdi(kayit, cilt), 25f
            )
            kart.addView(raporMetin(tarih, 14f, muted = true))

            kart.addView(veloraKartButonu(this).apply {
                text = "✎ Adı düzenle"
                setOnClickListener {
                    analizAdiniDuzenle(kayit, cilt) {
                        isimGorunumu.text = analizAdi(kayit, cilt)
                    }
                }
            })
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



    private fun analizAnahtari(kayit: JSONObject, cilt: Boolean): String {
        val kullanici = OturumYoneticisi.kullaniciId
        val id = kayit.optInt("id")
        return if (cilt) "${kullanici}_${id}"
        else "${kullanici}_kozmetik_${id}"
    }

    private fun analizAdi(kayit: JSONObject, cilt: Boolean): String {
        val varsayilan = if (cilt) "Analiz" else "Kozmetik analizi"
        return getSharedPreferences(
            "velora_analiz_adlari", MODE_PRIVATE
        ).getString(analizAnahtari(kayit, cilt), null)
            ?.takeIf { it.isNotBlank() }
            ?: "$varsayilan #${kayit.optInt("id")}"
    }

    private fun analizAdiniDuzenle(
        kayit: JSONObject, cilt: Boolean, guncelle: () -> Unit
    ) {
        val kullanici = OturumYoneticisi.kullaniciId
        if (kullanici <= 0 || kayit.optInt("id") <= 0) return

        val anahtar = analizAnahtari(kayit, cilt)
        val tercihler = getSharedPreferences(
            "velora_analiz_adlari", MODE_PRIVATE
        )

        val giris = EditText(this).apply {
            hint = "Analizine bir isim ver"
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(40))
            setText(analizAdi(kayit, cilt))
            selectAll()
        }

        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (24 * resources.displayMetrics.density).toInt()
            setPadding(p, p / 2, p, 0)
            addView(giris)
        }

        fun kaydet(ad: String) {
            if (isFinishing || isDestroyed ||
                kullanici != OturumYoneticisi.kullaniciId ||
                !OturumYoneticisi.oturumVarMi()) return

            val editor = tercihler.edit()
            if (ad.isBlank()) editor.remove(anahtar)
            else editor.putString(anahtar, ad.trim())
            editor.apply()
            guncelle()
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Analiz adını düzenle")
            .setView(alan)
            .setPositiveButton("Kaydet") { _, _ ->
                kaydet(giris.text.toString())
            }
            .setNeutralButton("Varsayılana dön") { _, _ ->
                kaydet("")
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun detayGoster(kayit: JSONObject, cilt: Boolean) {
        raporDetay(kayit, cilt)
    }
}
