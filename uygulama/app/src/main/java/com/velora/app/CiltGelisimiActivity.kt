package com.velora.app

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class CiltGelisimiActivity : GuvenliActivity() {

    private var veloraYukleniyor = false
    private lateinit var scroll: ScrollView
    private lateinit var first: Spinner
    private lateinit var last: Spinner
    private lateinit var region: Spinner
    private lateinit var metric: Spinner
    private lateinit var status: TextView
    private lateinit var week: VeloraHaftaView
    private lateinit var daily: LinearLayout
    private lateinit var comparison: LinearLayout
    private lateinit var trend: LinearLayout
    private lateinit var compareButton: Button
    private lateinit var trendButton: Button
    private var records = emptyList<JSONObject>()
    private var selectedDay = raporGun(Date())
    private var busy = false
    private var loaded = false
    private var refreshOnResume = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedDay = savedInstanceState?.getString("gun") ?: intent.getStringExtra("secili_gun") ?: raporGun(Date())
        scroll = ScrollView(this).apply { fitsSystemWindows = true; isFillViewport = true }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = veloraDp(20)
            setPadding(p, p, p, p)
            setBackgroundColor(raporRenk(R.color.velora_canvas))
        }
        scroll.addView(body)
        setContentView(scroll)

        veloraYenileme(
            { busy || veloraYukleniyor },
            { load() }
        )

        body.addView(veloraKartButonu(this).apply {
            text = "‹  Geri"; gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setOnClickListener { finish() }
        })
        raporBaslik(body, "Cilt yolculuğum", 36f).editorial("yolculuğum")
        body.addView(raporMetin("Görünüm ölçümlerini gün gün keşfet.", 15f, muted = true))
        status = raporMetin("Analiz geçmişi yükleniyor…", 14f, muted = true)
        body.addView(status)
        week = VeloraHaftaView(this)
        body.addView(week)
        daily = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, veloraDp(12), 0, 0) }
        body.addView(daily)

        val compareCard = raporKart(body)
        raporBaslik(compareCard, "İki analizi karşılaştır")
        compareCard.addView(raporMetin("Daha eski ve daha yeni bir kayıt seç.", muted = true))
        compareCard.addView(raporMetin("Önce", 14f, true))
        first = picker(compareCard)
        compareCard.addView(veloraKartButonu(this).apply {
            text = "Önceki analizi adlandır"
            setOnClickListener { analizAdiniDuzenle(first) }
        })
        compareCard.addView(raporMetin("Sonra", 14f, true))
        last = picker(compareCard)
        compareCard.addView(veloraKartButonu(this).apply {
            text = "Sonraki analizi adlandır"
            setOnClickListener { analizAdiniDuzenle(last) }
        })
        compareButton = veloraKartButonu(this).apply {
            text = "Değişimi gör"; veloraAnaEylem(); isEnabled = false
            setOnClickListener { compare() }
        }
        compareCard.addView(compareButton)
        comparison = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(comparison)

        val chartCard = raporKart(body)
        raporBaslik(chartCard, "Zaman içindeki değişim")
        chartCard.addView(raporMetin("Bir bölge ve ölçüm seçerek kayıtlarını grafik üzerinde incele.", muted = true))
        chartCard.addView(raporMetin("Yüz bölgesi", 14f, true))
        region = picker(chartCard)
        adapter(region, raporBolge.values.toList())
        chartCard.addView(raporMetin("Ölçüm", 14f, true))
        metric = picker(chartCard)
        region.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateMetrics()
            }
        }
        updateMetrics()
        trendButton = veloraKartButonu(this).apply {
            text = "Grafiği göster"; veloraAnaEylem(); isEnabled = false
            setOnClickListener { showTrend() }
        }
        chartCard.addView(trendButton)
        trend = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chartCard.addView(trend)
        body.addView(raporMetin("Ölçüm farkları kesin iyileşme veya kötüleşme anlamına gelmez. Işık, kamera, mesafe ve yüz açısı sonuçları etkiler. Tıbbi teşhis değildir.", 12f, muted = true))
        load()
    }

    override fun onResume() {
        super.onResume()
        if (refreshOnResume && OturumYoneticisi.oturumVarMi()) {
            refreshOnResume = false
            load()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("gun", selectedDay)
        super.onSaveInstanceState(outState)
    }
    private fun picker(parent: LinearLayout) = Spinner(this).apply {
        background = raporZemin(R.color.velora_canvas, 12)
        setPadding(veloraDp(12), 0, veloraDp(8), 0)
        contentDescription = "Seçenek seç"
        parent.addView(this, LinearLayout.LayoutParams(-1, veloraDp(52)))
    }
    private fun adapter(view: Spinner, items: List<String>) {
        view.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun analizAdiAnahtari(r: JSONObject): String =
        "${OturumYoneticisi.kullaniciId}_${r.optInt("id")}"

    private fun analizAdi(r: JSONObject): String =
        getSharedPreferences("velora_analiz_adlari", Context.MODE_PRIVATE)
            .getString(analizAdiAnahtari(r), null)
            ?.takeIf { it.isNotBlank() }
            ?: "Analiz #${r.optInt("id")}"

    private fun analizSecenekleri(spinner: Spinner) {
        spinner.adapter = object : ArrayAdapter<JSONObject>(
            this, android.R.layout.simple_spinner_item, records
        ) {
            private fun satir(position: Int): View {
                val kayit = getItem(position)
                    ?: return TextView(this@CiltGelisimiActivity)

                return LinearLayout(this@CiltGelisimiActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(veloraDp(4), veloraDp(3), veloraDp(4), veloraDp(3))
                    addView(raporMetin(analizAdi(kayit), 15f, true).apply {
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                    addView(raporMetin(
                        raporTarih(raporKayitAn(kayit), "dd.MM.yyyy HH:mm"),
                        12f, muted = true
                    ))
                }
            }

            override fun getView(
                position: Int, convertView: View?,
                parent: android.view.ViewGroup
            ): View = satir(position)

            override fun getDropDownView(
                position: Int, convertView: View?,
                parent: android.view.ViewGroup
            ): View = satir(position)
        }
    }

    private fun analizAdiniDuzenle(spinner: Spinner) {
        if (busy || !loaded || veloraYukleniyor) return
        val kayit = records.getOrNull(spinner.selectedItemPosition) ?: return
        val kullanici = OturumYoneticisi.kullaniciId
        if (kullanici <= 0 || kayit.optInt("id") <= 0) return

        val anahtar = analizAdiAnahtari(kayit)
        val tercihler = getSharedPreferences(
            "velora_analiz_adlari", Context.MODE_PRIVATE
        )

        val giris = EditText(this).apply {
            hint = "Örn. Bakım öncesi"
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(40))
            setText(analizAdi(kayit))
            selectAll()
        }

        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(veloraDp(24), veloraDp(8), veloraDp(24), 0)
            addView(giris)
        }

        fun kaydet(ad: String) {
            if (isFinishing || isDestroyed ||
                kullanici != OturumYoneticisi.kullaniciId ||
                !OturumYoneticisi.oturumVarMi()) return

            val editor = tercihler.edit()
            if (ad.isBlank()) editor.remove(anahtar)
            else editor.putString(anahtar, ad.trim())
            editor.apply()

            val once = first.selectedItemPosition
            val sonra = last.selectedItemPosition

            analizSecenekleri(first)
            analizSecenekleri(last)

            if (once >= 0) first.setSelection(once)
            if (sonra >= 0) last.setSelection(sonra)

            showDay()

            if (comparison.childCount > 0) {
                comparison.removeAllViews()
                comparison.addView(raporMetin(
                    "Analiz adı güncellendi. Karşılaştırmayı yenileyebilirsin.",
                    muted = true
                ))
            }
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Analiz adını düzenle")
            .setView(alan)
            .setPositiveButton("Kaydet") { _, _ ->
                kaydet(giris.text.toString())
            }
            .setNeutralButton("Varsayılana dön") { _, _ ->
                kaydet("")
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun metricKeys(): List<String> {
        val b = raporBolge.keys.elementAtOrNull(region.selectedItemPosition) ?: "alin"
        if (b.endsWith("goz_alti")) return listOf("morluk_gorunumu", "golgelenme_gorunumu")
        return mutableListOf("kizariklik","sivilce","leke","doku").apply {
            if (b != "cene") add("gozenek")
            if (b in listOf("alin","sol_yanak","sag_yanak")) add("ince_cizgi")
        }
    }
    private fun updateMetrics() = adapter(metric, metricKeys().map { raporOlcum[it] ?: it })
    private fun buttons() {
        compareButton.isEnabled = !busy && loaded && records.size >= 2
        trendButton.isEnabled = !busy && loaded && records.isNotEmpty()
    }
    private fun load() {
        if (veloraYukleniyor) return

        loaded = false
        status.text = "Analiz geçmişi yükleniyor…"
        week.durum("Analiz günleri yükleniyor…")
        buttons()
        veloraYukleniyor = true
        Thread {
            try {
                val data = VeloraApi.analizGecmisiGetir(true).nesneler()
                    .sortedByDescending { raporKayitAn(it)?.time ?: Long.MIN_VALUE }
                runOnUiThread {
                    veloraYukleniyor = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    records = data
                    loaded = true
                    status.text = "${data.size} kayıt • Takvim son 50 kayıtla sınırlı"
                    analizSecenekleri(first)
                    analizSecenekleri(last)
                    if (data.size >= 2) { first.setSelection(data.lastIndex); last.setSelection(0) }
                    week.veriAta(data, selectedDay) { day -> selectedDay = day; showDay() }
                    showDay()
                    buttons()
                }
            } catch(e: Exception) {
                runOnUiThread {
                    veloraYukleniyor = false
                    if (!isFinishing && !isDestroyed) {
                        status.text = HataYoneticisi.mesaj(e)
                        week.durum("Takvim yüklenemedi.")
                        buttons()
                    }
                }
            }
        }.start()
    }
    private fun showDay() {
        daily.removeAllViews()
        val c = raporKart(daily)
        val dayDate = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDay) }.getOrNull()
        raporBaslik(c, raporTarih(dayDate,"d MMMM, EEEE"), 25f)
        val todays = records.filter { raporKayitGun(it) == selectedDay }
        if (todays.isEmpty()) {
            c.addView(raporMetin("Gösterilen kayıtlarda bu güne ait analiz yok.", muted = true))
            if (selectedDay == raporGun(Date())) c.addView(veloraKartButonu(this).apply {
                text = "Cilt analizi yap"; veloraAnaEylem()
                setOnClickListener {
                    if (busy) return@setOnClickListener
                    refreshOnResume = true
                    startActivity(Intent(this@CiltGelisimiActivity, CiltAnaliziActivity::class.java))
                }
            })
            return
        }
        c.addView(raporMetin("${todays.size} kayıtlı analiz", 15f, true))
        for (r in todays) {
            val count = raporGorunum(r.optJSONObject("gorunum")).count { (_, ms) -> ms.any { it.second != "Ölçüm yok" } }
            c.addView(veloraKartButonu(this).apply {
                text = analizAdi(r) + "\n" +
                    raporTarih(raporKayitAn(r),"HH:mm") +
                    "  •  $count/7 bölge  ›"
                setOnClickListener { raporDetay(r,true) }
            })
        }
        val earlier = records.firstOrNull { r -> raporKayitGun(r)?.let { it < selectedDay } == true }
        if (earlier != null) {
            c.addView(veloraKartButonu(this).apply {
                text = "Önceki günün kaydıyla karşılaştır"; veloraAnaEylem()
                setOnClickListener {
                    if (busy) return@setOnClickListener
                    first.setSelection(records.indexOf(earlier))
                    last.setSelection(records.indexOf(todays.first()))
                    compare(earlier, todays.first())
                }
            })
        }
    }

    private fun request(target: LinearLayout, operation: () -> JSONObject, render: (JSONObject) -> Unit) {
        if (busy) return
        busy = true
        buttons()
        target.removeAllViews()
        target.addView(raporMetin("Veriler yükleniyor…", muted = true))
        Thread {
            try {
                val data = operation()
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        target.removeAllViews()
                        render(data)
                        scroll.post { scroll.smoothScrollTo(0, targetPosition(target)) }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        target.removeAllViews()
                        target.addView(raporMetin(HataYoneticisi.mesaj(e), muted = true))
                    }
                }
            } finally {
                runOnUiThread { if (!isFinishing && !isDestroyed) { busy = false; buttons() } }
            }
        }.start()
    }
    private fun targetPosition(v: View): Int {
        val r = android.graphics.Rect(0, 0, v.width, v.height)
        scroll.offsetDescendantRectToMyCoords(v, r)
        return r.top
    }
    private fun compare(a: JSONObject? = records.getOrNull(first.selectedItemPosition),
                        b: JSONObject? = records.getOrNull(last.selectedItemPosition)) {
        if (a == null || b == null || a.optInt("id") == b.optInt("id")) {
            comparison.removeAllViews()
            comparison.addView(raporMetin("İki farklı analiz seç.", 14f, true))
            return
        }
        val ta = raporKayitAn(a)?.time
        val tb = raporKayitAn(b)?.time
        if (ta != null && tb != null && ta > tb) {
            comparison.removeAllViews()
            comparison.addView(raporMetin("Önce alanında daha eski bir tarih seç.", 14f, true))
            return
        }
        request(comparison, { VeloraApi.ciltKarsilastir(a.getInt("id"), b.getInt("id")) }) { json ->
            val observations = json.optJSONArray("olcumler").nesneler().filter { it.optDouble("fark").isFinite() && it.optDouble("once").isFinite() && it.optDouble("sonra").isFinite() }
            val c = raporKart(comparison)
            raporBaslik(c,"Değişimin özeti",28f)
            c.addView(raporMetin(analizAdi(a) + "  →  " + analizAdi(b), 16f, true))
            c.addView(raporMetin(raporTarih(raporKayitAn(a),"dd.MM HH:mm") + "  →  " + raporTarih(raporKayitAn(b),"dd.MM HH:mm"), muted = true))
            if (observations.isEmpty()) {
                c.addView(raporMetin("Karşılaştırılabilir ölçüm bulunamadı."))
                return@request
            }
            c.addView(veloraOzet(this,
                "Azalan" to observations.count { it.optDouble("fark") < 0 }.toString(),
                "Aynı" to observations.count { it.optDouble("fark") == 0.0 }.toString(),
                "Artan" to observations.count { it.optDouble("fark") > 0 }.toString()))
            c.addView(raporMetin("Sayılar, ölçümü azalan, değişmeyen veya artan göstergelerin adedidir; sağlık puanı değildir.", 12f, muted = true))
            for ((idx, item) in observations.groupBy { it.temiz("bolge") }.entries.withIndex()) {
                val section = raporKatlanir(comparison, raporBolge[item.key] ?: "Yüz bölgesi",
                    "${item.value.size} karşılaştırılabilir ölçüm", idx == 0)
                for (o in item.value) {
                    val unit = o.temiz("birim")
                    val diff = o.getDouble("fark")
                    section.addView(raporMetin(raporOlcum[o.temiz("olcum")] ?: "Ölçüm", 16f, true))
                    val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
                    fun cell(label: String, value: Double, severity: String) = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(veloraDp(10),veloraDp(8),veloraDp(10),veloraDp(8))
                        background = raporZemin(R.color.velora_canvas, 14)
                        addView(raporMetin(label, 12f, muted = true))
                        addView(raporMetin(number(value), 22f, true))
                        if (severity.isNotBlank()) addView(raporMetin(severity, 13f))
                    }
                    row.addView(cell("Önce",o.getDouble("once"),o.temiz("once_seviye")),LinearLayout.LayoutParams(0,-2,1f))
                    row.addView(raporMetin(" → ",18f), LinearLayout.LayoutParams(-2,-2))
                    row.addView(cell("Sonra",o.getDouble("sonra"),o.temiz("sonra_seviye")),LinearLayout.LayoutParams(0,-2,1f))
                    section.addView(row)
                    val direction = when { diff < 0 -> "↓ Azalış"; diff > 0 -> "↑ Artış"; else -> "— Değişmedi" }
                    val differenceUnit = if (unit == "%") "yüzde puanı" else unit
                    section.addView(raporMetin("$direction: ${number(abs(diff))} $differenceUnit", 14f, true))
                    if (unit.isNotBlank()) section.addView(raporMetin("Ölçüm birimi: $unit", 12f, muted = true))
                    section.addView(View(this).apply { setBackgroundColor(raporRenk(R.color.velora_line)) }, LinearLayout.LayoutParams(-1,veloraDp(1)).apply { topMargin=veloraDp(8); bottomMargin=veloraDp(8) })
                }
            }
        }
    }
    private fun number(v: Double) = String.format(raporTr, "%.2f", v)
    private fun showTrend() {
        val b = raporBolge.keys.elementAtOrNull(region.selectedItemPosition) ?: return
        val m = metricKeys().getOrNull(metric.selectedItemPosition) ?: return
        request(trend, { VeloraApi.ciltGelisimGrafigi(b,m) }) { json ->
            val points = json.optJSONArray("noktalar").nesneler()
                .filter { it.optDouble("deger").isFinite() }
                .sortedBy { raporAn(it.temiz("tarih"))?.time ?: Long.MIN_VALUE }
            raporBaslik(trend, raporOlcum[m] ?: "Ölçüm", 24f)
            trend.addView(raporMetin(raporBolge[b] ?: "", muted = true))
            if (points.isEmpty()) { trend.addView(raporMetin("Bu ölçüm için kayıt yok.")); return@request }
            val unit = json.temiz("birim")
            val values = points.map { it.getDouble("deger").toFloat() }
            trend.addView(veloraOzet(this, "İlk" to number(values.first().toDouble()), "Son" to number(values.last().toDouble())))
            trend.addView(raporMetin("Birim: $unit • ${values.size} ölçüm", 13f, muted = true))
            if (values.size >= 2) {
                val chart = GelisimGrafikView(this)
                chart.veriAta(values, raporTarih(raporAn(points.first().temiz("tarih")), "dd.MM"), raporTarih(raporAn(points.last().temiz("tarih")), "dd.MM"))
                chart.contentDescription = "İlk ölçüm ${values.first()}, son ölçüm ${values.last()}, birim $unit"
                trend.addView(chart,LinearLayout.LayoutParams(-1,veloraDp(220)))
                trend.addView(raporMetin("Noktalar kayıt sırasındadır; aralarındaki süre eşit olmayabilir.",12f,muted=true))
            } else trend.addView(raporMetin("Çizgi grafik için en az iki ölçüm gereklidir.", muted = true))
            val rows = raporKatlanir(trend, "Ölçüm kayıtları", "${points.size} ölçüm")
            for (p in points) raporSatir(rows, raporTarih(raporAn(p.temiz("tarih")),"dd.MM HH:mm"), number(p.getDouble("deger")) + " " + unit)
        }
    }
}

class GelisimGrafikView(context: Context) : View(context) {
    private var values = emptyList<Float>()
    private var firstLabel = ""
    private var lastLabel = ""
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun veriAta(data: List<Float>, first: String, last: String) {
        values = data; firstLabel = first; lastLabel = last; invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.size < 2) return
        val d = resources.displayMetrics.density
        val l = 54*d; val r = width-22*d; val top = 18*d; val bottom = height-30*d
        if (r <= l || bottom <= top) return
        val min = minOf(0f, values.minOrNull() ?: 0f)
        val max = maxOf(min+1f, values.maxOrNull() ?: 1f)
        paint.textSize = 11*d
        paint.strokeWidth = d
        for (i in 0..4) {
            val y = bottom - (bottom-top)*i/4f
            paint.color = context.raporRenk(R.color.velora_line)
            canvas.drawLine(l,y,r,y,paint)
            paint.color = context.raporRenk(R.color.velora_muted)
            canvas.drawText(String.format(raporTr,"%.1f",min+(max-min)*i/4), 3*d,y+4*d,paint)
        }
        val p = values.mapIndexed { i, v -> (l+(r-l)*i/(values.size-1)) to (bottom-(bottom-top)*(v-min)/(max-min)) }
        paint.color = context.raporRenk(R.color.velora_primary)
        paint.strokeWidth = 2.6f*d
        for (i in 1 until p.size) canvas.drawLine(p[i-1].first,p[i-1].second,p[i].first,p[i].second,paint)
        for ((x,y) in p) canvas.drawCircle(x,y,3.5f*d,paint)
        paint.color = context.raporRenk(R.color.velora_muted)
        canvas.drawText(firstLabel,l,bottom+20*d,paint)
        canvas.drawText(lastLabel,r-paint.measureText(lastLabel),bottom+20*d,paint)
    }
}
