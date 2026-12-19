package com.velora.app

import org.junit.Test
import org.junit.Assert.*
import java.io.IOException
import java.net.SocketTimeoutException

class HataYoneticisiTest {

    @Test
    fun hataliGirisMesaji() {
        assertEquals(
            "E-posta veya şifre hatalı.",
            HataYoneticisi.httpMesaji(401, false)
        )
    }

    @Test
    fun oturumSonaErdiMesaji() {
        assertEquals(
            "Oturumunuz sona erdi. Lütfen tekrar giriş yapın.",
            HataYoneticisi.httpMesaji(401, true)
        )
    }

    @Test
    fun yetkisizIslemMesaji() {
        assertEquals(
            "Bu işlem için yetkiniz bulunmuyor.",
            HataYoneticisi.httpMesaji(403)
        )
    }

    @Test
    fun tekrarEdenKayitMesaji() {
        assertEquals(
            "Bu kayıt zaten mevcut.",
            HataYoneticisi.httpMesaji(409)
        )
    }

    @Test
    fun dosyaBoyutuMesaji() {
        assertEquals(
            "Dosya boyutu izin verilen sınırı aşıyor.",
            HataYoneticisi.httpMesaji(413)
        )
    }

    @Test
    fun desteklenmeyenDosyaMesaji() {
        assertEquals(
            "Desteklenmeyen dosya biçimi.",
            HataYoneticisi.httpMesaji(415)
        )
    }

    @Test
    fun gecersizVeriMesaji() {
        assertEquals(
            "Lütfen girdiğiniz bilgileri kontrol edin.",
            HataYoneticisi.httpMesaji(422)
        )
    }

    @Test
    fun sunucuHatasiMesaji() {
        for (kod in 500..599) {
            assertEquals(
                "Sunucuda geçici bir sorun oluştu.",
                HataYoneticisi.httpMesaji(kod)
            )
        }
    }

    @Test
    fun zamanAsimiMesaji() {
        assertEquals(
            "İşlem beklenenden uzun sürdü. Lütfen tekrar deneyin.",
            HataYoneticisi.mesaj(SocketTimeoutException())
        )
    }

    @Test
    fun baglantiHatasiMesaji() {
        assertEquals(
            "Sunucuya bağlanılamadı. Bağlantınızı kontrol edin.",
            HataYoneticisi.mesaj(IOException())
        )
    }

    @Test
    fun teknikHataDetaylariGizlenir() {
        val hata = IllegalStateException(
            "TEST_SECRET_TOKEN_PASSWORD"
        )

        val mesaj = HataYoneticisi.mesaj(hata)

        assertFalse(mesaj.contains("TEST_SECRET"))
        assertEquals(
            "Beklenmeyen bir sorun oluştu. Lütfen tekrar deneyin.",
            mesaj
        )
    }

    @Test
    fun ozelHataKoduKorunur() {
        val hata = VeloraHata(
            409,
            HataYoneticisi.httpMesaji(409)
        )

        assertEquals(409, hata.kod)
        assertEquals(
            "Bu kayıt zaten mevcut.",
            HataYoneticisi.mesaj(hata)
        )
    }
}
