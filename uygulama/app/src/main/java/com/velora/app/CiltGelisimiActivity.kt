package com.velora.app

import android.os.Bundle
import android.widget.*
import android.view.View
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class CiltGelisimiActivity : GuvenliActivity() {

    private lateinit var ilk: Spinner
    private lateinit var son: Spinner
    private lateinit var bolge: Spinner
    private lateinit var olcum: Spinner
    private lateinit var durum: TextView
    private lateinit var sonuc: LinearLayout
    private lateinit var grafik: GelisimGrafikView
    private lateinit var karsilastirButon: Button
    private lateinit var grafikButon: Button

    private var kayitlar = JSONArray()

    private val bolgeler = linkedMapOf(
        "alin" to "Alın",
        "burun" to "Burun",
        "sol_yanak" to "Sol yanak",
        "sag_yanak" to "Sağ yanak",
        "cene" to "Çene",
        "sol_goz_alti" to "Sol göz altı",
        "sag_goz_alti" to "Sağ göz altı"
    )

    private val olcumler = linkedMapOf(
        "kizariklik" to "Kızarıklık",
        "sivilce" to "Sivilce adayları",
        "gozenek" to "Gözenek",
        "leke" to "Leke",
        "doku" to "Doku",
        "ince_cizgi" to "İnce çizgi",
        "morluk_gorunumu" to "Göz altı morluğu",
        "golgelenme_gorunumu" to "Göz altı gölgelenmesi"
    )

    private fun dp(n: Int): Int =
        (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            fitsSystemWindows = true
            isFillViewport = true
        }

        val govde = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        scroll.addView(govde)
        setContentView(scroll)

        fun metin(yazi: String, boyut: Float = 16f) =
            TextView(this).apply {
                text = yazi
                textSize = boyut
                setPadding(0, dp(8), 0, dp(8))
                govde.addView(this)
            }

        fun secici() = Spinner(this).apply {
            govde.addView(this, LinearLayout.LayoutParams(
                -1, dp(52)
            ))
        }

        metin("Cilt Gelişimim", 28f)
        metin("Farklı tarihlerdeki analizlerini karşılaştır.")

        durum = metin("Analiz geçmişi yükleniyor...")

        metin("İlk analiz")
        ilk = secici()

        metin("Son analiz")
        son = secici()

        karsilastirButon = Button(this).apply {
            text = "Analizleri karşılaştır"
            isEnabled = false
            govde.addView(this)
            setOnClickListener { karsilastir() }
        }

        metin("Zamana bağlı değişim", 22f)

        metin("Yüz bölgesi")
        bolge = secici()
        adapterAta(bolge, bolgeler.values.toList())

        metin("Ölçüt")
        olcum = secici()

        bolge.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    olcumleriGuncelle()
                }
            }

        olcumleriGuncelle()

        grafikButon = Button(this).apply {
            text = "Gelişim grafiğini göster"
            isEnabled = false
            govde.addView(this)
            setOnClickListener { grafikYukle() }
        }

        grafik = GelisimGrafikView(this)
        govde.addView(grafik, LinearLayout.LayoutParams(
            -1, dp(240)
        ))
        grafik.visibility = View.GONE

        sonuc = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        govde.addView(sonuc)

        metin(
            "Sonuçlar deneysel görüntü işleme ölçümleridir. " +
            "Işık, kamera, mesafe ve yüz açısı sonuçları etkiler. " +
            "Tıbbi teşhis veya kesin iyileşme göstergesi değildir.",
            13f
        )

        govde.addView(Button(this).apply {
            text = "Geri dön"
            setOnClickListener { finish() }
        })

        gecmisiYukle()
    }

    private fun adapterAta(s: Spinner, veriler: List<String>) {
        s.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            veriler
        ).apply {
            setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun uygunOlcumler(): List<String> {
        val b = bolgeler.keys.elementAt(
            bolge.selectedItemPosition.coerceAtLeast(0)
        )

        if (b.endsWith("goz_alti")) {
            return listOf(
                "morluk_gorunumu",
                "golgelenme_gorunumu"
            )
        }

        val liste = mutableListOf(
            "kizariklik", "sivilce", "leke", "doku"
        )

        if (b != "cene") liste.add("gozenek")

        if (b in listOf("alin", "sol_yanak", "sag_yanak"))
            liste.add("ince_cizgi")

        return liste
    }

    private fun olcumleriGuncelle() {
        adapterAta(olcum, uygunOlcumler().map {
            olcumler[it] ?: it
        })
    }

    private fun tarih(metin: String): String {
        return try {
            val girdi = java.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss", Locale.US
            )
            girdi.timeZone =
                java.util.TimeZone.getTimeZone("UTC")

            val d = girdi.parse(metin.take(19))
                ?: return metin

            java.text.SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                Locale.forLanguageTag("tr-TR")
            ).format(d)
        } catch (e: Exception) {
            metin
        }
    }

    private fun sayi(n: Double): String =
        String.format(
            Locale.forLanguageTag("tr-TR"), "%.2f", n
        )

    private fun satir(metin: String, baslik: Boolean = false) {
        sonuc.addView(TextView(this).apply {
            text = metin
            textSize = if (baslik) 20f else 16f
            if (baslik) setTypeface(
                null, android.graphics.Typeface.BOLD
            )
            setPadding(0, dp(10), 0, dp(10))
        })
    }

    private fun gecmisiYukle() {
        Thread {
            try {
                val veri = VeloraApi.analizGecmisiGetir(true)

                runOnUiThread {
                    if (isFinishing || isDestroyed)
                        return@runOnUiThread

                    kayitlar = veri

                    val etiketler =
                        (0 until veri.length()).map { i ->
                            val k = veri.getJSONObject(i)
                            tarih(k.optString("analiz_tarihi")) +
                                " • #${k.optInt("id")}"
                        }

                    adapterAta(ilk, etiketler)
                    adapterAta(son, etiketler)

                    if (veri.length() >= 2) {
                        ilk.setSelection(veri.length() - 1)
                        son.setSelection(0)
                    }

                    durum.text = if (veri.length() < 2)
                        "Karşılaştırma için en az iki analiz gerekli."
                    else "${veri.length()} analiz kaydı bulundu."

                    karsilastirButon.isEnabled =
                        veri.length() >= 2

                    grafikButon.isEnabled =
                        veri.length() > 0
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed)
                        durum.text = HataYoneticisi.mesaj(e)
                }
            }
        }.start()
    }

    private fun istek(
        islem: () -> JSONObject,
        goster: (JSONObject) -> Unit
    ) {
        karsilastirButon.isEnabled = false
        grafikButon.isEnabled = false
        sonuc.removeAllViews()
        grafik.visibility = View.GONE
        durum.text = "Veriler yükleniyor..."

        Thread {
            try {
                val veri = islem()
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        durum.text = "Sonuçlar hazır."
                        goster(veri)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed)
                        durum.text = HataYoneticisi.mesaj(e)
                }
            } finally {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        karsilastirButon.isEnabled =
                            kayitlar.length() >= 2
                        grafikButon.isEnabled =
                            kayitlar.length() > 0
                    }
                }
            }
        }.start()
    }

    private fun karsilastir() {
        val a = ilk.selectedItemPosition
        val b = son.selectedItemPosition

        if (a < 0 || b < 0 || a == b) {
            durum.text = "İki farklı analiz seçiniz."
            return
        }

        val ilkId = kayitlar.getJSONObject(a).getInt("id")
        val sonId = kayitlar.getJSONObject(b).getInt("id")

        istek(
            { VeloraApi.ciltKarsilastir(ilkId, sonId) }
        ) { veri ->
            satir("Analiz karşılaştırması", true)
            satir(
                tarih(veri.optString("ilk_tarih")) +
                "\n→ " + tarih(veri.optString("son_tarih"))
            )

            val dizi = veri.optJSONArray("olcumler")
                ?: JSONArray()

            if (dizi.length() == 0)
                satir("Karşılaştırılabilir ölçüm bulunamadı.")

            for (i in 0 until dizi.length()) {
                val k = dizi.getJSONObject(i)
                val bolgeAdi = bolgeler[k.optString("bolge")]
                val olcumAdi = olcumler[k.optString("olcum")]
                val birim = k.optString("birim")

                val fark = k.getDouble("fark")
                val degisim = when {
                    fark > 0 -> "Artış"
                    fark < 0 -> "Azalış"
                    else -> "Değişmedi"
                }

                satir("$bolgeAdi • $olcumAdi", true)
                satir(
                    "Önce: ${sayi(k.getDouble("once"))} $birim" +
                    " (${k.optString("once_seviye")})\n" +
                    "Sonra: ${sayi(k.getDouble("sonra"))} $birim" +
                    " (${k.optString("sonra_seviye")})\n" +
                    "$degisim: ${sayi(fark)} $birim"
                )
            }
        }
    }

    private fun grafikYukle() {
        val b = bolgeler.keys.elementAt(
            bolge.selectedItemPosition
        )
        val o = uygunOlcumler().getOrNull(
            olcum.selectedItemPosition
        ) ?: return

        istek(
            { VeloraApi.ciltGelisimGrafigi(b, o) }
        ) { veri ->
            val noktalar = veri.optJSONArray("noktalar")
                ?: JSONArray()

            satir("${bolgeler[b]} • ${olcumler[o]}", true)

            if (noktalar.length() == 0) {
                satir("Bu ölçüt için yeterli kayıt bulunamadı.")
                return@istek
            }

            val degerler = mutableListOf<Float>()

            for (i in 0 until noktalar.length()) {
                val n = noktalar.getJSONObject(i)
                val deger = n.getDouble("deger")
                degerler.add(deger.toFloat())

                satir(
                    tarih(n.optString("tarih")) +
                    " — ${sayi(deger)} ${veri.optString("birim")}"
                )
            }

            if (degerler.size < 2) {
                satir("Çizgi grafiği için en az iki ölçüm gerekli.")
            } else {
                grafik.veriAta(degerler)
                grafik.visibility = View.VISIBLE
                satir("Grafikte noktalar analiz sırasına göre gösterilir.")
            }
        }
    }
}

class GelisimGrafikView(context: Context) : View(context) {

    private var degerler = emptyList<Float>()
    private val kalem = Paint(Paint.ANTI_ALIAS_FLAG)

    fun veriAta(veri: List<Float>) {
        degerler = veri
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (degerler.size < 2) return

        val d = resources.displayMetrics.density
        val sol = 48f * d
        val sag = width - 18f * d
        val ust = 20f * d
        val alt = height - 32f * d

        if (sag <= sol || alt <= ust) return

        val maksimum = maxOf(
            1f, degerler.maxOrNull() ?: 1f
        )

        canvas.drawColor(Color.rgb(248, 250, 252))

        kalem.strokeWidth = d
        kalem.textSize = 11f * d

        for (i in 0..4) {
            val y = alt - (alt - ust) * i / 4f

            kalem.color = Color.rgb(210, 218, 225)
            canvas.drawLine(sol, y, sag, y, kalem)

            kalem.color = Color.DKGRAY
            canvas.drawText(
                String.format(
                    Locale.US, "%.1f", maksimum * i / 4f
                ),
                3f * d, y + 4f * d, kalem
            )
        }

        val noktalar = degerler.mapIndexed { i, v ->
            Pair(
                sol + (sag - sol) * i / (degerler.size - 1),
                alt - (alt - ust) * v / maksimum
            )
        }

        kalem.color = Color.rgb(36, 125, 112)
        kalem.strokeWidth = 2.5f * d

        for (i in 1 until noktalar.size) {
            val a = noktalar[i - 1]
            val b = noktalar[i]
            canvas.drawLine(a.first, a.second, b.first, b.second, kalem)
        }

        for (n in noktalar)
            canvas.drawCircle(n.first, n.second, 3.5f * d, kalem)

        kalem.color = Color.DKGRAY
        canvas.drawText("İlk", sol, alt + 20f * d, kalem)
        canvas.drawText("Son", sag - 20f * d, alt + 20f * d, kalem)
    }
}
