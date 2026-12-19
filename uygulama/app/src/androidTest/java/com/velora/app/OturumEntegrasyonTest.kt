package com.velora.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OturumEntegrasyonTest {

    @Test
    fun gecersizTokenGercekApiTarafindanReddedilir() {

        OturumYoneticisi.oturumAc(
            "gecersiz-test-token",
            "Test"
        )

        try {
            VeloraApi.kullaniciBilgileri()
            fail("API gecersiz tokeni kabul etmemeliydi.")

        } catch (e: VeloraHata) {

            assertEquals(401, e.kod)
            assertFalse(OturumYoneticisi.oturumVarMi())
            assertNull(OturumYoneticisi.tokenGetir())
            assertEquals("", OturumYoneticisi.kullaniciAdi)

        } finally {
            OturumYoneticisi.oturumKapat()
        }
    }
}
