package com.velora.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

internal val raporBolge = linkedMapOf(
    "alin" to "Alın", "burun" to "Burun", "sol_yanak" to "Sol yanak",
    "sag_yanak" to "Sağ yanak", "cene" to "Çene",
    "sol_goz_alti" to "Sol göz altı", "sag_goz_alti" to "Sağ göz altı"
)
internal val raporOlcum = linkedMapOf(
    "kizariklik" to "Kızarıklık", "sivilce" to "Sivilce görünümü",
    "gozenek" to "Gözenek görünümü", "leke" to "Leke görünümü",
    "doku" to "Cilt dokusu", "ince_cizgi" to "İnce çizgiler",
    "morluk_gorunumu" to "Göz altı morluğu", "golgelenme_gorunumu" to "Göz altı gölgelenmesi"
)
internal val raporTr = Locale.forLanguageTag("tr-TR")
internal fun JSONArray?.nesneler(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

internal fun raporAn(s: String): Date? {
    val m = Regex("""^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}:\d{2})(?:\.\d+)?(Z|[+-]\d{2}:?\d{2})?$""").matchEntire(s.trim()) ?: return null
    val z = m.groupValues[3].ifBlank { "Z" }
    val zone = if (z.length == 5) z.substring(0, 3) + ":" + z.substring(3) else z
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply { isLenient = false }
            .parse(m.groupValues[1] + "T" + m.groupValues[2] + zone)
    }.getOrNull()
}
internal fun raporTarih(d: Date?, desen: String = "d MMMM yyyy • HH:mm"): String =
    if (d == null) "Tarih bilinmiyor" else SimpleDateFormat(desen, raporTr).format(d)
internal fun raporGun(d: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
internal fun raporKayitAn(k: JSONObject): Date? = raporAn(k.optString("analiz_tarihi"))
internal fun raporKayitGun(k: JSONObject): String? = raporKayitAn(k)?.let { raporGun(it) }
internal fun JSONObject.temiz(k: String): String = optString(k, "").trim().takeUnless { it == "null" } ?: ""

internal fun Context.raporRenk(res: Int) = ContextCompat.getColor(this, res)
internal fun Context.raporZemin(res: Int, radius: Int = 18) = GradientDrawable().apply {
    setColor(raporRenk(res))
    cornerRadius = veloraDp(radius).toFloat()
}
internal fun Context.raporMetin(s: String, size: Float = 15f, bold: Boolean = false, muted: Boolean = false): TextView =
    TextView(this).apply {
        text = s
        textSize = size
        setTextColor(raporRenk(if (muted) R.color.velora_muted else R.color.velora_ink))
        typeface = ResourcesCompat.getFont(context, if (bold) R.font.velora_inter_bold else R.font.velora_inter_regular)
        setLineSpacing(veloraDp(3).toFloat(), 1f)
        setPadding(0, veloraDp(4), 0, veloraDp(4))
    }
internal fun TextView.editorial(vurgu: String? = null) {
    typeface = ResourcesCompat.getFont(context, R.font.velora_editorial)
    if (!vurgu.isNullOrEmpty()) {
        val s = text.toString()
        val i = s.lastIndexOf(vurgu)
        val italik = ResourcesCompat.getFont(context, R.font.velora_editorial_italic)
        val yesil = context.raporRenk(R.color.velora_primary)
        if (i >= 0 && italik != null) text = SpannableString(s).apply {
            setSpan(object : MetricAffectingSpan() {
                override fun updateMeasureState(tp: TextPaint) { tp.typeface = italik }
                override fun updateDrawState(tp: TextPaint) {
                    tp.typeface = italik
                    tp.color = yesil
                }
            }, i, i + vurgu.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}
internal fun Context.raporKart(parent: LinearLayout): LinearLayout = LinearLayout(this).apply {
    veloraKartDuzeni()
    parent.addView(this)
}
internal fun Context.raporBaslik(parent: LinearLayout, s: String, size: Float = 25f): TextView =
    raporMetin(s, size).apply { editorial(); parent.addView(this) }
internal fun Context.raporSatir(parent: LinearLayout, ad: String, deger: String) {
    val row = veloraBilgiSatiri(this, ad, deger)
    val chip = row.getChildAt(1) as? TextView
    val color = when (deger.lowercase(raporTr)) {
        "belirgin" -> R.color.velora_rose
        "orta" -> R.color.velora_champagne
        "ölçüm yok" -> R.color.velora_canvas
        else -> R.color.velora_sage
    }
    chip?.background = raporZemin(color, 12)
    parent.addView(row)
}
internal fun Context.raporKatlanir(parent: LinearLayout, baslik: String, alt: String, acik: Boolean = false): LinearLayout {
    val card = raporKart(parent)
    val button = veloraKartButonu(this).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        text = baslik + if (acik) "  ▴" else "  ▾"
        veloraIkincilEylem()
    }
    card.addView(button)
    if (alt.isNotBlank()) card.addView(raporMetin(alt, 13f, muted = true))
    val body = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        visibility = if (acik) View.VISIBLE else View.GONE
    }
    card.addView(body)
    button.setOnClickListener {
        val show = body.visibility != View.VISIBLE
        body.visibility = if (show) View.VISIBLE else View.GONE
        button.text = baslik + if (show) "  ▴" else "  ▾"
    }
    return body
}

internal fun raporSeviye(o: JSONObject): String {
    if (o.temiz("durum") in listOf("yetersiz_veri", "basarisiz")) return "Ölçüm yok"
    return o.temiz("seviye").ifBlank { "Ölçüm yok" }
}
internal fun raporGorunum(g: JSONObject?): List<Pair<String, List<Pair<String, String>>>> {
    if (g == null) return emptyList()
    return raporBolge.mapNotNull { (kod, ad) ->
        val b = g.optJSONObject(kod) ?: return@mapNotNull null
        val measures = raporOlcum.mapNotNull { (key, label) ->
            b.optJSONObject(key)?.let { label to raporSeviye(it) }
        }
        ad to measures
    }
}
internal fun Context.raporCilt(parent: LinearLayout, kayit: JSONObject, expanded: Boolean = false) {
    val g = raporGorunum(kayit.optJSONObject("gorunum"))
    val valid = g.count { (_, items) -> items.any { it.second != "Ölçüm yok" } }
    val summary = raporKart(parent)
    raporBaslik(summary, "Görünüm özeti")
    summary.addView(raporMetin("$valid / 7 yüz bölgesi ölçüldü.", 15f, true))
    val quality = kayit.optJSONObject("kalite")
    if (quality != null && quality.has("uygun")) {
        val q = if (quality.optBoolean("uygun")) "Analize uygun" else "Fotoğraf kalitesi yetersiz olabilir"
        raporSatir(summary, "Fotoğraf kalitesi", q)
    }
    summary.addView(raporMetin("Bölgelere dokunarak kızarıklık, doku ve diğer görünüm ölçümlerini inceleyebilirsin.", 14f, muted = true))
    if (g.isEmpty()) summary.addView(raporMetin("Bu kayıtta bölgesel veri bulunamadı.", muted = true))
    for ((index, region) in g.withIndex()) {
        val (name, ms) = region
        val known = ms.count { it.second != "Ölçüm yok" }
        val prominent = ms.filter { it.second.equals("Belirgin", ignoreCase = true) }.map { it.first }
        val subtitle = if (known == 0) "Ölçüm yok" else if (prominent.isNotEmpty())
            "Belirgin görünüm: " + prominent.joinToString(", ") else "$known ölçüm"
        val body = raporKatlanir(parent, name, subtitle, expanded && index == 0)
        if (ms.isEmpty()) body.addView(raporMetin("Bu bölge için kayıtlı ölçüm yok.", muted = true))
        for ((label, level) in ms) raporSatir(body, label, level)
    }
    parent.addView(raporMetin("Düşük, hafif, orta ve belirgin ifadeleri fotoğraftaki görünüm seviyeleridir. Işık ve çekim açısı sonuçları etkileyebilir. Tıbbi teşhis değildir; göz altı gölgelenmesi fiziksel çöküklük derinliğini göstermez.", 12f, muted = true))
}
internal fun Context.raporKozmetik(parent: LinearLayout, kayit: JSONObject) {
    val result = kayit.optJSONObject("analiz_sonucu")
    val ingredients = kayit.temiz("icerik_metni")
    val card = raporKart(parent)
    raporBaslik(card, "İçerik özeti")
    if (result != null && result.has("toplam_icerik") && result.has("taninan") && result.has("taninmayan")) {
        card.addView(veloraOzet(this, "Toplam" to result.optInt("toplam_icerik").toString(),
            "Tanınan" to result.optInt("taninan").toString(), "Tanınmayan" to result.optInt("taninmayan").toString()))
    }
    card.addView(raporMetin("Okunan içerikler", 15f, true))
    card.addView(raporMetin(ingredients.ifBlank { "Bu kayıtta içerik listesi bulunamadı." }))
    val filterCard = raporKart(parent)
    raporBaslik(filterCard, "Kişisel filtreler")
    val matches = result?.optJSONArray("kisisel_eslesmeler")
    val applied = result?.optJSONArray("uygulanan_filtreler")
    val count = if (result?.has("kisisel_eslesme_sayisi") == true) result.optInt("kisisel_eslesme_sayisi") else matches?.length()
    val title = when {
        result == null -> "Filtre sonucu kayıtlı değil"
        count != null && count > 0 -> "$count kişisel eşleşme bulundu"
        applied != null && applied.length() == 0 -> "Kişisel filtre uygulanmamış"
        count == 0 -> "Kayıtlı eşleşme bulunmadı"
        else -> "Eşleşme bilgisi kayıtlı değil"
    }
    filterCard.addView(raporMetin(title, 17f, true))
    if (applied != null && applied.length() > 0) filterCard.addView(raporMetin("Uygulanan filtreler: " + (0 until applied.length()).joinToString(", ") { applied.optString(it) }, 14f, muted = true))
    matches?.let { for (i in 0 until it.length()) {
        val item = it.optJSONObject(i)
        val name = if (item != null) item.temiz("inci").ifBlank { item.temiz("okunan_ad").ifBlank { item.temiz("ad") } } else it.optString(i)
        if (name.isNotBlank()) filterCard.addView(raporMetin("• $name"))
    } }
    result?.temiz("degerlendirme")?.takeIf { it.isNotBlank() }?.let { filterCard.addView(raporMetin(it, 14f)) }
    val details = result?.optJSONArray("sonuclar").nesneler()
    if (details.isNotEmpty()) {
        raporBaslik(parent, "İçerik detayları")
        for (o in details) {
            val name = o.temiz("inci").ifBlank { o.temiz("okunan_ad").ifBlank { "İçerik" } }
            val c = raporKart(parent)
            c.addView(raporMetin(name, 17f, true))
            o.temiz("islev").takeIf { it.isNotBlank() }?.let { c.addView(raporMetin("İşlev: $it")) }
            o.temiz("durum").takeIf { it.isNotBlank() }?.let { raporSatir(c, "Durum", it) }
            if (o.optBoolean("kisisel_eslesme")) c.addView(raporMetin("Kişisel filtrenle eşleşiyor.", 14f, true))
        }
    }
    parent.addView(raporMetin("Filtre eşleşmesinin olmaması veya bir içeriğin tanınması, ürünün herkes için güvenli ya da sana uygun olduğunu göstermez.", 12f, muted = true))
}
internal fun Context.raporDetay(kayit: JSONObject, cilt: Boolean) {
    val scroll = ScrollView(this).apply { isFillViewport = false }
    val body = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(veloraDp(16), veloraDp(12), veloraDp(16), veloraDp(12))
        setBackgroundColor(raporRenk(R.color.velora_canvas))
    }
    val container = FrameLayout(this)
    container.addView(scroll, FrameLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * 0.69f).toInt()))
    scroll.addView(body)
    raporBaslik(body, if (cilt) "Cilt görünümün" else "Ürün içeriğin", 30f)
    body.addView(raporMetin(raporTarih(raporKayitAn(kayit)), 14f, muted = true))
    if (cilt) raporCilt(body, kayit, true) else raporKozmetik(body, kayit)
    val dialog = MaterialAlertDialogBuilder(this).setView(container).setPositiveButton("Kapat", null).create()
    dialog.show()
    dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
}
