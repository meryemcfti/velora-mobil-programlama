package com.velora.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject

class UyelikActivity : GuvenliActivity() {

    private var ilkPlan: String? = null
    private var premiumAktif = false
    private var aylikTutar = ""
    private var yillikTutar = ""
    private var hazir = false
    private var yukleniyor = false

    private lateinit var paket: TextView
    private lateinit var detay: TextView
    private lateinit var demoBilgi: TextView
    private lateinit var durum: TextView
    private lateinit var progress: ProgressBar
    private lateinit var btnOdeme: Button
    private lateinit var btnIptal: Button
    private lateinit var btnYenile: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!OturumYoneticisi.oturumVarMi()) {
            finish()
            return
        }

        setContentView(R.layout.activity_uyelik)
        ilkPlan = intent.getStringExtra("premium_plan")

        veloraYenileme(
            { yukleniyor },
            { uyelikYukle() }
        )

        findViewById<android.view.View>(R.id.btnUyelikYenile)
            .visibility = android.view.View.GONE


        paket = findViewById(R.id.txtUyelikPaket)
        detay = findViewById(R.id.txtUyelikDetay)
        demoBilgi = findViewById(R.id.txtDemoBilgi)
        durum = findViewById(R.id.txtUyelikDurum)
        progress = findViewById(R.id.progressUyelik)

        btnOdeme = findViewById(R.id.btnDemoOdeme)
        btnIptal = findViewById(R.id.btnUyelikIptal)
        btnYenile = findViewById(R.id.btnUyelikYenile)

        btnOdeme.setOnClickListener { odemeSecenekleri() }
        btnIptal.setOnClickListener { iptalOnayi() }
        btnYenile.setOnClickListener { uyelikYukle() }

        findViewById<Button>(R.id.btnUyelikGeri)
            .setOnClickListener { finish() }

        uyelikYukle()
    }

    private fun butonlariGuncelle() {
        btnOdeme.visibility = View.GONE

        btnIptal.visibility =
            if (premiumAktif) View.VISIBLE else View.GONE

        btnOdeme.isEnabled = hazir && !yukleniyor
        btnIptal.isEnabled = hazir && !yukleniyor
        btnYenile.isEnabled = !yukleniyor

        progress.visibility =
            if (yukleniyor) View.VISIBLE else View.GONE
    }

    private fun goster(veri: JSONObject) {
        premiumAktif = veri.optBoolean("premium_aktif")

        paket.text =
            if (premiumAktif) "Premium üyelik"
            else "Free üyelik"

        val toplam = veri.optInt("urun_sayisi")

        detay.text = if (premiumAktif) {
            val tarih = veri.optString("bitis_tarihi")
                .substringBefore("T")

            "Koleksiyon: $toplam ürün\n" +
            "Ürün sınırı: Sınırsız\n" +
            "Üyelik bitiş tarihi: $tarih"
        } else {
            val limit = veri.optInt("urun_limiti")
            val kalan = veri.optInt("urun_kalan")

            "Koleksiyon: $toplam / $limit ürün\n" +
            "Eklenebilecek ürün: $kalan"
        }

        val paketler = veri.optJSONObject("premium_paketler")
        aylikTutar = paketler?.optJSONObject("aylik")
            ?.optString("tutar").orEmpty().replace('.', ',')
        yillikTutar = paketler?.optJSONObject("yillik")
            ?.optString("tutar").orEmpty().replace('.', ',')


        val kartAlani = findViewById<android.widget.LinearLayout>(
            R.id.uyelikPaketKartlari
        )
        kartAlani.removeAllViews()

        kartAlani.addView(
            VeloraPaketKartlari.olustur(
                this, aylikTutar, yillikTutar,
                premiumAktif = premiumAktif,
                secim = { plan ->
                    if (hazir && !yukleniyor && !premiumAktif &&
                        plan != "free") {
                        demoOdemeSecenekleri(plan)
                    }
                }
            )
        )

        demoBilgi.text = if (premiumAktif)
            "Premium üyeliğini buradan yönetebilirsin."
        else "Sana uygun üyelik paketini yukarıdan seç."

        hazir = true
        butonlariGuncelle()
    }

    private fun islem(
        istek: () -> JSONObject,
        sonuc: (JSONObject) -> Unit
    ) {
        if (yukleniyor) return

        yukleniyor = true
        butonlariGuncelle()
        durum.text = "İşlem yapılıyor..."

        Thread {
            try {
                val veri = istek()

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        yukleniyor = false
                        sonuc(veri)
                        butonlariGuncelle()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        yukleniyor = false

                        if (!OturumYoneticisi.oturumVarMi()) {
                            finish()
                        } else {
                            durum.text = HataYoneticisi.mesaj(e)
                            butonlariGuncelle()
                        }
                    }
                }
            }
        }.start()
    }

    private fun uyelikYukle() {
        islem(
            { VeloraApi.uyelikGetir() },
            {
                goster(it)
                durum.text = ""
                val secilen = ilkPlan
                ilkPlan = null
                if (!premiumAktif &&
                    aylikTutar.isNotBlank() &&
                    yillikTutar.isNotBlank() &&
                    secilen in listOf("aylik", "yillik")) {
                    demoOdemeSecenekleri(secilen!!)
                }
            }
        )
    }

    private fun odemeSecenekleri() {
        if (aylikTutar.isBlank() || yillikTutar.isBlank()) {
            durum.text = "Paket bilgileri alınamadı. Tekrar deneyin."
            return
        }

        val paketler = arrayOf(
            "Aylık Premium — $aylikTutar TL / 30 gün",
            "Yıllık Premium — $yillikTutar TL / 365 gün"
        )

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Premium paketini seç")
            .setItems(paketler) { _, sira ->
                demoOdemeSecenekleri(
                    if (sira == 0) "aylik" else "yillik"
                )
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun demoOdemeSecenekleri(plan: String) {
        val secenekler = arrayOf(
            "Başarılı ödeme simülasyonu",
            "Başarısız ödeme simülasyonu"
        )

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Demo ödeme")
            .setItems(secenekler) { _, sira ->
                val secim =
                    if (sira == 0) "basarili" else "basarisiz"

                islem(
                    { VeloraApi.demoOdeme(secim, plan) },
                    { veri ->
                        veri.optJSONObject("uyelik")
                            ?.let { goster(it) }

                        durum.text =
                            veri.optString("mesaj") + "\n" +
                            "İşlem no: " +
                            veri.optString("islem_no")
                    }
                )
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun iptalOnayi() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Premium üyeliğini iptal et")
            .setMessage(
                "Free pakete döneceksiniz. Mevcut ürünleriniz " +
                "silinmez, ancak 5 ürün sınırı yeniden uygulanır."
            )
            .setPositiveButton("Üyeliği iptal et") { _, _ ->
                islem(
                    { VeloraApi.premiumIptal() },
                    {
                        goster(it)
                        durum.text = "Free üyeliğe geçildi."
                    }
                )
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }
}
