package com.velora.app

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONArray

object VeloraApi {

    private const val BASE_URL = "http://127.0.0.1:8000"

    fun saglikKontrol(): JSONObject {

        val url = URL("$BASE_URL/saglik")
        val baglanti = url.openConnection() as HttpURLConnection

        try {
            baglanti.requestMethod = "GET"
            baglanti.connectTimeout = 5000
            baglanti.readTimeout = 5000

            val durumKodu = baglanti.responseCode

            if (durumKodu != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException(
                    "HTTP hata kodu: $durumKodu"
                )
            }

            val yanit = baglanti.inputStream.bufferedReader().use { it.readText() }

            return JSONObject(yanit)

        } finally {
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
        context: Context, uri: Uri
    ): JSONObject {

        return fotografGonder(
            context, uri, "/ocr"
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
            baglanti.requestMethod = "POST"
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

            if (durumKodu !in 200..299) {
                val hata = baglanti.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }

                throw IllegalStateException(
                    "HTTP hata kodu: $durumKodu - $hata"
                )
            }

            val yanit = baglanti.inputStream
                .bufferedReader()
                .use { it.readText() }

            return JSONObject(yanit)

        } finally {
            baglanti.disconnect()
        }
    }
    private fun fotografGonder(
        context: Context, uri: Uri, endpoint: String
    ): JSONObject {

        val boundary = UUID.randomUUID().toString()

        val url = URL("$BASE_URL$endpoint")
        val baglanti = url.openConnection() as HttpURLConnection

        try {
            baglanti.requestMethod = "POST"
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

            if (durumKodu !in 200..299) {

                val hata = baglanti.errorStream?.bufferedReader()?.use { it.readText() }

                throw IllegalStateException(
                    "HTTP hata kodu: $durumKodu - $hata"
                )
            }

            val yanit = baglanti.inputStream.bufferedReader().use { it.readText() }

            return JSONObject(yanit)

        } finally {
            baglanti.disconnect()
        }
    }
}