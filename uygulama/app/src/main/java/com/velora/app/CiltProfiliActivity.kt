package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class CiltProfiliActivity : AppCompatActivity() {

    private val ciltTipleri = listOf(
        "Bilinmiyor", "Normal", "Kuru", "Yağlı", "Karma"
    )

    private val hassasiyetler = listOf(
        "Bilinmiyor", "Düşük", "Orta", "Yüksek"
    )

    private val hedefler = listOf(
        "Nemlendirme",
        "Akne görünümü",
        "Leke görünümü",
        "Gözenek görünümü",
        "Yağ dengesi",
        "İnce çizgi görünümü"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_cilt_profili)

        val tip = findViewById<Spinner>(R.id.spnCiltTipi)
        val hassasiyet = findViewById<Spinner>(R.id.spnHassasiyet)
        val alan = findViewById<LinearLayout>(R.id.hedefAlani)
        val notlar = findViewById<EditText>(R.id.edtCiltNotlari)
        val kaydet = findViewById<Button>(R.id.btnCiltProfilKaydet)
        val durum = findViewById<TextView>(R.id.txtCiltProfilDurum)

        tip.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            ciltTipleri
        )

        hassasiyet.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            hassasiyetler
        )

        val kutular = hedefler.map { hedef ->
            CheckBox(this).apply {
                text = hedef
                alan.addView(this)
            }
        }

        fun formAktif(aktif: Boolean) {
            tip.isEnabled = aktif
            hassasiyet.isEnabled = aktif
            notlar.isEnabled = aktif
            kaydet.isEnabled = aktif
            kutular.forEach { it.isEnabled = aktif }
        }

        findViewById<Button>(R.id.btnCiltProfilGeri)
            .setOnClickListener { finish() }

        formAktif(false)
        durum.text = "Cilt profili yükleniyor..."

        Thread {
            try {
                val sonuc = VeloraApi.ciltProfiliGetir()

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {

                        tip.setSelection(
                            ciltTipleri.indexOf(
                                sonuc.optString("cilt_tipi")
                            ).coerceAtLeast(0)
                        )

                        hassasiyet.setSelection(
                            hassasiyetler.indexOf(
                                sonuc.optString("hassasiyet")
                            ).coerceAtLeast(0)
                        )

                        notlar.setText(
                            if (sonuc.isNull("notlar")) ""
                            else sonuc.optString("notlar")
                        )

                        val dizi = sonuc.optJSONArray("cilt_hedefleri")
                        val secili = mutableSetOf<String>()

                        if (dizi != null) {
                            for (i in 0 until dizi.length()) {
                                secili.add(dizi.optString(i))
                            }
                        }

                        kutular.forEach {
                            it.isChecked = it.text.toString() in secili
                        }

                        durum.text = ""
                        formAktif(true)
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        if (!OturumYoneticisi.oturumVarMi()) {
                            finish()
                        } else {
                            durum.text =
                                "Profil yüklenemedi. Geri dönüp tekrar deneyiniz."
                        }
                    }
                }
            }
        }.start()

        kaydet.setOnClickListener {

            val seciliTip = tip.selectedItem.toString()
            val seciliHassasiyet = hassasiyet.selectedItem.toString()

            val seciliHedefler = kutular
                .filter { it.isChecked }
                .map { it.text.toString() }

            val notMetni = notlar.text.toString()

            formAktif(false)
            durum.text = "Kaydediliyor..."

            Thread {
                try {
                    VeloraApi.ciltProfiliKaydet(
                        seciliTip,
                        seciliHassasiyet,
                        seciliHedefler,
                        notMetni
                    )

                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            durum.text = "Cilt profiliniz kaydedildi."
                            formAktif(true)
                        }
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            if (!OturumYoneticisi.oturumVarMi()) {
                                finish()
                            } else {
                                durum.text = "Kaydedilemedi. Tekrar deneyiniz."
                                formAktif(true)
                            }
                        }
                    }
                }
            }.start()
        }
    }
}
