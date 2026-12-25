package com.velora.app

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONArray

object VeloraApi {

    private val istekTokenleri =
        java.util.Collections.synchronizedMap(
            java.util.WeakHashMap<HttpURLConnection, String>()
        )


    private const val BASE_URL = "http://127.0.0.1:8000"

    fun saglikKontrol(): JSONObject {

        val url = URL("$BASE_URL/saglik")
        val baglanti = url.openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "GET"
            baglanti.connectTimeout = 5000
            baglanti.readTimeout = 5000

            val durumKodu = baglanti.responseCode

            httpKontrol(baglanti, durumKodu, false)

            val yanit = baglanti.inputStream.bufferedReader().use { it.readText() }

            return JSONObject(yanit)

        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }

    fun ciltAnalizi(
        context: Context, uri: Uri
    ): JSONObject {

        return fotografGonder(
            context, uri, "/cilt-analizi"
        )
    }

    fun ocrAnalizi(
        context: Context, uri: Uri,
        aiAktif: Boolean = false
    ): JSONObject {

        return fotografGonder(
            context, uri, "/ocr", aiAktif
        )
    }

    fun icerikAnalizi(
        metin: String,
        onaylandi: Boolean,
        filtreler: List<String> = emptyList()
    ): JSONObject {

        val veri = JSONObject().apply {
            put("metin", metin)
            put("onaylandi", onaylandi)
            put("filtreler", JSONArray(filtreler))
        }

        val url = URL("$BASE_URL/icerik-analizi")
        val baglanti = url.openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "POST"
            yetkilendir(baglanti)
            baglanti.connectTimeout = 10000
            baglanti.readTimeout = 120000
            baglanti.doOutput = true

            baglanti.setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )

            baglanti.outputStream.use { cikti ->
                cikti.write(
                    veri.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val durumKodu = baglanti.responseCode

            httpKontrol(baglanti, durumKodu)

            val yanit = baglanti.inputStream
                .bufferedReader()
                .use { it.readText() }

            return JSONObject(yanit)

        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }
    private fun fotografGonder(
        context: Context, uri: Uri, endpoint: String,
        aiAktif: Boolean = false
    ): JSONObject {

        val boundary = UUID.randomUUID().toString()

        val url = URL("$BASE_URL$endpoint")
        val baglanti = url.openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "POST"
            yetkilendir(baglanti)
            baglanti.connectTimeout = 10000
            baglanti.readTimeout = 120000
            baglanti.doOutput = true

            baglanti.setRequestProperty(
                "Content-Type", "multipart/form-data; boundary=$boundary"
            )

            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"

            baglanti.outputStream.use { cikti ->

                val baslik =
                    "--$boundary\r\n" + "Content-Disposition: form-data; " + "name=\"dosya\"; filename=\"fotograf\"\r\n" + "Content-Type: $mimeType\r\n\r\n"

                if (endpoint == "/ocr") {
                    val aiAlani =
                        "--$boundary\r\n" +
                        "Content-Disposition: form-data; name=\"ai_aktif\"\r\n\r\n" +
                        "$aiAktif\r\n"
                    cikti.write(aiAlani.toByteArray())
                }

                cikti.write(baslik.toByteArray())

                context.contentResolver.openInputStream(uri)?.use { girdi ->
                        girdi.copyTo(cikti)
                    } ?: throw IllegalStateException(
                    "Fotoğraf okunamadı."
                )

                cikti.write(
                    "\r\n--$boundary--\r\n".toByteArray()
                )
            }

            val durumKodu = baglanti.responseCode

            httpKontrol(baglanti, durumKodu)

            val yanit = baglanti.inputStream.bufferedReader().use { it.readText() }

            return JSONObject(yanit)

        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }


    private fun httpKontrol(
        baglanti: HttpURLConnection,
        kod: Int,
        yetkili: Boolean = true
    ) {
        if (kod in 200..299) return

        if (kod == 401 && yetkili) {
            OturumYoneticisi.gecersizOturumuKapat(
                istekTokenleri[baglanti]
            )
        }

        baglanti.errorStream?.let {
            runCatching { it.close() }
        }

        throw VeloraHata(
            kod,
            HataYoneticisi.httpMesaji(kod, yetkili)
        )
    }

    private fun yetkilendir(baglanti: HttpURLConnection) {
        val token = OturumYoneticisi.tokenGetir()
            ?: throw VeloraHata(401, HataYoneticisi.httpMesaji(401))

        istekTokenleri[baglanti] = token
        baglanti.setRequestProperty(
            "Authorization", "Bearer $token"
        )
    }

    fun kayitOl(ad: String, email: String, sifre: String): JSONObject {
        val veri = JSONObject().apply {
            put("ad", ad)
            put("email", email)
            put("sifre", sifre)
        }
        return jsonIstegi("/auth/kayit", "POST", veri, false)
    }

    fun girisYap(email: String, sifre: String): JSONObject {
        val veri = JSONObject().apply {
            put("email", email)
            put("sifre", sifre)
        }

        val sonuc = jsonIstegi("/auth/giris", "POST", veri, false)

        OturumYoneticisi.oturumAc(
            sonuc.getString("access_token"),
            sonuc.getString("ad"),
            sonuc.getInt("kullanici_id")
        )

        return sonuc
    }

    fun kullaniciBilgileri(): JSONObject {
        return jsonIstegi("/auth/ben", "GET")
    }

    private fun jsonIstegi(
        endpoint: String,
        metod: String,
        veri: JSONObject? = null,
        yetkili: Boolean = true
    ): JSONObject {

        val baglanti = URL("$BASE_URL$endpoint")
            .openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = metod
            baglanti.connectTimeout = 10000
            baglanti.readTimeout =
                if (endpoint == "/bakim/ai/sohbet") 240000
                else 30000

            if (yetkili) yetkilendir(baglanti)

            if (veri != null) {
                baglanti.doOutput = true
                baglanti.setRequestProperty(
                    "Content-Type", "application/json; charset=UTF-8"
                )

                baglanti.outputStream.use {
                    it.write(veri.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val kod = baglanti.responseCode

            httpKontrol(baglanti, kod, yetkili)

            return JSONObject(
                baglanti.inputStream.bufferedReader().use { it.readText() }
            )

        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }


    fun bakimTakviminiGetir(
        baslangic: String,
        bitis: String
    ): JSONArray =
        jsonIstegi(
            "/rutinler/takvim/kayitlar?baslangic=$baslangic&bitis=$bitis",
            "GET"
        ).getJSONArray("kayitlar")

    fun bakimTamamlanmaKaydet(
        rutinId: Int,
        tarih: String,
        tamamlandi: Boolean
    ): JSONObject =
        jsonIstegi(
            "/rutinler/$rutinId/tamamlanma",
            "PUT",
            JSONObject()
                .put("bakim_tarihi", tarih)
                .put("tamamlandi", tamamlandi)
        )

    fun rutinleriGetir(): JSONArray =
        jsonIstegi("/rutinler", "GET").getJSONArray("rutinler")

    fun rutinOlustur(veri: JSONObject): JSONObject =
        jsonIstegi("/rutinler", "POST", veri)

    fun rutinGuncelle(id: Int, veri: JSONObject): JSONObject =
        jsonIstegi("/rutinler/$id", "PUT", veri)

    fun rutinSil(id: Int): JSONObject =
        jsonIstegi("/rutinler/$id", "DELETE")

    fun oneridenRutinOlustur(tip: String): JSONObject =
        jsonIstegi("/rutinler/oneriden/olustur?rutin_tipi=$tip", "POST")

    fun hatirlatmalariGetir(rutinId: Int): JSONArray =
        jsonIstegi("/rutinler/$rutinId/hatirlatmalar", "GET")
            .getJSONArray("hatirlatmalar")

    fun hatirlatmaEkle(rutinId: Int, veri: JSONObject): JSONObject =
        jsonIstegi("/rutinler/$rutinId/hatirlatmalar", "POST", veri)

    fun hatirlatmaGuncelle(
        rutinId: Int, id: Int, veri: JSONObject
    ): JSONObject =
        jsonIstegi("/rutinler/$rutinId/hatirlatmalar/$id", "PUT", veri)

    fun hatirlatmaSil(rutinId: Int, id: Int): JSONObject =
        jsonIstegi("/rutinler/$rutinId/hatirlatmalar/$id", "DELETE")

    fun aiBakimSor(
        mesaj: String,
        profilPaylasimi: Boolean,
        geminiAktif: Boolean = false
    ): JSONObject = jsonIstegi(
        if (geminiAktif) "/bakim/ai/sohbet"
        else "/bakim/yerel/sohbet",
        "POST",
        JSONObject()
            .put("mesaj", mesaj)
            .put("ai_onayi", true)
            .put("profil_paylasimi", profilPaylasimi)
    )

    fun bakimOnerileriGetir(): JSONObject {
        return jsonIstegi("/bakim/oneriler", "GET")
    }

    fun ciltProfiliGetir(): JSONObject {
        return jsonIstegi("/profil/cilt", "GET")
    }

    fun ciltProfiliKaydet(
        ciltTipi: String,
        hassasiyet: String,
        hedefler: List<String>,
        notlar: String
    ): JSONObject {
        val veri = JSONObject().apply {
            put("cilt_tipi", ciltTipi)
            put("hassasiyet", hassasiyet)
            put("cilt_hedefleri", JSONArray(hedefler))
            put("notlar", notlar)
        }

        return jsonIstegi("/profil/cilt", "PUT", veri)
    }

    fun filtreleriGetir(): JSONArray {
        val baglanti = URL("$BASE_URL/profil/filtreler")
            .openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "GET"
            baglanti.connectTimeout = 10000
            baglanti.readTimeout = 30000
            yetkilendir(baglanti)

            val kod = baglanti.responseCode

            httpKontrol(baglanti, kod)

            return JSONArray(
                baglanti.inputStream.bufferedReader().use {
                    it.readText()
                }
            )
        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }

    fun filtreEkle(icerik: String, aciklama: String): JSONObject {
        val veri = JSONObject().apply {
            put("icerik_adi", icerik)
            put("aciklama", aciklama)
        }

        return jsonIstegi("/profil/filtreler", "POST", veri)
    }

    fun filtreSil(id: Int) {
        val baglanti = URL("$BASE_URL/profil/filtreler/$id")
            .openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "DELETE"
            baglanti.connectTimeout = 10000
            baglanti.readTimeout = 30000
            yetkilendir(baglanti)

            val kod = baglanti.responseCode

            httpKontrol(baglanti, kod)
        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }

    fun analizGecmisiGetir(cilt: Boolean): JSONArray {

        val endpoint = if (cilt)
            "/gecmis/cilt" else "/gecmis/kozmetik"

        val baglanti = URL("$BASE_URL$endpoint?limit=50")
            .openConnection() as HttpURLConnection

        try {
            baglanti.instanceFollowRedirects = false
            baglanti.requestMethod = "GET"
            baglanti.connectTimeout = 10000
            baglanti.readTimeout = 30000

            yetkilendir(baglanti)

            val kod = baglanti.responseCode

            httpKontrol(baglanti, kod)

            return JSONArray(
                baglanti.inputStream.bufferedReader().use {
                    it.readText()
                }
            )

        } finally {
            istekTokenleri.remove(baglanti)
            baglanti.disconnect()
        }
    }

    fun inciAra(sorgu: String): List<String> {
        val kodlu = Uri.encode(sorgu)
        val sonuc = jsonIstegi(
            "/inci/ara?q=$kodlu&limit=10", "GET"
        )
        val dizi = sonuc.getJSONArray("sonuclar")

        return (0 until dizi.length()).map {
            dizi.getJSONObject(it).getString("inci")
        }
    }


    fun barkodSorgula(barkod: String): JSONObject {
        require(
            barkod.all { it in '0'..'9' } &&
            barkod.length in listOf(8, 12, 13, 14)
        ) {
            "Gecersiz barkod."
        }

        return jsonIstegi(
            "/urun/barkod/$barkod",
            "GET"
        )
    }


    fun ciltKarsilastir(ilkId: Int, sonId: Int): JSONObject =
        jsonIstegi(
            "/cilt-gelisimi/karsilastir?ilk_id=$ilkId&son_id=$sonId",
            "GET"
        )

    fun ciltGelisimGrafigi(bolge: String, olcum: String): JSONObject =
        jsonIstegi(
            "/cilt-gelisimi/grafik?bolge=$bolge&olcum=$olcum",
            "GET"
        )

    fun urunleriGetir(): JSONObject =
        jsonIstegi("/urunler", "GET")

    fun urunEkle(veri: JSONObject): JSONObject =
        jsonIstegi("/urunler", "POST", veri)

    fun urunGuncelle(id: Int, veri: JSONObject): JSONObject =
        jsonIstegi("/urunler/$id", "PATCH", veri)

    fun urunSil(id: Int): JSONObject =
        jsonIstegi("/urunler/$id", "DELETE")


    fun listeleriGetir(): JSONArray =
        jsonIstegi("/listeler", "GET")
            .getJSONArray("listeler")

    fun listeOlustur(veri: JSONObject): JSONObject =
        jsonIstegi("/listeler", "POST", veri)

    fun listeGetir(id: Int): JSONObject =
        jsonIstegi("/listeler/$id", "GET")

    fun listeGuncelle(id: Int, veri: JSONObject): JSONObject =
        jsonIstegi("/listeler/$id", "PUT", veri)

    fun listeSil(id: Int): JSONObject =
        jsonIstegi("/listeler/$id", "DELETE")

    fun listeyeUrunEkle(
        listeId: Int, urunId: Int
    ): JSONObject =
        jsonIstegi(
            "/listeler/$listeId/urunler",
            "POST",
            JSONObject().put("urun_id", urunId)
        )


    fun listeyeTopluUrunEkle(
        listeId: Int, urunIdleri: List<Int>
    ): JSONObject {
        require(urunIdleri.size in 1..100)
        require(urunIdleri.all { it > 0 })
        require(urunIdleri.distinct().size == urunIdleri.size)

        val dizi = org.json.JSONArray()
        urunIdleri.forEach { dizi.put(it) }

        return jsonIstegi(
            "/listeler/$listeId/urunler/toplu",
            "POST",
            JSONObject().put("urun_idleri", dizi)
        )
    }

    fun listedenUrunSil(
        listeId: Int, urunId: Int
    ): JSONObject =
        jsonIstegi(
            "/listeler/$listeId/urunler/$urunId",
            "DELETE"
        )


    fun listePaylas(id: Int): JSONObject =
        jsonIstegi("/listeler/$id/paylas", "POST")

    fun listePaylasiminiKapat(id: Int): JSONObject =
        jsonIstegi("/listeler/$id/paylas", "DELETE")

    private fun qrAnahtari(qr: String): String {
        val prefix = "velora://liste/"
        require(qr.startsWith(prefix)) {
            "Bu bir Velora liste QR kodu degil."
        }

        val anahtar = qr.removePrefix(prefix)

        require(Regex("[A-Za-z0-9_-]{43}").matches(anahtar)) {
            "Gecersiz Velora paylasim kodu."
        }

        return anahtar
    }

    fun paylasilanListeyiGetir(qr: String): JSONObject {
        val anahtar = qrAnahtari(qr)
        return jsonIstegi(
            "/listeler/paylasilan/$anahtar", "GET"
        )
    }

    fun paylasilanUrunuKaydet(
        qr: String, urunId: Int
    ): JSONObject {
        val anahtar = qrAnahtari(qr)

        return jsonIstegi(
            "/listeler/paylasilan/$anahtar/urunler/$urunId/kaydet",
            "POST"
        )
    }


    fun uyelikGetir(): JSONObject =
        jsonIstegi("/uyelik", "GET")

    fun demoOdeme(
        sonuc: String,
        plan: String = "aylik"
    ): JSONObject =
        jsonIstegi(
            "/uyelik/demo-odeme",
            "POST",
            JSONObject()
                .put("sonuc", sonuc)
                .put("plan", plan)
        )

    fun premiumIptal(): JSONObject =
        jsonIstegi("/uyelik/premium", "DELETE")

}
