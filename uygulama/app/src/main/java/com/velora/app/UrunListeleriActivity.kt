package com.velora.app

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class UrunListeleriActivity : GuvenliActivity() {

    private lateinit var kartlar: LinearLayout
    private lateinit var durum: TextView
    private lateinit var progress: ProgressBar
    private var islemSuruyor = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_urun_listeleri)

        veloraYenileme(
            { islemSuruyor },
            { listeleriYukle() }
        )

        findViewById<android.view.View>(R.id.btnListeYenile)
            .visibility = android.view.View.GONE


        kartlar = findViewById(R.id.listeKartlari)
        durum = findViewById(R.id.txtListeDurum)
        progress = findViewById(R.id.progressListeler)

        findViewById<Button>(R.id.btnListeOlustur)
            .setOnClickListener {
                if (!islemSuruyor) listeDialog()
            }

        findViewById<Button>(R.id.btnListeYenile)
            .setOnClickListener { listeleriYukle() }

        findViewById<Button>(R.id.btnListeGeri)
            .setOnClickListener { finish() }

        listeleriYukle()
    }

    private fun dp(deger: Int): Int =
        (deger * resources.displayMetrics.density).toInt()

    private fun metin(
        veri: JSONObject, anahtar: String
    ): String =
        if (veri.isNull(anahtar)) ""
        else veri.optString(anahtar)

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
                        durum.text = ""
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

    private fun listeleriYukle() {
        islemYap(
            { VeloraApi.listeleriGetir() },
            { listeleriGoster(it) }
        )
    }

    private fun listeDegistir(islem: () -> JSONObject) {
        islemYap(
            {
                islem()
                VeloraApi.listeleriGetir()
            },
            { listeleriGoster(it) }
        )
    }

    private fun listeleriGoster(listeler: JSONArray) {
        kartlar.removeAllViews()

        durum.text = if (listeler.length() == 0)
            "Henüz listeniz bulunmuyor."
        else
            "${listeler.length()} listeniz var."

        for (i in 0 until listeler.length()) {
            listeKartiEkle(listeler.getJSONObject(i))
        }
    }

    private fun butonEkle(
        alan: LinearLayout,
        baslik: String,
        tikla: () -> Unit
    ) {
        alan.addView(veloraKartButonu(this).apply {
            text = baslik
            setOnClickListener {
                if (!islemSuruyor) tikla()
            }
        })
    }

    private fun listeKartiEkle(liste: JSONObject) {
        val id = liste.getInt("id")

        val kart = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }

        kart.addView(TextView(this).apply {
            text = liste.optString("liste_adi")
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })

        val aciklama = metin(liste, "aciklama")

        if (aciklama.isNotBlank()) {
            kart.addView(TextView(this).apply {
                text = aciklama
            })
        }

        val aktif = liste.optBoolean("paylasim_aktif")

        kart.addView(TextView(this).apply {
            text = "${liste.optInt("urun_sayisi")} ürün • " +
                if (aktif) "Paylaşım açık" else "Özel liste"
        })

        val urunler = liste.getJSONArray("urunler")

        for (i in 0 until urunler.length()) {
            val urun = urunler.getJSONObject(i)
            val urunId = urun.getInt("urun_id")

            kart.addView(TextView(this).apply {
                text = "• " + urun.optString("urun_adi")
                textSize = 17f
                setPadding(0, dp(8), 0, 0)
            })

            butonEkle(kart, "Listeden çıkar") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("Ürünü listeden çıkar")
                    .setMessage(
                        "Ürün kendi koleksiyonunuzda kalacaktır."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Çıkar") { _, _ ->
                        listeDegistir {
                            VeloraApi.listedenUrunSil(id, urunId)
                        }
                    }
                    .show()
            }
        }

        butonEkle(kart, "Koleksiyonumdan ürün ekle") {
            urunSec(liste)
        }


        if (aktif) {
            butonEkle(kart, "QR kodunu göster ve paylaş") {
                islemYap(
                    { VeloraApi.listeGetir(id) },
                    { guncel ->
                        if (guncel.optBoolean("paylasim_aktif")) {
                            qrGoster(guncel)
                        } else {
                            listeleriYukle()
                        }
                    }
                )
            }

            butonEkle(kart, "Paylaşımı kapat") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("Paylaşımı kapat")
                    .setMessage(
                        "Daha önce gönderdiğiniz QR kodları " +
                        "geçersiz olacaktır."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Kapat") { _, _ ->
                        listeDegistir {
                            VeloraApi.listePaylasiminiKapat(id)
                        }
                    }
                    .show()
            }

        } else {
            butonEkle(kart, "QR ile paylaşımı aç") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("Listeyi paylaş")
                    .setMessage(
                        "QR koduna sahip Velora kullanıcıları " +
                        "listenizi görüntüleyebilir ve ürünleri " +
                        "kendi koleksiyonlarına ekleyebilir."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Paylaş") { _, _ ->
                        islemYap(
                            {
                                val paylasilan =
                                    VeloraApi.listePaylas(id)
                                val listeler =
                                    VeloraApi.listeleriGetir()
                                Pair(paylasilan, listeler)
                            },
                            { sonuc ->
                                listeleriGoster(sonuc.second)
                                qrGoster(sonuc.first)
                            }
                        )
                    }
                    .show()
            }
        }

        butonEkle(kart, "Listeyi düzenle") {
            listeDialog(liste)
        }

        butonEkle(kart, "Listeyi sil") {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Listeyi sil")
                .setMessage(
                    "Liste ve paylaşım bağlantısı silinecek. " +
                    "Koleksiyonunuzdaki ürünler korunacak."
                )
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Sil") { _, _ ->
                    listeDegistir { VeloraApi.listeSil(id) }
                }
                .show()
        }

        kartlar.addView(kart)

        kartlar.addView(View(this).apply {
            setBackgroundColor(0x40888888)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
            )
        })
    }

    private fun listeDialog(liste: JSONObject? = null) {
        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        val ad = EditText(this).apply {
            hint = "Liste adı"
            setText(liste?.optString("liste_adi") ?: "")
        }

        val aciklama = EditText(this).apply {
            hint = "Liste açıklaması"
            setText(
                if (liste == null) ""
                else metin(liste, "aciklama")
            )
        }

        alan.addView(ad)
        alan.addView(aciklama)

        alan.addView(TextView(this).apply {
            text = "Liste adı ve açıklaması, paylaşım açıldığında " +
                "QR koduna sahip Velora kullanıcıları tarafından görülebilir."
        })

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(
                if (liste == null) "Yeni liste"
                else "Listeyi düzenle"
            )
            .setView(alan)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val listeAdi = ad.text.toString().trim()

                    if (listeAdi.isBlank() || listeAdi.length > 150) {
                        ad.error = "1–150 karakter arasında olmalıdır."
                        return@setOnClickListener
                    }

                    val aciklamaMetni = aciklama.text.toString().trim()

                    if (aciklamaMetni.length > 1000) {
                        aciklama.error = "En fazla 1000 karakter."
                        return@setOnClickListener
                    }

                    val veri = JSONObject().apply {
                        put("liste_adi", listeAdi)
                        put("aciklama", aciklamaMetni)
                    }

                    dialog.dismiss()

                    listeDegistir {
                        if (liste == null)
                            VeloraApi.listeOlustur(veri)
                        else
                            VeloraApi.listeGuncelle(
                                liste.getInt("id"), veri
                            )
                    }
                }
        }

        dialog.show()
    }

    private fun urunSec(liste: JSONObject) {
        val listeId = liste.getInt("id")
        val mevcut = liste.getJSONArray("urunler")

        val mevcutIdler = (0 until mevcut.length()).map {
            mevcut.getJSONObject(it).getInt("urun_id")
        }.toSet()

        islemYap(
            { VeloraApi.urunleriGetir() },
            { sonuc ->
                val dizi = sonuc.getJSONArray("urunler")

                val adaylar = (0 until dizi.length())
                    .map { dizi.getJSONObject(it) }
                    .filter {
                        it.getInt("urun_id") !in mevcutIdler
                    }

                if (adaylar.isEmpty()) {
                    durum.text = "Eklenebilecek başka ürün bulunmuyor."
                } else {
                    val adlar = adaylar.map {
                        (if (it.optBoolean("favori")) "♥ " else "") +
                            it.optString("urun_adi")
                    }.toTypedArray()


                    val secimler = BooleanArray(adaylar.size)

                    val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle("Listeye ürün ekle")
                        .setMultiChoiceItems(adlar, secimler) { pencere, sira, secili ->
                            secimler[sira] = secili
                            val adet = secimler.count { it }
                            val buton = (pencere as AlertDialog)
                                .getButton(AlertDialog.BUTTON_POSITIVE)
                            buton.text = "$adet ürün ekle"
                            buton.isEnabled = adet in 1..100
                        }
                        .setNegativeButton("Vazgeç", null)
                        .setPositiveButton("0 ürün ekle") { _, _ ->
                            val idler = adaylar.indices
                                .filter { secimler[it] }
                                .map { adaylar[it].getInt("urun_id") }

                            listeDegistir {
                                VeloraApi.listeyeTopluUrunEkle(listeId, idler)
                            }
                        }
                        .create()

                    dialog.setOnShowListener {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .isEnabled = false
                    }

                    dialog.show()
                }
            }
        )
    }

    private fun qrGoster(liste: JSONObject) {
        val qr = metin(liste, "qr_verisi")

        if (qr.isBlank()) {
            durum.text = "Paylaşım kodu bulunamadı."
            return
        }

        try {
            val bitmap = VeloraQr.olustur(qr)

            val alan = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(12), dp(20), dp(12))
            }

            alan.addView(ImageView(this).apply {
                setImageBitmap(bitmap)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(280)
                )
                contentDescription = "Velora liste paylaşım QR kodu"
            })

            alan.addView(TextView(this).apply {
                text = "Bu QR kodunu arkadaşlarınla paylaşabilirsin. " +
                    "Paylaşımı kapatarak kodu geçersiz kılabilirsin."
            })

            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(liste.optString("liste_adi"))
                .setView(alan)
                .setNegativeButton("Kapat", null)
                .setPositiveButton("Görseli paylaş") { _, _ ->
                    try {
                        VeloraQr.paylas(this, bitmap)
                    } catch (e: Exception) {
                        durum.text = "QR görseli paylaşılamadı."
                    }
                }
                .show()

        } catch (e: Exception) {
            durum.text = "QR kodu oluşturulamadı."
        }
    }

}
