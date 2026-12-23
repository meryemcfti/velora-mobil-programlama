package com.velora.app

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.*
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AlertDialog

class VeloraTarama(private val ekran: Activity) {

    enum class Mod { CILT, OCR, ICERIK }

    private val handler = Handler(Looper.getMainLooper())
    private var dialog: AlertDialog? = null
    private var animator: ValueAnimator? = null
    private var baslangic = 0L

    private fun dp(n: Int) =
        (n * ekran.resources.displayMetrics.density).toInt()

    private fun renk(hex: String) = Color.parseColor(hex)

    private fun zemin(hex: String, radius: Int) =
        GradientDrawable().apply {
            setColor(renk(hex))
            cornerRadius = dp(radius).toFloat()
        }

    private fun metin(
        yazi: String,
        boyut: Float,
        font: Int,
        renkHex: String
    ) = TextView(ekran).apply {
        text = yazi
        textSize = boyut
        typeface = ResourcesCompat.getFont(ekran, font)
        setTextColor(renk(renkHex))
        gravity = Gravity.CENTER
        includeFontPadding = false
    }

    private inner class TaramaEfekti(
        private val mod: Mod
    ) : View(ekran) {

        var ilerleme = 0f
        private val boya = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val w = width.toFloat()
            val h = height.toFloat()

            if (w <= 0 || h <= 0) return

            boya.shader = null
            boya.style = Paint.Style.FILL
            boya.color = Color.argb(45, 20, 43, 30)
            canvas.drawRect(0f, 0f, w, h, boya)

            val y = h * (.06f + ilerleme * .88f)
            val parlak = renk("#B8FFD7")

            boya.shader = LinearGradient(
                0f, y - dp(42), 0f, y,
                intArrayOf(Color.TRANSPARENT, Color.argb(85, 155, 255, 197)),
                null, Shader.TileMode.CLAMP
            )

            canvas.drawRect(0f, y - dp(42), w, y, boya)
            boya.shader = null

            boya.strokeWidth = dp(2).toFloat()
            boya.color = parlak
            canvas.drawLine(0f, y, w, y, boya)

            boya.style = Paint.Style.STROKE
            boya.strokeWidth = dp(2).toFloat()

            val m = dp(14).toFloat()
            val k = dp(22).toFloat()

            for (sx in listOf(-1, 1)) {
                for (sy in listOf(-1, 1)) {
                    val x = if (sx == 1) m else w - m
                    val yy = if (sy == 1) m else h - m
                    canvas.drawLine(x, yy, x + sx * k, yy, boya)
                    canvas.drawLine(x, yy, x, yy + sy * k, boya)
                }
            }

            boya.strokeWidth = dp(1).toFloat()
            boya.color = Color.argb(125, 184, 255, 215)

            when (mod) {
                Mod.CILT -> {
                    val noktalar = listOf(
                        .28f to .32f, .40f to .27f,
                        .60f to .27f, .72f to .32f,
                        .32f to .46f, .50f to .43f,
                        .68f to .46f, .50f to .58f,
                        .32f to .65f, .68f to .65f,
                        .50f to .81f
                    )

                    val baglar = listOf(
                        0 to 1, 1 to 2, 2 to 3,
                        0 to 4, 1 to 4, 1 to 5,
                        2 to 5, 2 to 6, 3 to 6,
                        4 to 5, 5 to 6, 4 to 7,
                        5 to 7, 6 to 7, 4 to 8,
                        6 to 9, 7 to 8, 7 to 9,
                        8 to 10, 9 to 10, 7 to 10
                    )

                    baglar.forEach { (a, b) ->
                        val p = noktalar[a]
                        val q = noktalar[b]
                        canvas.drawLine(
                            p.first * w, p.second * h,
                            q.first * w, q.second * h, boya
                        )
                    }

                    boya.style = Paint.Style.FILL
                    boya.color = parlak

                    noktalar.forEach { (x, yy) ->
                        canvas.drawCircle(
                            x * w, yy * h,
                            dp(2).toFloat(), boya
                        )
                    }
                }

                Mod.OCR -> {
                    for (i in 0 until 7) {
                        val yy = h * (.22f + i * .085f)
                        val sag = if (i % 3 == 0) .69f else .84f

                        boya.style = Paint.Style.FILL
                        boya.color = Color.argb(28, 184, 255, 215)

                        val rect = RectF(
                            w * .16f, yy,
                            w * sag, yy + h * .045f
                        )

                        canvas.drawRoundRect(rect, 3f, 3f, boya)

                        boya.style = Paint.Style.STROKE
                        boya.color = Color.argb(140, 184, 255, 215)
                        canvas.drawRoundRect(rect, 3f, 3f, boya)
                    }
                }

                Mod.ICERIK -> {
                    for (i in 0 until 5) {
                        val yy = h * (.18f + i * .15f)

                        canvas.drawRoundRect(
                            RectF(
                                w * .14f, yy,
                                w * .86f, yy + h * .085f
                            ),
                            dp(8).toFloat(),
                            dp(8).toFloat(), boya
                        )

                        canvas.drawLine(
                            w * .23f, yy + h * .042f,
                            w * .65f, yy + h * .042f, boya
                        )

                        canvas.drawCircle(
                            w * .77f, yy + h * .042f,
                            dp(4).toFloat(), boya
                        )
                    }
                }
            }
        }
    }

    fun baslat(mod: Mod, kaynak: ImageView? = null) {
        kapat()

        if (ekran.isFinishing || ekran.isDestroyed) return

        val kart = LinearLayout(ekran).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = zemin("#FFFCF7", 26)
            setPadding(dp(22), dp(22), dp(22), dp(20))
        }

        kart.addView(metin(
            "velora.", 32f,
            R.font.velora_editorial, "#364B3B"
        ))

        val etiket = when (mod) {
            Mod.CILT -> "CİLT ANALİZİ"
            Mod.OCR -> "ETİKET TARAMASI"
            Mod.ICERIK -> "İÇERİK ANALİZİ"
        }

        kart.addView(metin(
            etiket, 11f,
            R.font.velora_inter_bold, "#62695E"
        ).apply {
            letterSpacing = .15f
            setPadding(0, dp(8), 0, dp(18))
        })

        val panel = FrameLayout(ekran).apply {
            background = zemin("#17271F", 20)
            clipToOutline = true
        }

        val foto = ImageView(ekran).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER

            if (mod != Mod.ICERIK) {
                setImageDrawable(kaynak?.drawable)
            }

            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        panel.addView(foto, FrameLayout.LayoutParams(-1, -1))

        val efekt = TaramaEfekti(mod)
        panel.addView(efekt, FrameLayout.LayoutParams(-1, -1))

        kart.addView(
            panel,
            LinearLayout.LayoutParams(
                -1,
                dp((ekran.resources.configuration.screenHeightDp / 3)
                    .coerceIn(130, 320))
            )
        )

        val baslik = when (mod) {
            Mod.CILT -> "Cildini inceliyoruz."
            Mod.OCR -> "İçerikleri okuyoruz."
            Mod.ICERIK -> "İçerikleri değerlendiriyoruz."
        }

        kart.addView(metin(
            baslik, 25f,
            R.font.velora_editorial, "#364B3B"
        ).apply {
            setPadding(0, dp(20), 0, dp(8))
        })

        kart.addView(metin(
            "Analiz devam ediyor, lütfen bekle.",
            14f, R.font.velora_inter_regular, "#62695E"
        ))

        val progress = ProgressBar(
            ekran, null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            isIndeterminate = true
            indeterminateTintList =
                android.content.res.ColorStateList.valueOf(
                    renk("#526D5B")
                )
        }

        kart.addView(
            progress,
            LinearLayout.LayoutParams(-1, dp(5)).apply {
                topMargin = dp(18)
                bottomMargin = dp(14)
            }
        )

        kart.addView(metin(
            "Tarama efektleri temsilidir.",
            11f, R.font.velora_inter_regular, "#62695E"
        ))

        val kaydirma = ScrollView(ekran).apply {
            isVerticalScrollBarEnabled = false
            addView(kart)
        }

        dialog = MaterialAlertDialogBuilder(ekran)
            .setView(kaydirma)
            .setCancelable(false)
            .create()

        dialog?.show()

        dialog?.window?.apply {
            setBackgroundDrawableResource(
                android.R.color.transparent
            )
            setLayout(
                minOf(
                    dp(440),
                    ekran.resources.displayMetrics.widthPixels - dp(32)
                ),
                -2
            )
        }

        baslangic = SystemClock.elapsedRealtime()

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1700L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()

            addUpdateListener {
                efekt.ilerleme = it.animatedValue as Float
                efekt.invalidate()
            }

            start()
        }
    }

    fun tamamla(basarili: Boolean, sonuc: () -> Unit) {
        val kalan = if (basarili)
            (6000L - (SystemClock.elapsedRealtime() - baslangic))
                .coerceAtLeast(0L)
        else 0L

        handler.postDelayed({
            kapat()

            if (!ekran.isFinishing && !ekran.isDestroyed) {
                sonuc()
            }
        }, kalan)
    }

    fun kapat() {
        handler.removeCallbacksAndMessages(null)
        animator?.cancel()
        animator = null
        dialog?.dismiss()
        dialog = null
    }
}
