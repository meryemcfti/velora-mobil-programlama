package com.velora.app

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.button.MaterialButton

class VeloraRehber(
    private val ekran: MainActivity,
    private val kapaninca: () -> Unit
) {
    private data class Adim(
        val etiket: String,
        val baslik: String,
        val aciklama: String,
        val ikon: Int,
        val hedef: Int
    )

    private val adimlar = listOf(
        Adim(
            "BASLANGIC",
            "Velora'ya hoş geldin.",
            "Cildini tanı, ürünlerini keşfet ve sana özel bakım yolculuğuna başla.",
            R.drawable.velora_mark,
            R.id.txtHosgeldin
        ),
        Adim(
            "CILT ANALIZI",
            "Cildini keşfet.",
            "Kamera veya galeriden bir yüz fotoğrafı seç. Cildinin yedi bölgesine ait görünüm analizini incele.",
            R.drawable.velora_v2_face,
            R.id.btnCiltAnalizi
        ),
        Adim(
            "ICERIK ANALIZI",
            "İçeriğini tanı.",
            "Kozmetik ürününün etiketini fotoğrafla, içeriklerini incele ve kişisel filtrelerinle karşılaştır.",
            R.drawable.velora_v2_scan,
            R.id.btnIcerikAnalizi
        ),
        Adim(
            "KISISEL BAKIM",
            "Sana özel bir rutin.",
            "Cilt profiline ve bakım hedeflerine uygun öneriler al, sabah ve akşam rutinlerini oluştur.",
            R.drawable.velora_ic_assistant,
            R.id.btnBakimAsistani
        ),
        Adim(
            "BAKIM TAKVIMI",
            "Küçük adımlar, güzel alışkanlıklar.",
            "Günlük bakımını takip et. Rutinler ekranından bakım adımlarını ve hatırlatmalarını yönet.",
            R.drawable.velora_v2_clock,
            R.id.anaHafta
        ),
        Adim(
            "CILT GELISIMI",
            "Değişimini keşfet.",
            "Geçmiş cilt analizlerini incele ve cildinin görünümündeki değişimleri zaman içinde karşılaştır.",
            R.drawable.velora_ic_progress,
            R.id.btnCiltGelisim
        ),
        Adim(
            "KOLEKSIYONUM",
            "Bakım koleksiyonun.",
            "Kozmetik ürünlerini kaydet, koleksiyonunu düzenle ve bakım ürünlerini tek yerden yönet.",
            R.drawable.velora_ic_collection,
            R.id.btnKoleksiyon
        ),
        Adim(
            "VELORA AI",
            "Her adımda yanında.",
            "Velora AI ile bakım hakkında sohbet et, öneriler al ve ilgili ekranlara kolayca ulaş.",
            R.drawable.velora_ai_maske,
            0
        )
    )

    private val kok = ekran.findViewById<FrameLayout>(
        android.R.id.content
    )

    private val kullaniciId = OturumYoneticisi.kullaniciId

    private var katman: FrameLayout? = null
    private var sira = 0
    private var gizle = false
    private var acik = false
    private var anaIcerik: View? = null
    private var eskiErisim = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO

    private fun dp(n: Int) =
        (n * ekran.resources.displayMetrics.density).toInt()

    private fun renk(id: Int) =
        ContextCompat.getColor(ekran, id)

    private fun zemin(id: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(renk(id))
            cornerRadius = dp(radius).toFloat()
        }

    private fun metin(
        yazi: String,
        boyut: Float,
        font: Int,
        renkId: Int
    ) = TextView(ekran).apply {
        text = yazi
        textSize = boyut
        typeface = ResourcesCompat.getFont(ekran, font)
        setTextColor(renk(renkId))
        includeFontPadding = false
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun buton(yazi: String, ana: Boolean) =
        MaterialButton(ekran).apply {
            text = yazi
            textSize = 14f
            isAllCaps = false
            typeface = ResourcesCompat.getFont(
                ekran, R.font.velora_inter_bold
            )
            cornerRadius = dp(15)
            minHeight = dp(48)
            minimumWidth = 0
            backgroundTintList = ColorStateList.valueOf(
                renk(if (ana) R.color.velora_primary
                    else R.color.velora_surface)
            )
            setTextColor(
                if (ana) Color.WHITE
                else renk(R.color.velora_primary)
            )
            if (!ana) {
                strokeWidth = dp(1)
                strokeColor = ColorStateList.valueOf(
                    renk(R.color.velora_line)
                )
            }
        }

    private inner class Golge : View(ekran) {
        var hedef: RectF? = null
        private val boya = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val alan = Path().apply {
                fillType = Path.FillType.EVEN_ODD
                addRect(
                    0f, 0f, width.toFloat(),
                    height.toFloat(), Path.Direction.CW
                )
                hedef?.let {
                    addRoundRect(
                        it, dp(14).toFloat(),
                        dp(14).toFloat(), Path.Direction.CW
                    )
                }
            }

            boya.style = Paint.Style.FILL
            boya.color = Color.argb(180, 27, 37, 29)
            canvas.drawPath(alan, boya)

            hedef?.let {
                boya.style = Paint.Style.STROKE
                boya.strokeWidth = dp(2).toFloat()
                boya.color = renk(R.color.velora_sage)

                canvas.drawRoundRect(
                    it, dp(14).toFloat(),
                    dp(14).toFloat(), boya
                )
            }
        }
    }

    fun ac() {
        if (acik || ekran.isFinishing ||
            ekran.isDestroyed || kullaniciId <= 0 ||
            !OturumYoneticisi.oturumVarMi()) return

        acik = true
        sira = 0
        gizle = false

        anaIcerik = ekran.findViewById(R.id.main)
        eskiErisim = anaIcerik?.importantForAccessibility
            ?: View.IMPORTANT_FOR_ACCESSIBILITY_AUTO

        anaIcerik?.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

        val yeni = FrameLayout(ekran).apply {
            isClickable = true
            isFocusable = true
            elevation = dp(40).toFloat()
        }

        katman = yeni
        kok.addView(
            yeni, FrameLayout.LayoutParams(-1, -1)
        )

        goster()
    }

    fun kapat(tercihiKaydet: Boolean = false) {
        if (!acik) return

        acik = false

        if (tercihiKaydet && gizle) {
            VeloraRehberTercihi.birDahaGosterme(
                ekran, kullaniciId
            )
        }

        katman?.let { kok.removeView(it) }
        katman = null

        anaIcerik?.importantForAccessibility = eskiErisim
        anaIcerik = null

        kapaninca()
    }

    private fun goster() {
        val alan = katman ?: return
        val adim = adimlar[sira]
        val mevcutSira = sira

        alan.removeAllViews()

        val golge = Golge()
        alan.addView(golge, FrameLayout.LayoutParams(-1, -1))

        val kaydirma = ScrollView(ekran).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            background = zemin(R.color.velora_surface, 26)
            clipToOutline = true
            elevation = dp(8).toFloat()
        }

        val kart = LinearLayout(ekran).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }

        kaydirma.addView(kart)

        val ust = LinearLayout(ekran).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        ust.addView(
            metin(
                "velora.", 27f,
                R.font.velora_editorial,
                R.color.velora_primary
            ),
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val cik = buton("×", false).apply {
            textSize = 23f
            contentDescription = "Rehberi kapat"
            setPadding(0, 0, 0, 0)
            setOnClickListener { kapat(true) }
        }

        ust.addView(cik, dp(48), dp(48))
        kart.addView(ust)

        val ikon = ImageView(ekran).apply {
            setImageResource(adim.ikon)
            background = zemin(R.color.velora_sage, 22)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        kart.addView(
            ikon,
            LinearLayout.LayoutParams(dp(66), dp(66)).apply {
                topMargin = dp(12)
                bottomMargin = dp(14)
            }
        )

        kart.addView(metin(
            adim.etiket, 11f,
            R.font.velora_inter_bold,
            R.color.velora_muted
        ).apply { letterSpacing = .12f })

        kart.addView(metin(
            adim.baslik, 29f,
            R.font.velora_editorial,
            R.color.velora_primary
        ), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })

        kart.addView(metin(
            adim.aciklama, 14f,
            R.font.velora_inter_regular,
            R.color.velora_ink
        ), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
            bottomMargin = dp(18)
        })

        val ilerleme = LinearLayout(ekran).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        ilerleme.addView(metin(
            "%02d / %02d".format(sira + 1, adimlar.size),
            12f, R.font.velora_inter_bold,
            R.color.velora_muted
        ), LinearLayout.LayoutParams(0, -2, 1f))

        adimlar.indices.forEach { i ->
            ilerleme.addView(
                View(ekran).apply {
                    background = zemin(
                        if (i == sira) R.color.velora_primary
                        else R.color.velora_sage, 8
                    )
                },
                LinearLayout.LayoutParams(
                    dp(if (i == sira) 20 else 6), dp(6)
                ).apply { marginStart = dp(5) }
            )
        }

        kart.addView(ilerleme)

        val tuslar = LinearLayout(ekran).apply {
            gravity = Gravity.CENTER_VERTICAL
        }

        val geri = buton("Geri", false).apply {
            isEnabled = sira > 0
            alpha = if (isEnabled) 1f else .4f
            setOnClickListener {
                if (sira > 0) { sira--; goster() }
            }
        }

        val ileri = buton(
            if (sira == adimlar.lastIndex)
                "Başlayalım" else "Devam et  →",
            true
        ).apply {
            setOnClickListener {
                if (sira == adimlar.lastIndex) kapat(true)
                else { sira++; goster() }
            }
        }

        tuslar.addView(
            geri, LinearLayout.LayoutParams(0, dp(52), 1f)
        )

        tuslar.addView(
            ileri,
            LinearLayout.LayoutParams(0, dp(52), 2f).apply {
                marginStart = dp(10)
            }
        )

        kart.addView(
            tuslar,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(16)
            }
        )

        kart.addView(CheckBox(ekran).apply {
            text = "Bir daha gösterme"
            textSize = 13f
            typeface = ResourcesCompat.getFont(
                ekran, R.font.velora_inter_regular
            )
            setTextColor(renk(R.color.velora_muted))
            buttonTintList = ColorStateList.valueOf(
                renk(R.color.velora_primary)
            )
            minHeight = dp(48)
            isChecked = gizle
            setOnCheckedChangeListener { _, secili ->
                gizle = secili
            }
        })

        val hedef = if (adim.hedef == 0)
            ekran.rehberAiHedefi()
        else ekran.findViewById<View>(adim.hedef)

        hedef?.requestRectangleOnScreen(
            Rect(0, 0, hedef.width, hedef.height), true
        )

        alan.post {
            if (!acik || katman != alan ||
                mevcutSira != sira) return@post

            val konum = IntArray(2)
            alan.getLocationOnScreen(konum)

            val rect = Rect()

            val vurgu = if (
                hedef != null &&
                hedef.getGlobalVisibleRect(rect)
            ) {
                RectF(
                    (rect.left - konum[0]).toFloat(),
                    (rect.top - konum[1]).toFloat(),
                    (rect.right - konum[0]).toFloat(),
                    (rect.bottom - konum[1]).toFloat()
                ).apply {
                    inset(-dp(4).toFloat(), -dp(4).toFloat())
                }
            } else null

            golge.hedef = vurgu
            golge.invalidate()

            val bosluk = dp(16)
            val genislik = minOf(
                dp(440), alan.width - bosluk * 2
            ).coerceAtLeast(1)

            val insets =
                androidx.core.view.ViewCompat
                    .getRootWindowInsets(alan)
                    ?.getInsets(
                        androidx.core.view.WindowInsetsCompat
                            .Type.systemBars()
                    )

            val ustSinir = (insets?.top ?: 0) + bosluk
            val altSinir = alan.height -
                (insets?.bottom ?: 0) - bosluk

            val ustAlan = if (vurgu != null)
                vurgu.top.toInt() - ustSinir - bosluk else 0

            val altAlan = if (vurgu != null)
                altSinir - vurgu.bottom.toInt() - bosluk else 0

            val yukseklik = if (
                maxOf(ustAlan, altAlan) >= dp(240)
            ) maxOf(ustAlan, altAlan)
            else altSinir - ustSinir

            val sinir = yukseklik.coerceAtLeast(1)

            kaydirma.measure(
                View.MeasureSpec.makeMeasureSpec(
                    genislik, View.MeasureSpec.EXACTLY
                ),
                View.MeasureSpec.makeMeasureSpec(
                    sinir, View.MeasureSpec.AT_MOST
                )
            )

            val kartYuksekligi = kaydirma.measuredHeight

            val y = when {
                altAlan >= kartYuksekligi ->
                    vurgu!!.bottom.toInt() + bosluk
                ustAlan >= kartYuksekligi ->
                    vurgu!!.top.toInt() - bosluk - kartYuksekligi
                vurgu != null && ustAlan >= altAlan ->
                    ustSinir
                else -> altSinir - kartYuksekligi
            }.coerceAtLeast(ustSinir)

            alan.addView(
                kaydirma,
                FrameLayout.LayoutParams(
                    genislik, kartYuksekligi,
                    Gravity.TOP or Gravity.CENTER_HORIZONTAL
                ).apply { topMargin = y }
            )

            kaydirma.alpha = 0f
            kaydirma.translationY = dp(8).toFloat()
            kaydirma.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .start()

            kart.announceForAccessibility(
                "Adım ${sira + 1}, ${adim.baslik}"
            )
        }
    }
}
