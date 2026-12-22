package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class BakimAsistaniActivity : GuvenliActivity() {

    private lateinit var durum: TextView
    private lateinit var sonucAlani: LinearLayout
    private lateinit var yenile: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bakim_asistani)

        veloraYenileme(
            { !yenile.isEnabled },
            { onerileriGetir() }
        )

        findViewById<android.view.View>(R.id.btnBakimYenile)
            .visibility = android.view.View.GONE


        durum = findViewById(R.id.txtBakimDurum)
        sonucAlani = findViewById(R.id.bakimSonucAlani)
        yenile = findViewById(R.id.btnBakimYenile)

        yenile.setOnClickListener { onerileriGetir() }


        findViewById<Button>(R.id.btnBakimProfil)
            .setOnClickListener {
                startActivity(Intent(this, CiltProfiliActivity::class.java))
            }

        findViewById<Button>(R.id.btnBakimRutinler)
            .setOnClickListener {
                startActivity(Intent(this, RutinlerActivity::class.java))
            }

        findViewById<Button>(R.id.btnBakimGeri)
            .setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        if (OturumYoneticisi.oturumVarMi()) {
            onerileriGetir()
        }
    }

    private fun bolumEkle(baslik: String, metin: String) {
        val bosluk = (16 * resources.displayMetrics.density).toInt()

        val kart = android.widget.LinearLayout(this).apply {
            veloraKartDuzeni()
        }
        sonucAlani.addView(kart)

        kart.addView(TextView(this).apply {
            text = baslik
            textSize = 20f
            veloraBaslik()
            setPadding(0, bosluk, 0, bosluk / 2)
        })

        kart.addView(TextView(this).apply {
            text = metin
            textSize = 16f
            setLineSpacing(4f, 1.1f)
        })
    }

    private fun liste(dizi: JSONArray?, numarali: Boolean = false): String {
        if (dizi == null || dizi.length() == 0) return "Henüz kayıt yok."

        return (0 until dizi.length()).joinToString("\n\n") { i ->
            val isaret = if (numarali) "${i + 1}." else "•"
            "$isaret ${dizi.optString(i)}"
        }
    }


    private fun gorselOnerileriGoster(sonuc: JSONObject) {

        val analizMevcut = sonuc.optBoolean(
            "gorsel_analiz_mevcut", false
        )

        if (!analizMevcut) {

            bolumEkle(
                "Cilt analizine özel öneriler",
                "Görsel öneriler için önce cilt analizi yapabilirsiniz."
            )

            val analizButonu = veloraKartButonu(this).apply {
                text = "Cilt analizi yap"
                setOnClickListener {
                    startActivity(
                        Intent(
                            this@BakimAsistaniActivity,
                            CiltAnaliziActivity::class.java
                        )
                    )
                }
            }

            sonucAlani.addView(analizButonu)
            return
        }

        val tarih = sonuc.optString(
            "gorsel_analiz_tarihi", ""
        )

        val tarihMetni = if (
            tarih.isNotBlank() && tarih != "null"
        ) {
            tarih.take(10)
        } else {
            "Belirtilmemiş"
        }

        bolumEkle(
            "Cilt analizine özel öneriler",
            "Analiz tarihi: $tarihMetni\n" +
            "Son başarılı bölgesel analiziniz esas alınmıştır."
        )

        val oneriler = sonuc.optJSONArray(
            "gorsel_oneriler"
        )

        if (oneriler == null || oneriler.length() == 0) {

            sonucAlani.addView(TextView(this).apply {
                text = "Bu analizden ek görsel bakım önerisi oluşturulmadı. Bu durum tüm cilt bulgularının normal olduğu anlamına gelmez."
                textSize = 16f
            })

            return
        }

        for (i in 0 until oneriler.length()) {

            val oneri = oneriler.optJSONObject(i)
                ?: continue

            val baslik = oneri.optString("baslik")
            val seviye = oneri.optString("seviye")
            val bolgeler = oneri.optJSONArray("bolgeler")

            val bolgeMetni = if (bolgeler != null) {
                (0 until bolgeler.length())
                    .joinToString(", ") {
                        bolgeler.optString(it)
                    }
            } else {
                "Belirtilmemiş"
            }

            bolumEkle(
                baslik,
                "Görünüm seviyesi: $seviye\n" +
                "Bölgeler: $bolgeMetni\n\n" +
                oneri.optString("oneri")
            )
        }
    }

    private fun onerileriGetir() {
        if (!yenile.isEnabled) return

        yenile.isEnabled = false
        sonucAlani.removeAllViews()
        durum.text = "Kişisel öneriler hazırlanıyor..."

        Thread {
            try {
                val sonuc = VeloraApi.bakimOnerileriGetir()

                runOnUiThread {
                    if (isFinishing || isDestroyed ||
                        !OturumYoneticisi.oturumVarMi()) return@runOnUiThread

                    durum.text = sonuc.optString("profil_mesaji")

                    bolumEkle(
                        "Cilt profiliniz",
                        "Cilt tipi: ${sonuc.optString("cilt_tipi")}\n" +
                        "Hassasiyet: ${sonuc.optString("hassasiyet")}"
                    )

                    bolumEkle(
                        "Sabah bakımı",
                        liste(sonuc.optJSONArray("sabah"), true)
                    )

                    bolumEkle(
                        "Akşam bakımı",
                        liste(sonuc.optJSONArray("aksam"), true)
                    )

                    bolumEkle(
                        "Kişisel öneriler",
                        liste(sonuc.optJSONArray("oneriler"))
                    )

                    val hedefler = sonuc.optJSONArray("hedef_onerileri")

                    val hedefMetni = if (hedefler == null ||
                        hedefler.length() == 0) {
                        "Henüz bakım hedefi seçilmedi."
                    } else {
                        (0 until hedefler.length()).joinToString("\n\n") { i ->
                            val hedef = hedefler.getJSONObject(i)
                            "${hedef.optString("hedef")}\n${hedef.optString("oneri")}"
                        }
                    }

                    bolumEkle("Bakım hedefleriniz", hedefMetni)

                    gorselOnerileriGoster(sonuc)

                    bolumEkle(
                        "Kişisel içerik filtreleri",
                        liste(sonuc.optJSONArray("filtre_uyarilari"))
                    )

                    bolumEkle("Önemli bilgilendirme", sonuc.optString("uyari"))

                    yenile.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        durum.text = HataYoneticisi.mesaj(e)
                        yenile.isEnabled = true
                    }
                }
            }
        }.start()
    }
}
