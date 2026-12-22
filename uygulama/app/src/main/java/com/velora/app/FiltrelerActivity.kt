package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray

class FiltrelerActivity : GuvenliActivity() {

    private lateinit var liste: LinearLayout
    private lateinit var durum: TextView
    private lateinit var ekle: Button
    private lateinit var icerik: EditText
    private lateinit var aciklama: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_filtreler)

        veloraYenileme(
            { !ekle.isEnabled },
            { islemYap("") }
        )


        liste = findViewById(R.id.filtreListesi)
        durum = findViewById(R.id.txtFiltreDurum)
        ekle = findViewById(R.id.btnFiltreEkle)
        icerik = findViewById(R.id.edtFiltreIcerik)
        aciklama = findViewById(R.id.edtFiltreAciklama)

        findViewById<Button>(R.id.btnFiltreGeri)
            .setOnClickListener { finish() }

        ekle.setOnClickListener {
            val ad = icerik.text.toString().trim()
            val not = aciklama.text.toString().trim()

            if (ad.isBlank()) {
                icerik.error = "İçerik adı giriniz."
                return@setOnClickListener
            }

            islemYap("Filtre eklendi.", true) {
                VeloraApi.filtreEkle(ad, not)
            }
        }

        islemYap("")
    }

    private fun islemYap(
        mesaj: String,
        temizle: Boolean = false,
        islem: () -> Unit = {}
    ) {
        if (!ekle.isEnabled) return
        ekle.isEnabled = false
        icerik.isEnabled = false
        aciklama.isEnabled = false
        liste.removeAllViews()
        durum.text = "Yükleniyor..."

        Thread {
            var hata: String? = null
            var veriler: JSONArray? = null

            try {
                islem()
            } catch (e: Exception) {
                hata = if (e is VeloraHata && e.kod == 409) {
                    "Bu içerik zaten kayıtlı."
                } else {
                    "İşlem tamamlanamadı."
                }
            }

            try {
                veriler = VeloraApi.filtreleriGetir()
            } catch (e: Exception) {
                hata = "Filtreler yüklenemedi."
            }

            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    if (!OturumYoneticisi.oturumVarMi()) {
                        finish()
                    } else {
                        veriler?.let { listeyiGoster(it) }

                        durum.text = hata ?: mesaj

                        if (temizle && hata == null) {
                            icerik.text.clear()
                            aciklama.text.clear()
                        }

                        ekle.isEnabled = true
                        icerik.isEnabled = true
                        aciklama.isEnabled = true
                    }
                }
            }
        }.start()
    }

    private fun listeyiGoster(veriler: JSONArray) {
        liste.removeAllViews()

        if (veriler.length() == 0) {
            liste.addView(TextView(this).apply {
                text = "Henüz kayıtlı filtreniz yok."
            })
        }

        for (i in 0 until veriler.length()) {
            val filtre = veriler.getJSONObject(i)
            val id = filtre.getInt("id")
            val ad = filtre.optString("icerik_adi")

            val not = if (filtre.isNull("aciklama")) ""
                else filtre.optString("aciklama")

            val kart = android.widget.LinearLayout(this).apply { veloraKartDuzeni() }
            liste.addView(kart)
            kart.addView(TextView(this).apply {
                text = if (not.isBlank()) ad else "$ad\n$not"
                textSize = 20f
                veloraBaslik()
                setPadding(0, 0, 0, 8)
            })

            kart.addView(veloraKartButonu(this).apply {
                text = "Sil"
                veloraTehlikeliEylem()

                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@FiltrelerActivity)
                        .setTitle("Filtreyi sil")
                        .setMessage("$ad kaldırılsın mı?")
                        .setNegativeButton("Vazgeç", null)
                        .setPositiveButton("Sil") { _, _ ->
                            islemYap("Filtre silindi.") {
                                VeloraApi.filtreSil(id)
                            }
                        }
                        .show()
                }
            })
        }
    }
}
