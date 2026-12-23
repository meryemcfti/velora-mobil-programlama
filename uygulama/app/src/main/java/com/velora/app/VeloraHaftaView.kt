package com.velora.app

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Calendar
import java.util.Date


class VeloraHaftaView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, style: Int = 0
) : LinearLayout(context, attrs, style) {
    private var entries = emptyList<JSONObjectProxy>()
    private var selected = raporGun(Date())
    private var week = monday(Date())
    private var navigate = true
    private var callback: (String) -> Unit = {}
    private var loaded = false
    private var bakimModu = false
    private var bakimDurumlari = emptyMap<String, Int>()
    private val bakimSaatDilimi = java.util.TimeZone.getTimeZone("Europe/Istanbul")

    fun bakimBugun(): String = bakimTarih(Date(), "yyyy-MM-dd", java.util.Locale.US)
    private fun bakimTarih(d: Date, pattern: String, locale: java.util.Locale = java.util.Locale("tr", "TR")) =
        java.text.SimpleDateFormat(pattern, locale).apply { timeZone = bakimSaatDilimi }.format(d)

    fun bakimHaftasi(): List<String> {
        val cal = Calendar.getInstance(bakimSaatDilimi).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
        }
        return (0..6).map { i ->
            val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }.time
            bakimTarih(d, "yyyy-MM-dd", java.util.Locale.US)
        }
    }

    private fun bakimBasligi() {
        addView(context.raporMetin("Cilt bakım ritüelim", 24f).apply { editorial("ritüelim") })
        addView(context.raporMetin("Günlük rutin takibi", 13f, muted = true))
    }

    fun bakimDurum(mesaj: String, tekrar: (() -> Unit)? = null) {
        bakimModu = true
        loaded = false
        removeAllViews()
        bakimBasligi()
        addView(context.raporMetin(mesaj, 14f, muted = true).apply {
            tekrar?.let { action -> setOnClickListener { action() } }
        })
    }

    fun bakimAta(durumlar: Map<String, Int>, onDay: (String) -> Unit) {
        bakimModu = true
        bakimDurumlari = durumlar.toMap()
        selected = bakimBugun()
        week = monday(Date())
        navigate = false
        callback = onDay
        loaded = true
        drawWeek()
    }

    private fun gunAnahtari(d: Date) = if (bakimModu)
        bakimTarih(d, "yyyy-MM-dd", java.util.Locale.US) else raporGun(d)
    private fun tarihYazi(d: Date, pattern: String) = if (bakimModu)
        bakimTarih(d, pattern) else raporTarih(d, pattern)

    private data class JSONObjectProxy(val day: String)

    init {
        orientation = VERTICAL
        background = context.raporZemin(R.color.velora_surface, 22)
        setPadding(context.veloraDp(10), context.veloraDp(10), context.veloraDp(10), context.veloraDp(8))
        durum("Analiz günleri yükleniyor…")
    }

    fun durum(message: String) {
        loaded = false
        removeAllViews()
        addView(context.raporMetin(message, 14f, muted = true))
    }

    fun veriAta(records: List<org.json.JSONObject>, selectedDay: String? = null,
                weeks: Boolean = true, onDay: (String) -> Unit) {
        bakimModu = false
        entries = records.mapNotNull { raporKayitGun(it)?.let { d -> JSONObjectProxy(d) } }
        selected = selectedDay ?: raporGun(Date())
        week = monday(dayDate(selected) ?: Date())
        navigate = weeks
        callback = onDay
        loaded = true
        drawWeek()
    }

    private fun dayDate(key: String): Date? = runCatching {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { isLenient = false }.parse(key)
    }.getOrNull()
    private fun monday(d: Date): Calendar = Calendar.getInstance(if (bakimModu) bakimSaatDilimi else java.util.TimeZone.getDefault()).apply {
        time = d
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }
    private fun dateAt(offset: Int): Date = (week.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }.time
    private fun arrow(label: String, desc: String, action: () -> Unit): TextView =
        context.raporMetin(label, 26f, true).apply {
            gravity = Gravity.CENTER
            contentDescription = desc
            minHeight = context.veloraDp(48)
            setOnClickListener { action() }
        }

    private fun drawWeek() {
        if (!loaded) return
        removeAllViews()
        if (bakimModu) bakimBasligi()
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        val title = context.raporMetin(
            tarihYazi(dateAt(0), "d MMM") + " – " + tarihYazi(dateAt(6), "d MMM yyyy"), 15f, true
        )
        if (navigate) header.addView(arrow("‹", "Önceki hafta") {
            week.add(Calendar.DAY_OF_MONTH, -7); drawWeek()
        }, LayoutParams(context.veloraDp(48), -2))
        header.addView(title, LayoutParams(0, -2, 1f))
        if (navigate) header.addView(arrow("›", "Sonraki hafta") {
            val next = (week.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 7) }
            if (!next.after(monday(Date()))) { week = next; drawWeek() }
        }.apply { isEnabled = week.before(monday(Date())); alpha = if (isEnabled) 1f else .35f }, LayoutParams(context.veloraDp(48), -2))
        if (!bakimModu || navigate) addView(header)
        val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        val days = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
        val today = gunAnahtari(Date())
        for (i in 0..6) {
            val date = dateAt(i)
            val key = gunAnahtari(date)
            val count = entries.count { it.day == key }
            val bakim = if (key <= today) bakimDurumlari[key] ?: 0 else 0
            val isaret = if (bakimModu) when (bakim) {
                2 -> "✓"
                1 -> "◐"
                else -> "·"
            } else if (count > 0) "●" else "·"
            val kayitVar = if (bakimModu) bakim > 0 else count > 0
            val chosen = key == selected
            val future = key > today
            val v = context.raporMetin(days[i] + "\n" + tarihYazi(date,"d") + "\n" + isaret, 13f, chosen || kayitVar).apply {
                gravity = Gravity.CENTER
                minHeight = context.veloraDp(76)
                setTextColor(context.raporRenk(if (chosen) R.color.white else if (future) R.color.velora_muted else R.color.velora_primary))
                background = context.raporZemin(if (chosen) R.color.velora_primary else if (kayitVar) R.color.velora_sage else R.color.velora_surface, 15)
                contentDescription = tarihYazi(date, "d MMMM yyyy EEEE") + ", " +
                    if (bakimModu) when {
                        future -> "Gelecek gün"
                        bakim == 2 -> "Bakım tamamlandı"
                        bakim == 1 -> "Kısmen tamamlandı"
                        else -> "Tamamlanmadı"
                    } else if (count > 0) "$count analiz" else "Gösterilen kayıtlarda analiz yok"
                isEnabled = !future
                if (future) alpha = .5f
                setOnClickListener {
                    selected = key
                    drawWeek()
                    callback(key)
                }
            }
            row.addView(v, LayoutParams(0, -2, 1f).apply { marginStart = context.veloraDp(1); marginEnd = context.veloraDp(1) })
        }
        addView(row)
        addView(context.raporMetin(
            if (bakimModu) "✓ Tamamlandı   ◐ Kısmen   · Tamamlanmadı"
            else "● Kayıtlı cilt analizi   · Gösterilen kayıtlarda yok",
            12f, muted = true
        ))
    }
}
