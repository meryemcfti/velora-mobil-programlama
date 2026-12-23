package com.velora.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog

class VeloraMiniSohbet(private val ekran: MainActivity) {

    private val yesil = Color.parseColor("#526D5B")
    private val acik = Color.parseColor("#E3EBDF")
    private val zemin = Color.parseColor("#FAF8F3")
    private val yazi = Color.parseColor("#26382E")

    private fun dp(n: Int) =
        (n * ekran.resources.displayMetrics.density).toInt()

    private fun kutu(renk: Int, yaricap: Int) =
        GradientDrawable().apply {
            setColor(renk)
            cornerRadius = dp(yaricap).toFloat()
        }

    private fun metin(deger: String, boyut: Float) =
        TextView(ekran).apply {
            text = deger
            textSize = boyut
            setTextColor(yazi)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }

    private fun buton(deger: String) =
        Button(ekran).apply {
            text = deger
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = kutu(yesil, 20)
        }

    private var aktifPencere: AlertDialog? = null

    fun kapat() {
        aktifPencere?.dismiss()
        aktifPencere = null
    }

    fun ac(konu: String = "", kapaninca: () -> Unit = {}) {
        if (ekran.isFinishing || ekran.isDestroyed ||
            !OturumYoneticisi.oturumVarMi()) return

        val token = OturumYoneticisi.tokenGetir()

        val ana = LinearLayout(ekran).apply {
            orientation = LinearLayout.VERTICAL
            background = kutu(zemin, 24)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val ust = LinearLayout(ekran).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val baslik = metin("Velora AI", 22f).apply {
            setTypeface(null, Typeface.BOLD)
        }

        ust.addView(baslik,
            LinearLayout.LayoutParams(0, -2, 1f))

        val genislet = buton("Tam ekran")
        val kapat = buton("×")

        kapat.contentDescription = "Sohbeti kapat"

        genislet.apply {
            textSize = 12f
            setTextColor(yesil)
            background = kutu(acik, 16)
            setPadding(dp(12), 0, dp(12), 0)
            minWidth = 0
            minimumWidth = 0
        }

        ust.addView(genislet,
            LinearLayout.LayoutParams(-2, dp(48)).apply {
                marginStart = dp(8)
            })
        kapat.apply {
            textSize = 24f
            setTextColor(yesil)
            background = kutu(Color.parseColor("#F0F1EC"), 16)
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
        }

        ust.addView(kapat,
            LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                marginStart = dp(8)
            })
        ana.addView(ust)

        ana.addView(metin("Kişisel bakım asistanın", 12f))

        val kaydirma = ScrollView(ekran)
        val mesajlar = LinearLayout(ekran).apply {
            orientation = LinearLayout.VERTICAL
        }

        kaydirma.addView(mesajlar)

        val sohbetYuksekligi =
            (ekran.resources.configuration.screenHeightDp / 3)
                .coerceIn(120, 320)

        ana.addView(kaydirma,
            LinearLayout.LayoutParams(-1, dp(sohbetYuksekligi)))

        fun mesajEkle(icerik: String, kullanici: Boolean) {
            val balon = metin(icerik, 14f).apply {
                background = kutu(
                    if (kullanici) yesil else acik, 18
                )
                if (kullanici) setTextColor(Color.WHITE)
                setTextIsSelectable(true)
            }

            mesajlar.addView(balon,
                LinearLayout.LayoutParams(-2, -2).apply {
                    gravity = if (kullanici)
                        Gravity.END else Gravity.START
                    bottomMargin = dp(8)
                })

            kaydirma.post {
                kaydirma.fullScroll(View.FOCUS_DOWN)
            }
        }

        mesajEkle(
            "Merhaba, ${OturumYoneticisi.kullaniciAdi}! Bugün cildin için ne yapabiliriz?",
            false
        )

        val durum = metin("Velora Care AI • Yerel model", 11f)
        ana.addView(durum)

        val satir = LinearLayout(ekran).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val soru = EditText(ekran).apply {
            hint = "Velora AI'ya sor..."
            textSize = 14f
            maxLines = 3
            setText(konu)
            setSelection(length())
            filters = arrayOf(InputFilter.LengthFilter(1500))
        }

        val gonder = buton("↑").apply {
            contentDescription = "Mesaj gönder"
        }

        soru.apply {
            background = kutu(Color.WHITE, 18).apply {
                setStroke(dp(1), Color.parseColor("#DCE5D9"))
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(48)
            setTextColor(yazi)
            setHintTextColor(Color.parseColor("#78847B"))
        }

        satir.addView(soru,
            LinearLayout.LayoutParams(0, -2, 1f))

        gonder.apply {
            background = kutu(yesil, 26)
            textSize = 23f
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
        }

        satir.addView(gonder,
            LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                marginStart = dp(10)
            })
        ana.addView(satir)

        ana.addView(metin(
            "Bakım önerileri tıbbi teşhis değildir.", 11f
        ))

        val pencere = AlertDialog.Builder(ekran)
            .setView(ana)
            .create()

        kapat.setOnClickListener { pencere.dismiss() }

        genislet.setOnClickListener {
            pencere.dismiss()
            ekran.startActivity(
                Intent(ekran, VeloraSohbetActivity::class.java)
            )
        }

        gonder.setOnClickListener {
            val mesaj = soru.text.toString().trim()

            if (mesaj.isBlank()) {
                soru.error = "Bir soru yazın."
                return@setOnClickListener
            }

            if (token != OturumYoneticisi.tokenGetir()) {
                pencere.dismiss()
                return@setOnClickListener
            }

            mesajEkle(mesaj, true)
            soru.text.clear()
            gonder.isEnabled = false
            durum.text = "Yanıt hazırlanıyor..."

            Thread {
                if (token != OturumYoneticisi.tokenGetir()) {
                    ekran.runOnUiThread {
                        pencere.dismiss()
                    }
                    return@Thread
                }

                val cevap = try {
                    VeloraApi.aiBakimSor(
                        mesaj, false, false
                    ).optString("cevap")
                        .replace("**", "")
                        .ifBlank { "Yanıt alınamadı." }
                } catch (e: Exception) {
                    "Yanıt alınamadı. Lütfen tekrar deneyin."
                }

                ekran.runOnUiThread {
                    if (!ekran.isFinishing &&
                        !ekran.isDestroyed &&
                        pencere.isShowing &&
                        token == OturumYoneticisi.tokenGetir()) {

                        mesajEkle(cevap, false)

                        VeloraSohbetYonlendirme.hedefBul(mesaj)?.let { hedef ->

                            mesajEkle(
                                "İstersen ilgili ekrana birlikte geçebiliriz.",
                                false
                            )

                            val yonlendir = buton(hedef.baslik).apply {
                                minHeight = dp(52)
                                textSize = 14f
                                setPadding(dp(16), dp(10), dp(16), dp(10))
                            }

                            yonlendir.setOnClickListener {
                                if (token == OturumYoneticisi.tokenGetir() &&
                                    !ekran.isFinishing &&
                                    !ekran.isDestroyed) {

                                    pencere.dismiss()

                                    ekran.startActivity(
                                        Intent(ekran, hedef.ekran)
                                    )
                                }
                            }

                            mesajlar.addView(
                                yonlendir,
                                LinearLayout.LayoutParams(-1, -2).apply {
                                    topMargin = dp(6)
                                    bottomMargin = dp(16)
                                }
                            )

                            kaydirma.post {
                                kaydirma.fullScroll(View.FOCUS_DOWN)
                            }
                        }
                        gonder.isEnabled = true
                        durum.text = "Velora Care AI • Yerel model"
                    }
                }
            }.start()
        }

        aktifPencere = pencere

        pencere.setOnDismissListener {
            aktifPencere = null
            kapaninca()
        }
        pencere.show()

        pencere.window?.apply {
            setBackgroundDrawableResource(
                android.R.color.transparent
            )
            setGravity(Gravity.BOTTOM or Gravity.END)
            setLayout(
                dp((ekran.resources.configuration.screenWidthDp - 24)
                    .coerceAtMost(420)),
                -2
            )
            setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )
        }
    }
}
