package com.velora.app

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class RutinlerActivity : GuvenliActivity() {

    private lateinit var alan: LinearLayout
    private lateinit var durum: TextView
    private var mesgul = false

    private fun bakimBugun(): String =
        java.text.SimpleDateFormat(
            "yyyy-MM-dd", java.util.Locale.US
        ).apply {
            timeZone = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        }.format(java.util.Date())

    private fun bakimSeciliTarih(): String {
        val gun = intent.getStringExtra("secili_gun")
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            isLenient = false
            timeZone = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        }
        return gun?.takeIf {
            it.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")) &&
                it <= bakimBugun() &&
                runCatching { format.parse(it)?.let { d -> format.format(d) == it } == true }.getOrDefault(false)
        } ?: bakimBugun()
    }

    private fun bakimTarihBasligi(tarih: String): String {
        val tz = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        val gun = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .apply { timeZone = tz }.parse(tarih)
        return java.text.SimpleDateFormat("d MMMM yyyy, EEEE", java.util.Locale("tr", "TR"))
            .apply { timeZone = tz }.format(requireNotNull(gun))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rutinler)

        veloraYenileme(
            { mesgul },
            { listele() }
        )

        findViewById<android.view.View>(R.id.btnRutinYenile)
            .visibility = android.view.View.GONE


        alan = findViewById(R.id.rutinListesi)
        durum = findViewById(R.id.txtRutinDurum)

        findViewById<Button>(R.id.btnYeniRutin)
            .setOnClickListener { rutinFormu(null) }

        findViewById<Button>(R.id.btnHazirSabah)
            .setOnClickListener { hazirRutin("sabah") }

        findViewById<Button>(R.id.btnHazirAksam)
            .setOnClickListener { hazirRutin("aksam") }

        findViewById<Button>(R.id.btnRutinYenile)
            .setOnClickListener { listele() }

        findViewById<Button>(R.id.btnRutinGeri)
            .setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        if (OturumYoneticisi.oturumVarMi()) listele()
    }

    private fun islem(gorev: () -> Unit) {
        if (mesgul || !OturumYoneticisi.oturumVarMi()) return

        mesgul = true
        durum.text = "İşlem yapılıyor..."

        Thread {
            try {
                gorev()

                HatirlatmaYoneticisi.senkronizeEt(applicationContext)
                val rutinler = VeloraApi.rutinleriGetir()
                val tarih = bakimSeciliTarih()
                val kayitlar = VeloraApi.bakimTakviminiGetir(tarih, tarih)

                runOnUiThread {
                    mesgul = false
                    if (!isFinishing && !isDestroyed &&
                        OturumYoneticisi.oturumVarMi()) {
                        goster(rutinler, kayitlar, tarih)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    mesgul = false
                    if (!isFinishing && !isDestroyed) {
                        durum.text = HataYoneticisi.mesaj(e)
                    }
                }
            }
        }.start()
    }

    private fun listele() = islem {}

    private fun hazirRutin(tip: String) {
        islem { VeloraApi.oneridenRutinOlustur(tip) }
    }

    private fun goster(rutinler: JSONArray, kayitlar: JSONArray, tarih: String) {
        alan.removeAllViews()
        durum.text = if (rutinler.length() == 0)
            "Henüz bakım rutininiz yok."
        else "${rutinler.length()} bakım rutininiz var."
        durum.text = bakimTarihBasligi(tarih) + "\n" + durum.text

        for (i in 0 until rutinler.length()) {
            val rutin = rutinler.getJSONObject(i)
            val id = rutin.getInt("id")

            val kart = android.widget.LinearLayout(this).apply {
                veloraKartDuzeni()
            }
            alan.addView(kart)

            kart.addView(TextView(this).apply {
                text = rutin.getString("rutin_adi")
                textSize = 21f
                veloraBaslik()
                setPadding(0, 0, 0, 8)
            })

            val tip = if (rutin.getString("rutin_tipi") == "sabah")
                "Sabah" else "Akşam"

            val aktif = if (rutin.optBoolean("aktif"))
                "Aktif" else "Pasif"

            val adimlar = rutin.getJSONArray("adimlar")

            kart.addView(veloraBilgiSatiri(this, tip, aktif))
            for (j in 0 until adimlar.length()) {
                val adim = adimlar.getJSONObject(j)
                kart.addView(veloraBilgiSatiri(this, "${j + 1}. adım", adim.getString("adim_adi")))
            }

            val tamamlandi = (0 until kayitlar.length()).any {
                val kayit = kayitlar.getJSONObject(it)
                kayit.optInt("rutin_id") == id &&
                    kayit.optBoolean("tamamlandi")
            }

            kart.addView(veloraKartButonu(this).apply {
                text = if (tamamlandi)
                    "✓ Bakım tamamlandı · Geri al"
                else
                    "Bakımımı tamamladım"

                isEnabled = rutin.optBoolean("aktif") && tarih <= bakimBugun()

                if (!tamamlandi) veloraAnaEylem()

                setOnClickListener {
                    islem {
                        VeloraApi.bakimTamamlanmaKaydet(
                            id, tarih, !tamamlandi
                        )
                    }
                }
            })

            kart.addView(veloraKartButonu(this).apply {
                text = "Düzenle"
                setOnClickListener { rutinFormu(rutin) }
            })

            kart.addView(veloraKartButonu(this).apply {
                text = "Hatırlatmalar"
                setOnClickListener {
                    if (!mesgul) {
                        val intent = android.content.Intent(
                            this@RutinlerActivity,
                            HatirlatmalarActivity::class.java
                        )
                        intent.putExtra("rutin_id", id)
                        startActivity(intent)
                    }
                }
            })

            kart.addView(veloraKartButonu(this).apply {
                text = "Sil"
                veloraTehlikeliEylem()
                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@RutinlerActivity)
                        .setTitle("Rutini sil")
                        .setMessage("Rutin, bağlı hatırlatmalar ve bakım geçmişi silinsin mi?")
                        .setNegativeButton("Vazgeç", null)
                        .setPositiveButton("Sil") { _, _ ->
                            islem { VeloraApi.rutinSil(id) }
                        }.show()
                }
            })
        }
    }

    private fun rutinFormu(rutin: JSONObject?) {
        if (mesgul) return

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 16)
        }

        val ad = EditText(this).apply {
            hint = "Rutin adı"
            setSingleLine(true)
            setText(rutin?.optString("rutin_adi") ?: "")
        }

        val tip = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@RutinlerActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("Sabah", "Akşam")
            )
            setSelection(
                if (rutin?.optString("rutin_tipi") == "aksam") 1 else 0
            )
        }

        val aktif = CheckBox(this).apply {
            text = "Rutin aktif"
            isChecked = rutin?.optBoolean("aktif", true) ?: true
        }

        val adimlar = EditText(this).apply {
            hint = "Her satıra bir bakım adımı yazın"
            minLines = 4
            val eski = rutin?.optJSONArray("adimlar")
            if (eski != null) {
                setText((0 until eski.length()).joinToString("\n") {
                    eski.getJSONObject(it).getString("adim_adi")
                })
            }
        }

        form.addView(ad)
        form.addView(tip)
        form.addView(aktif)
        form.addView(adimlar)

        val kaydirma = ScrollView(this).apply {
            addView(form)
        }

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(if (rutin == null) "Yeni rutin" else "Rutini düzenle")
            .setView(kaydirma)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val isim = ad.text.toString().trim()
                    val liste = adimlar.text.toString().lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    if (isim.isEmpty() || isim.length > 100) {
                        ad.error = "1-100 karakter giriniz."
                        return@setOnClickListener
                    }

                    if (liste.isEmpty() || liste.size > 30 ||
                        liste.any { it.length > 150 }) {
                        adimlar.error = "1-30 adım giriniz. Her adım en fazla 150 karakter."
                        return@setOnClickListener
                    }

                    val dizi = JSONArray()
                    liste.forEach {
                        dizi.put(JSONObject().put("adim_adi", it))
                    }

                    val veri = JSONObject().apply {
                        put("rutin_adi", isim)
                        put("rutin_tipi",
                            if (tip.selectedItemPosition == 0) "sabah" else "aksam")
                        put("aktif", aktif.isChecked)
                        put("adimlar", dizi)
                    }

                    dialog.dismiss()

                    islem {
                        if (rutin == null) {
                            VeloraApi.rutinOlustur(veri)
                        } else {
                            VeloraApi.rutinGuncelle(rutin.getInt("id"), veri)
                        }
                    }
                }
        }

        dialog.show()
    }
}
