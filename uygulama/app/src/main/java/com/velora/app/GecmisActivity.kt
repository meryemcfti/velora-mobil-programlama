package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class GecmisActivity : GuvenliActivity() {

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
            val id = kayit.optInt("id")

            val tarih = yerelTarih(
                kayit.optString("analiz_tarihi")
            )

            val baslik = if (cilt)
                "Cilt analizi" else "Kozmetik analizi"

            liste.addView(TextView(this).apply {
                text = "$baslik #$id\n$tarih"
                textSize = 18f
                setPadding(0, 24, 0, 8)
            })

            liste.addView(Button(this).apply {
                text = "Analiz detayları"

                setOnClickListener {
                    detayGoster(kayit, cilt)
                }
            })
        }
    }


    private fun yerelTarih(metin: String): String {
        if (metin.isBlank()) return "-"

        return try {
            val girdi = java.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss",
                java.util.Locale.US
            )

            girdi.timeZone =
                java.util.TimeZone.getTimeZone("UTC")

            girdi.isLenient = false

            val tarih = girdi.parse(metin.take(19))
                ?: return metin

            val cikti = java.text.SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                java.util.Locale.forLanguageTag("tr-TR")
            )

            cikti.timeZone =
                java.util.TimeZone.getDefault()

            cikti.format(tarih)

        } catch (e: Exception) {
            metin
        }
    }

    private fun detayGoster(
        kayit: JSONObject,
        cilt: Boolean
    ) {

        val metin = buildString {

            if (cilt) {
                appendLine("Model sürümü:")
                appendLine(kayit.optString("model_surumu"))
                appendLine()

                appendLine("Görüntü kalitesi:")
                appendLine(
                    kayit.optJSONObject("kalite")
                        ?.toString(2) ?: "-"
                )

                appendLine()
                appendLine("Cilt görünümü:")
                appendLine(
                    kayit.optJSONObject("gorunum")
                        ?.toString(2) ?: "-"
                )

            } else {

                appendLine("Analiz edilen içerikler:")
                appendLine(kayit.optString("icerik_metni"))
                appendLine()

                val sonuc =
                    kayit.optJSONObject("analiz_sonucu")

                appendLine("Kişisel filtre eşleşmeleri:")

                val eslesmeler =
                    sonuc?.optJSONArray("kisisel_eslesmeler")

                if (eslesmeler == null ||
                    eslesmeler.length() == 0
                ) {
                    appendLine("Eşleşme bulunmadı.")
                } else {
                    for (i in 0 until eslesmeler.length()) {
                        appendLine(eslesmeler.optString(i))
                    }
                }

                appendLine()
                appendLine("Değerlendirme:")
                appendLine(
                    sonuc?.optString("degerlendirme") ?: "-"
                )
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Analiz detayları")
            .setMessage(metin)
            .setPositiveButton("Kapat", null)
            .show()
    }
}
