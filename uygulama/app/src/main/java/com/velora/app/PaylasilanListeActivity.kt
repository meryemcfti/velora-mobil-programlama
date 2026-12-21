package com.velora.app

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import org.json.JSONObject

class PaylasilanListeActivity : GuvenliActivity() {

    private lateinit var kartlar: LinearLayout
    private lateinit var durum: TextView
    private lateinit var progress: ProgressBar

    private var islemSuruyor = false
    private var aktifQr: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_paylasilan_liste)

        kartlar = findViewById(R.id.paylasilanListeKartlari)
        durum = findViewById(R.id.txtPaylasilanDurum)
        progress = findViewById(R.id.progressPaylasilanListe)

        findViewById<Button>(R.id.btnListeQrOkut)
            .setOnClickListener {
                if (!islemSuruyor) qrOkut()
            }

        findViewById<Button>(R.id.btnPaylasilanGeri)
            .setOnClickListener { finish() }

        durum.text = "Arkadaşının Velora liste QR kodunu okut."
    }

    private fun qrOkut() {
        val secenekler = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()

        val okuyucu = GmsBarcodeScanning.getClient(
            this, secenekler
        )

        okuyucu.startScan()
            .addOnSuccessListener { barkod ->
                if (!isFinishing && !isDestroyed) {
                    val qr = barkod.rawValue.orEmpty()

                    if (Regex("velora://liste/[A-Za-z0-9_-]{43}")
                            .matches(qr)
                    ) {
                        listeYukle(qr)
                    } else {
                        durum.text = "Bu bir Velora liste QR kodu değil."
                    }
                }
            }
            .addOnCanceledListener {
                durum.text = "QR okuma iptal edildi."
            }
            .addOnFailureListener {
                durum.text = "QR okuyucu başlatılamadı."
            }
    }

    private fun <T> islemYap(
        islem: () -> T,
        tamamlandi: (T) -> Unit
    ) {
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
                        tamamlandi(sonuc)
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

    private fun listeYukle(qr: String) {
        aktifQr = null
        kartlar.removeAllViews()

        islemYap(
            {
                val liste = VeloraApi.paylasilanListeyiGetir(qr)
                val koleksiyon = VeloraApi.urunleriGetir()
                Pair(liste, koleksiyon)
            },
            { sonuc ->
                aktifQr = qr
                listeGoster(sonuc.first, sonuc.second)
            }
        )
    }

    private fun listeGoster(
        liste: JSONObject,
        koleksiyon: JSONObject
    ) {
        kartlar.removeAllViews()

        durum.text = "${liste.optInt("urun_sayisi")} ürün paylaşıldı."

        kartlar.addView(TextView(this).apply {
            text = liste.optString("liste_adi")
            textSize = 25f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })

        if (!liste.isNull("aciklama")) {
            kartlar.addView(TextView(this).apply {
                text = liste.optString("aciklama")
            })
        }

        val kendiUrunleri = koleksiyon.getJSONArray("urunler")

        val kayitliIdler = (0 until kendiUrunleri.length())
            .map {
                kendiUrunleri.getJSONObject(it).getInt("urun_id")
            }.toSet()

        val urunler = liste.getJSONArray("urunler")

        for (i in 0 until urunler.length()) {
            val urun = urunler.getJSONObject(i)
            val id = urun.getInt("urun_id")

            kartlar.addView(TextView(this).apply {
                text = urun.optString("urun_adi")
                textSize = 20f
                setPadding(0, 24, 0, 8)
            })

            if (!urun.isNull("marka")) {
                kartlar.addView(TextView(this).apply {
                    text = urun.optString("marka")
                })
            }

            kartlar.addView(veloraKartButonu(this).apply {
                text = "İçerikleri görüntüle"

                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@PaylasilanListeActivity)
                        .setTitle(urun.optString("urun_adi"))
                        .setMessage(
                            if (urun.isNull("icerikler"))
                                "İçerik bilgisi bulunmuyor."
                            else
                                urun.optString("icerikler")
                        )
                        .setPositiveButton("Kapat", null)
                        .show()
                }
            })

            kartlar.addView(veloraKartButonu(this).apply {
                val kayitli = id in kayitliIdler

                text = if (kayitli)
                    "Koleksiyonunda mevcut"
                else
                    "Koleksiyonuma ekle"

                isEnabled = !kayitli

                setOnClickListener {
                    if (!islemSuruyor) urunuKaydet(id)
                }
            })
        }
    }

    private fun urunuKaydet(urunId: Int) {
        val qr = aktifQr ?: return

        islemYap(
            { VeloraApi.paylasilanUrunuKaydet(qr, urunId) },
            {
                Toast.makeText(
                    this,
                    "Ürün koleksiyonuna eklendi.",
                    Toast.LENGTH_SHORT
                ).show()

                listeYukle(qr)
            }
        )
    }
}
