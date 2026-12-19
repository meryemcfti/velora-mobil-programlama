package com.velora.app

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class OturumYoneticisiTest {

    @Before
    fun hazirlik() {
        OturumYoneticisi.oturumKapat()
    }

    @After
    fun temizle() {
        OturumYoneticisi.oturumKapat()
    }

    @Test
    fun baslangictaOturumKapali() {
        assertFalse(OturumYoneticisi.oturumVarMi())
        assertNull(OturumYoneticisi.tokenGetir())
    }

    @Test
    fun oturumAcildigindaTokenSaklanir() {
        OturumYoneticisi.oturumAc("test-token", "Test")
        assertTrue(OturumYoneticisi.oturumVarMi())
        assertEquals("test-token", OturumYoneticisi.tokenGetir())
    }

    @Test
    fun kullaniciAdiDogruSaklanir() {
        OturumYoneticisi.oturumAc("test-token", "Meryem")
        assertEquals("Meryem", OturumYoneticisi.kullaniciAdi)
    }

    @Test
    fun oturumKapatilincaBilgilerTemizlenir() {
        OturumYoneticisi.oturumAc("test-token", "Test")
        OturumYoneticisi.oturumKapat()

        assertFalse(OturumYoneticisi.oturumVarMi())
        assertNull(OturumYoneticisi.tokenGetir())
        assertEquals("", OturumYoneticisi.kullaniciAdi)
    }

    @Test
    fun gecersizTokenOturumuKapatir() {
        OturumYoneticisi.oturumAc("eski-token", "Test")
        OturumYoneticisi.gecersizOturumuKapat("eski-token")

        assertFalse(OturumYoneticisi.oturumVarMi())
    }

    @Test
    fun eskiIstekYeniOturumuKapatamaz() {
        OturumYoneticisi.oturumAc("eski-token", "Eski")
        OturumYoneticisi.oturumAc("yeni-token", "Yeni")

        OturumYoneticisi.gecersizOturumuKapat("eski-token")

        assertTrue(OturumYoneticisi.oturumVarMi())
        assertEquals("yeni-token", OturumYoneticisi.tokenGetir())
        assertEquals("Yeni", OturumYoneticisi.kullaniciAdi)
    }

    @Test
    fun nullIstekTokeniOturumuKapatamaz() {
        OturumYoneticisi.oturumAc("test-token", "Test")
        OturumYoneticisi.gecersizOturumuKapat(null)

        assertTrue(OturumYoneticisi.oturumVarMi())
    }

    @Test
    fun bosTokenGecerliOturumDegildir() {
        OturumYoneticisi.oturumAc("", "Test")
        assertFalse(OturumYoneticisi.oturumVarMi())
    }
}
