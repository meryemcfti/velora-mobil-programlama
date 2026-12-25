package com.velora.app

import org.json.JSONObject

object VeloraOcrDogrulama {

    enum class Durum {
        GUVENILIR,
        SUPHELI,
        GECERSIZ
    }

    data class Karar(
        val durum: Durum,
        val skor: Double?,
        val taninan: Int,
        val toplam: Int,
        val baslikVar: Boolean,
        val bolgeVar: Boolean,
        val mesaj: String
    )

    fun degerlendir(sonuc: JSONObject): Karar {

        val metin = sonuc.optString("metin", "")
        val gemini = sonuc.optBoolean("ai_kullanildi")
        val orijinal = sonuc.optString(
            "orijinal_ocr_metni", metin
        )

        val adaylar = sonuc.optJSONArray("adaylar")

        val aday = if (adaylar != null) {
            (0 until adaylar.length())
                .mapNotNull { adaylar.optJSONObject(it) }
                .firstOrNull {
                    it.optString("metin") == orijinal
                }
        } else null

        val kontrol = if (gemini)
            sonuc.optJSONObject("inci_kontrolu")
        else aday

        val skor = if (gemini) null else {
            val deger = aday?.optDouble("ocr_skoru")
                ?: sonuc.optDouble("ocr_skoru")
            deger.takeIf { it.isFinite() && it in 0.0..100.0 }
        }

        val taninan = kontrol
            ?.optInt("taninan", 0) ?: 0

        val toplam = kontrol
            ?.optJSONArray("icerikler")?.length()
            ?: 0

        val baslik = kontrol
            ?.optBoolean("baslik_bulundu") ?: false

        val bolge = sonuc.optBoolean("roi_kullanildi")

        fun karar(durum: Durum, mesaj: String) =
            Karar(
                durum, skor, taninan, toplam,
                baslik, bolge, mesaj
            )

        if (!sonuc.optBoolean("basarili") ||
            metin.isBlank() || metin == "null"
        ) {
            return karar(
                Durum.GECERSIZ,
                "İçerik listesi okunamadı."
            )
        }

        if (taninan > 0) {
            return karar(
                Durum.GUVENILIR,
                "İçerikler tanındı. Ambalajla karşılaştırarak onaylayın."
            )
        }

        val okunabilirMetin =
            metin.trim().length >= 3 &&
            metin.count { it.isLetter() } >= 3

        if (gemini || baslik || okunabilirMetin) {
            return karar(
                Durum.SUPHELI,
                "Okunan içerikler INCI sözlüğüyle doğrulanamadı. Ürün ambalajıyla karşılaştırın."
            )
        }

        return karar(
            Durum.GECERSIZ,
            "Geçerli bir kozmetik içerik listesi doğrulanamadı."
        )
    }
}
