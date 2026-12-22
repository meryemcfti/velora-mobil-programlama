package com.velora.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject

class UyelikActivity : GuvenliActivity() {

    private var premiumAktif = false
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
        btnOdeme.visibility =
            if (premiumAktif) View.GONE else View.VISIBLE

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

        val tutar = veri.optString("demo_tutar")
            .replace('.', ',')
        val gun = veri.optInt("premium_gun")

        demoBilgi.text =
            "$gun günlük Premium — $tutar TL (temsili)\n" +
            "Bu bir demo ödeme sistemidir. Gerçek ücret alınmaz."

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
            }
        )
    }

    private fun odemeSecenekleri() {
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
                    { VeloraApi.demoOdeme(secim) },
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
