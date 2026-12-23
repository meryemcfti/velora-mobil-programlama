package com.velora.app

import android.app.Activity
import java.util.Locale

object VeloraSohbetYonlendirme {

    data class Hedef(
        val baslik: String,
        val ekran: Class<out Activity>
    )

    fun hedefBul(mesaj: String): Hedef? {

        val m = mesaj.lowercase(Locale.forLanguageTag("tr-TR"))

        fun varMi(vararg kelimeler: String): Boolean =
            kelimeler.any { m.contains(it) }

        return when {

            varMi("hatırlat", "bildirim", "alarm") ->
                Hedef("Hatırlatma için rutin seç",
                    RutinlerActivity::class.java)

            varMi("takvim", "tamamladığım", "rutinlerim") ->
                Hedef("Bakım takvimini aç",
                    RutinlerActivity::class.java)

            varMi("geçmiş", "önceki analiz", "eski analiz") ->
                Hedef("Analiz geçmişini aç",
                    GecmisActivity::class.java)

            varMi("cilt gelişim", "cildimdeki değişim",
                "cildimin gelişim") ->
                Hedef("Cilt gelişimini aç",
                    CiltGelisimiActivity::class.java)

            varMi("alerji", "alerjim", "filtre",
                "kaçınmak istediğim") ->
                Hedef("Kişisel filtreleri aç",
                    FiltrelerActivity::class.java)

            varMi("koleksiyon", "ürünlerim", "ürün ekle") ->
                Hedef("Koleksiyonunu aç",
                    KoleksiyonActivity::class.java)

            varMi("içerik analiz", "içeriğini incele", "içeriğini incelemek",
                "barkod", "etiket", "inci") ->
                Hedef("İçerik analizini aç",
                    IcerikAnaliziActivity::class.java)

            varMi("cilt analiz", "cildimi analiz",
                "yüz analizi") ->
                Hedef("Cilt analizini aç",
                    CiltAnaliziActivity::class.java)

            varMi("rutin", "bakım önerisi", "bakım planı") ->
                Hedef("Bakım asistanını aç",
                    BakimAsistaniActivity::class.java)

            varMi("cilt profil", "cilt tipimi") ->
                Hedef("Cilt profilini aç",
                    CiltProfiliActivity::class.java)

            else -> null
        }
    }
}
