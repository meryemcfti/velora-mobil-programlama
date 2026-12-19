package com.velora.app

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OturumYonlendirmeTest {

    @Test
    fun gecersizOturumGirisEkraninaYonlendirir() {

        OturumYoneticisi.oturumAc(
            "gecersiz-test-token",
            "Test"
        )

        try {
            ActivityScenario.launch(
                MainActivity::class.java
            ).use {

                onView(withId(R.id.btnProfil))
                    .perform(click())

                val bitis = SystemClock.elapsedRealtime() + 10000

                while (
                    OturumYoneticisi.oturumVarMi() &&
                    SystemClock.elapsedRealtime() < bitis
                ) {
                    SystemClock.sleep(200)
                }

                assertFalse(
                    "Oturum temizlenmedi.",
                    OturumYoneticisi.oturumVarMi()
                )

                SystemClock.sleep(1500)

                onView(withId(R.id.edtEmail))
                    .check(matches(isDisplayed()))
            }
        } finally {
            OturumYoneticisi.oturumKapat()
        }
    }
}
