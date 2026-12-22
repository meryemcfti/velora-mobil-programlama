package com.velora.app

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

class VeloraSohbetActivity : GuvenliActivity() {

    private lateinit var mesajlar: LinearLayout
    private lateinit var kaydirma: ScrollView
    private lateinit var soru: EditText
    private lateinit var gonder: Button
    private lateinit var yeni: Button
    private lateinit var gemini: CheckBox
    private lateinit var profil: CheckBox
    private lateinit var durum: TextView

    private val yesil = Color.parseColor("#526D5B")
    private val acik = Color.parseColor("#E3EBDF")
    private val zemin = Color.parseColor("#FAF8F3")
    private val yazi = Color.parseColor("#26382E")

    private fun dp(n: Int) =
        (n * resources.displayMetrics.density).toInt()

    private fun icerikGenisligi(): Int =
        dp((resources.configuration.screenWidthDp - 32)
            .coerceIn(240, 680))

    private fun cerceve(renk: Int, yaricap: Int) =
        kutu(renk, yaricap).apply {
            setStroke(dp(1), Color.parseColor("#DCE5D9"))
        }

    private fun kutu(renk: Int, yaricap: Int) =
        GradientDrawable().apply {
            setColor(renk)
            cornerRadius = dp(yaricap).toFloat()
        }

    private fun metin(deger: String, boyut: Float) =
        TextView(this).apply {
            text = deger
            textSize = boyut
            setTextColor(yazi)
            setLineSpacing(dp(4).toFloat(), 1.1f)
        }

    private fun buton(deger: String) =
        Button(this).apply {
            text = deger
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = kutu(yesil, 24)
            minHeight = 0
            minimumHeight = 0
            minWidth = 0
            minimumWidth = 0
            elevation = 0f
            stateListAnimator = null
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), 0)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val ana = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(zemin)
            fitsSystemWindows = true
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val dis = FrameLayout(this).apply {
            setBackgroundColor(zemin)
            fitsSystemWindows = true
        }

        ana.fitsSystemWindows = false
        ana.setPadding(0, dp(12), 0, dp(8))

        dis.addView(ana, FrameLayout.LayoutParams(
            icerikGenisligi(), -1, Gravity.CENTER_HORIZONTAL
        ))

        setContentView(dis)

        val ust = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val geri = buton("‹").apply {
            background = kutu(zemin, 24)
            setTextColor(yesil)
            textSize = 30f
            contentDescription = "Geri"
            setOnClickListener { finish() }
        }

        ust.addView(geri, dp(48), dp(48))

        val baslik = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, dp(8), 0)
        }

        baslik.addView(metin("Velora AI", 23f).apply {
            setTypeface(null, Typeface.BOLD)
        })

        baslik.addView(metin("Kişisel bakım asistanın", 12f))

        ust.addView(baslik, LinearLayout.LayoutParams(
            0, -2, 1f
        ))

        yeni = buton("+").apply {
            background = kutu(acik, 24)
            setTextColor(yesil)
            textSize = 26f
            contentDescription = "Yeni sohbet"
            setOnClickListener { karsilama() }
        }

        ust.addView(yeni, dp(48), dp(48))
        ana.addView(ust, LinearLayout.LayoutParams(
            -1, -2
        ).apply {
            bottomMargin = dp(12)
        })

        ana.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#DCE5D9"))
        }, LinearLayout.LayoutParams(-1, dp(1)))

        kaydirma = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        mesajlar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(20), 0, dp(16))
        }

        kaydirma.addView(mesajlar)
        ana.addView(kaydirma, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        val alt = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cerceve(Color.WHITE, 24)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        gemini = CheckBox(this).apply {
            text = "Gemini kullan • Mesaj Google'a gönderilir"
            textSize = 12f
            isChecked = false
        }

        profil = CheckBox(this).apply {
            text = "Cilt profilimi ve filtrelerimi kullan"
            textSize = 12f
            isChecked = false
        }



        durum = metin("Velora Care AI • Yerel model", 12f)


        gemini.setOnCheckedChangeListener { _, secili ->
            durum.text = if (secili)
                "Google Gemini • Harici servis"
            else "Velora Care AI • Yerel model"
        }

        val yazma = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        soru = EditText(this).apply {
            hint = "Velora AI ile sohbet et..."
            textSize = 15f
            setTextColor(yazi)
            minHeight = dp(48)
            includeFontPadding = false
            minLines = 1
            maxLines = 4
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            background = kutu(zemin, 18)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            filters = arrayOf(
                android.text.InputFilter.LengthFilter(1500)
            )
        }

        yazma.addView(soru, LinearLayout.LayoutParams(
            0, -2, 1f
        ))

        gonder = buton("↑").apply {
            contentDescription = "Mesaj gönder"
            textSize = 24f
            setOnClickListener { mesajGonder() }
        }

        yazma.addView(gonder, LinearLayout.LayoutParams(
            dp(48), dp(48)
        ).apply { marginStart = dp(8) })

        alt.addView(yazma)

        val araclar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val model = buton("Velora AI  ▾").apply {
            background = kutu(acik, 22)
            setTextColor(yesil)
            textSize = 12f
        }

        model.setOnClickListener {
            if (!gonder.isEnabled) return@setOnClickListener

            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Yapay zekâ modeli")
                .setItems(arrayOf(
                    "Velora Care AI",
                    "Google Gemini"
                )) { _, secim ->
                    if (secim == 0) {
                        gemini.isChecked = false
                        model.text = "Velora AI  ▾"
                    } else {
                        androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Gemini kullanım izni")
                            .setMessage("Mesajınız Google servisine gönderilir. Profil paylaşımı açıksa profil bağlamı da gönderilebilir.")
                            .setNegativeButton("Vazgeç", null)
                            .setPositiveButton("Onaylıyorum") { _, _ ->
                                gemini.isChecked = true
                                model.text = "Gemini  ▾"
                            }.show()
                    }
                }.show()
        }

        araclar.setPadding(0, dp(8), 0, 0)
        araclar.addView(model, LinearLayout.LayoutParams(
            -2, dp(40)
        ))
        araclar.addView(Space(this),
            LinearLayout.LayoutParams(0, 1, 1f))

        val kisisellestir = buton("Kişiselleştir").apply {
            background = kutu(zemin, 22)
            setTextColor(yesil)
            textSize = 12f
            setOnClickListener {
                if (gonder.isEnabled) {
                    androidx.appcompat.app.AlertDialog.Builder(
                        this@VeloraSohbetActivity
                    )
                        .setTitle("Kişiselleştirme")
                        .setMessage(
                            if (profil.isChecked)
                                "Profil paylaşımı açık."
                            else "Profil paylaşımı kapalı."
                        )
                        .setNegativeButton("Kapat") { _, _ ->
                            profil.isChecked = false
                            text = "Kişiselleştir"
                        }
                        .setPositiveButton("Etkinleştir") { _, _ ->
                            profil.isChecked = true
                            text = "Profil açık"
                        }.show()
                }
            }
        }

        araclar.addView(kisisellestir,
            LinearLayout.LayoutParams(-2, dp(40)))

        alt.addView(araclar)
        ana.addView(alt)

        ana.addView(metin(
            "Bakım önerileri tıbbi teşhis değildir.", 11f
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })

        karsilama()
    }

    private fun karsilama() {
        mesajlar.removeAllViews()
        mesajlar.gravity = Gravity.CENTER_VERTICAL
        soru.text.clear()

        mesajlar.addView(ImageView(this).apply {
            setImageResource(R.drawable.velora_ai_maske)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = kutu(acik, 48)
        }, LinearLayout.LayoutParams(
            dp(72), dp(72)
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        })

        mesajlar.addView(metin(
            "Bugün cildin için ne yapabiliriz?", 24f
        ).apply {
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(18), 0, dp(12))
        })

        mesajlar.addView(metin(
            "Cildini tanı, bakımını kişiselleştir.", 14f
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), 0, dp(12), dp(20))
        })

        val kartlar = listOf(
            Triple("☀", "Sabah rutini",
                "Sabah bakım rutinim nasıl olmalı?"),
            Triple("◎", "Gözenek bakımı",
                "Gözenek görünümü için ne yapabilirim?"),
            Triple("◇", "Nemlendirme",
                "Cildimi nasıl nemlendirebilirim?"),
            Triple("☾", "Akşam rutini",
                "Akşam bakım rutinim nasıl olmalı?")
        )

        kartlar.chunked(2).forEach { grup ->
            val satir = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            grup.forEachIndexed { i, kart ->
                val kartView = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = cerceve(Color.WHITE, 20)
                    setPadding(dp(14), dp(12), dp(14), dp(12))

                    addView(metin(kart.first, 24f).apply {
                        setTextColor(yesil)
                    })

                    addView(metin(kart.second, 15f).apply {
                        setTypeface(null, Typeface.BOLD)
                    })

                    addView(metin(kart.third, 12f).apply {
                        setTextColor(yesil)
                        setPadding(0, dp(4), 0, 0)
                    })

                    setOnClickListener {
                        soru.setText(kart.third)
                        soru.setSelection(soru.length())
                    }
                }

                satir.addView(kartView,
                    LinearLayout.LayoutParams(0, -1, 1f).apply {
                        if (i == 0) marginEnd = dp(10)
                    })
            }

            mesajlar.addView(satir,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(10)
                })
        }
    }


    private fun mesajEkle(
        icerik: String,
        kullanici: Boolean,
        kaynak: String = "Velora AI"
    ) {
        val satir = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (kullanici) Gravity.END else Gravity.START
            setPadding(0, dp(8), 0, dp(12))
        }

        if (!kullanici) {
            satir.addView(metin("✦ $kaynak", 13f).apply {
                setTextColor(yesil)
                setTypeface(null, Typeface.BOLD)
            })
        }

        val balon = metin(icerik, 16f).apply {
            setTextIsSelectable(true)
            maxWidth = (icerikGenisligi() *
                (if (kullanici) 0.78 else 0.94)).toInt()
            background = kutu(
                if (kullanici) acik else zemin, 22
            )
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        satir.addView(balon)

        if (!kullanici) {
            satir.addView(metin("Kopyala", 12f).apply {
                setTextColor(yesil)
                setPadding(dp(14), dp(6), dp(14), dp(8))
                setOnClickListener {
                    val pano = getSystemService(
                        Context.CLIPBOARD_SERVICE
                    ) as ClipboardManager
                    pano.setPrimaryClip(
                        ClipData.newPlainText("Velora AI", icerik)
                    )
                    Toast.makeText(
                        this@VeloraSohbetActivity,
                        "Yanıt kopyalandı",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
        }

        mesajlar.addView(satir)
        kaydirma.post { kaydirma.fullScroll(View.FOCUS_DOWN) }
    }

    private fun mesajGonder() {
        val mesaj = soru.text.toString().trim()

        if (mesaj.isBlank()) {
            soru.error = "Bir soru yazın."
            return
        }

        val harici = gemini.isChecked
        val profilOnayi = profil.isChecked

        if (mesajlar.getChildAt(0) is ImageView) {
            mesajlar.removeAllViews()
        }

        mesajlar.gravity = Gravity.TOP
        mesajEkle(mesaj, true)
        soru.text.clear()

        gonder.isEnabled = false
        gonder.text = "…"
        yeni.isEnabled = false
        gemini.isEnabled = false
        profil.isEnabled = false
        durum.text = "Velora AI yanıt hazırlıyor..."

        val bekleme = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(12), dp(8), dp(12))

            addView(ProgressBar(this@VeloraSohbetActivity).apply {
                indeterminateTintList =
                    android.content.res.ColorStateList.valueOf(yesil)
            }, LinearLayout.LayoutParams(dp(22), dp(22)))

            addView(metin("Yanıt hazırlanıyor...", 13f).apply {
                setTextColor(yesil)
                setPadding(dp(10), 0, 0, 0)
            })
        }

        mesajlar.addView(bekleme)
        kaydirma.post { kaydirma.fullScroll(View.FOCUS_DOWN) }

        Thread {
            try {
                val sonuc = VeloraApi.aiBakimSor(
                    mesaj, profilOnayi, harici
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed &&
                        OturumYoneticisi.oturumVarMi()) {
                        mesajlar.removeView(bekleme)
                        mesajEkle(
                            sonuc.optString("cevap").replace("**", ""),
                            false,
                            if (harici) "Google Gemini" else "Velora Care AI"
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed &&
                        OturumYoneticisi.oturumVarMi()) {
                        mesajlar.removeView(bekleme)
                        mesajEkle(
                            "Yanıt alınamadı. Lütfen tekrar deneyin.",
                            false
                        )
                    }
                }
            } finally {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        mesajlar.removeView(bekleme)
                        gonder.isEnabled = true
                    gonder.text = "↑"
                        yeni.isEnabled = true
                        gemini.isEnabled = true
                        profil.isEnabled = true
                        durum.text = if (harici)
                            "Google Gemini • Harici servis"
                        else "Velora Care AI • Yerel model"
                    }
                }
            }
        }.start()
    }
}
