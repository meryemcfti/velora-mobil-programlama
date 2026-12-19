package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import org.json.JSONArray

class BakimAsistaniActivity : GuvenliActivity() {

    private lateinit var durum: TextView
    private lateinit var sonucAlani: LinearLayout
    private lateinit var yenile: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bakim_asistani)

        durum = findViewById(R.id.txtBakimDurum)
        sonucAlani = findViewById(R.id.bakimSonucAlani)
        yenile = findViewById(R.id.btnBakimYenile)

        yenile.setOnClickListener { onerileriGetir() }

        findViewById<Button>(R.id.btnBakimProfil)
            .setOnClickListener {
                startActivity(Intent(this, CiltProfiliActivity::class.java))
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

        sonucAlani.addView(TextView(this).apply {
            text = baslik
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, bosluk, 0, bosluk / 2)
        })

        sonucAlani.addView(TextView(this).apply {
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
