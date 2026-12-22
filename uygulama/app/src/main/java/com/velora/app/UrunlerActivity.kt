package com.velora.app

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject

class UrunlerActivity : GuvenliActivity() {

    private lateinit var kartlar: LinearLayout
    private lateinit var durum: TextView
    private lateinit var kapasite: TextView
    private lateinit var progress: ProgressBar
    private var islemSuruyor = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urunler)

        veloraYenileme(
            { islemSuruyor },
            { urunleriYukle() }
        )

        findViewById<android.view.View>(R.id.btnUrunYenile)
            .visibility = android.view.View.GONE


        kartlar = findViewById(R.id.urunKartlari)
        durum = findViewById(R.id.txtUrunDurum)
        kapasite = findViewById(R.id.txtUrunKapasitesi)
        progress = findViewById(R.id.progressUrunler)

        findViewById<Button>(R.id.btnUrunEkle)
            .setOnClickListener {
                if (!islemSuruyor) urunEkleDialog()
            }

        findViewById<Button>(R.id.btnUrunYenile)
            .setOnClickListener { urunleriYukle() }

        findViewById<Button>(R.id.btnUrunGeri)
            .setOnClickListener { finish() }

        urunleriYukle()
    }

    private fun dp(deger: Int): Int =
        (deger * resources.displayMetrics.density).toInt()

    private fun metin(
        veri: JSONObject, anahtar: String
    ): String =
        if (veri.isNull(anahtar)) ""
        else veri.optString(anahtar)

    private fun islemYap(islem: () -> JSONObject) {
        if (islemSuruyor) return

        islemSuruyor = true
        progress.visibility = View.VISIBLE
        durum.text = "İşlem yapılıyor..."

        Thread {
            try {
                val sonuc = islem()

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        islemSuruyor = false
                        progress.visibility = View.GONE
                        urunleriGoster(sonuc)
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        islemSuruyor = false
                        progress.visibility = View.GONE
                        durum.text = if (e is VeloraHata)
                            e.message ?: "İşlem başarısız."
                        else
                            "Bağlantı veya işlem hatası."
                    }
                }
            }
        }.start()
    }

    private fun urunleriYukle() {
        islemYap { VeloraApi.urunleriGetir() }
    }

    private fun urunleriGoster(sonuc: JSONObject) {
        kartlar.removeAllViews()

        val toplam = sonuc.optInt("toplam")
        val premium = sonuc.optString("paket") == "premium"

        kapasite.text = if (premium)
            "Premium • $toplam ürün • Sınırsız kapasite"
        else
            "Free • $toplam / ${sonuc.optInt("limit", 5)} ürün"

        val urunler = sonuc.getJSONArray("urunler")

        durum.text = if (urunler.length() == 0)
            "Henüz koleksiyonunuzda ürün yok."
        else
            "$toplam ürün kayıtlı."

        for (i in 0 until urunler.length()) {
            urunKartiEkle(urunler.getJSONObject(i))
        }
    }

    private fun urunKartiEkle(urun: JSONObject) {
        val id = urun.getInt("id")
        val favori = urun.optBoolean("favori")

        val kart = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }

        val baslik = TextView(this).apply {
            text = (if (favori) "♥ " else "") +
                urun.optString("urun_adi")
            textSize = 21f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        kart.addView(baslik)

        val bilgiler = listOf(
            metin(urun, "marka"),
            metin(urun, "kategori"),
            metin(urun, "barkod")
        ).filter { it.isNotBlank() }

        kart.addView(TextView(this).apply {
            text = bilgiler.joinToString(" • ")
        })

        val not = metin(urun, "notlar")

        if (not.isNotBlank()) {
            kart.addView(TextView(this).apply {
                text = "Not: $not"
            })
        }

        kart.addView(veloraKartButonu(this).apply {
            text = "İçerikleri görüntüle"
            setOnClickListener {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this@UrunlerActivity)
                    .setTitle(urun.optString("urun_adi"))
                    .setMessage(
                        metin(urun, "icerikler").ifBlank {
                            "İçerik bilgisi bulunmuyor."
                        }
                    )
                    .setPositiveButton("Kapat", null)
                    .show()
            }
        })

        kart.addView(veloraKartButonu(this).apply {
            text = if (favori)
                "Favorilerden çıkar"
            else
                "Favorilere ekle"

            setOnClickListener {
                islemYap {
                    VeloraApi.urunGuncelle(
                        id,
                        JSONObject().put("favori", !favori)
                    )
                    VeloraApi.urunleriGetir()
                }
            }
        })

        kart.addView(veloraKartButonu(this).apply {
            text = "Notu düzenle"
            setOnClickListener {
                if (!islemSuruyor) notDuzenle(id, not)
            }
        })

        kart.addView(veloraKartButonu(this).apply {
            text = "Koleksiyondan sil"
                veloraTehlikeliEylem()
            setOnClickListener {
                if (!islemSuruyor) urunSilDialog(id)
            }
        })

        kartlar.addView(kart)

        kartlar.addView(View(this).apply {
            setBackgroundColor(0x40888888)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
            )
        })
    }

    private fun urunEkleDialog() {
        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        fun girdi(ipucu: String): EditText =
            EditText(this).apply {
                hint = ipucu
                alan.addView(this)
            }

        val ad = girdi("Ürün adı *")
        val marka = girdi("Marka")
        val kategori = girdi("Kategori")
        val barkod = girdi("Barkod (isteğe bağlı)")
        barkod.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        val icerik = girdi("İçerikler")
        val not = girdi("Kişisel not")

        val favori = CheckBox(this).apply {
            text = "Favorilerime ekle"
        }

        alan.addView(favori)

        val kaydirma = ScrollView(this).apply {
            addView(alan)
        }

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Yeni ürün")
            .setView(kaydirma)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val urunAdi = ad.text.toString().trim()

                    if (urunAdi.isBlank()) {
                        ad.error = "Ürün adı zorunludur."
                        return@setOnClickListener
                    }

                    val veri = JSONObject().apply {
                        put("urun_adi", urunAdi)
                        put("marka", marka.text.toString().trim())
                        put("kategori", kategori.text.toString().trim())
                        put("icerikler", icerik.text.toString().trim())
                        put("notlar", not.text.toString().trim())
                        put("favori", favori.isChecked)

                        val kod = barkod.text.toString().trim()
                        if (kod.isNotBlank()) put("barkod", kod)
                    }

                    dialog.dismiss()

                    islemYap {
                        VeloraApi.urunEkle(veri)
                        VeloraApi.urunleriGetir()
                    }
                }
        }

        dialog.show()
    }

    private fun notDuzenle(id: Int, eskiNot: String) {
        val girdi = EditText(this).apply {
            setText(eskiNot)
            hint = "Kişisel notunuz"
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Notu düzenle")
            .setView(girdi)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet") { _, _ ->
                val not = girdi.text.toString().trim()

                islemYap {
                    VeloraApi.urunGuncelle(
                        id,
                        JSONObject().put("notlar", not)
                    )
                    VeloraApi.urunleriGetir()
                }
            }
            .show()
    }

    private fun urunSilDialog(id: Int) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Ürünü sil")
            .setMessage("Ürün koleksiyonunuzdan kaldırılsın mı?")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Sil") { _, _ ->
                islemYap {
                    VeloraApi.urunSil(id)
                    VeloraApi.urunleriGetir()
                }
            }
            .show()
    }
}
