package com.velora.app

import android.widget.LinearLayout
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import org.json.JSONObject
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File


class CiltAnaliziActivity : GuvenliActivity() {

    private var kameraUri: Uri? = null
    private var secilenUri: Uri? = null

    private var analizDevamEdiyor = false

    private val galeriSecici = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            fotografGoster(uri)
        }
    }

    private val kameraCekici = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { basarili ->
        val uri = kameraUri

        if (basarili && uri != null) {
            fotografGoster(uri)
        } else if (uri != null) {
            runCatching {
                contentResolver.delete(uri, null, null)
            }
        }

        kameraUri = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_cilt_analizi)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        kameraUri = savedInstanceState
            ?.getString("kameraUri")
            ?.let { Uri.parse(it) }

        savedInstanceState
            ?.getString("secilenUri")
            ?.let { fotografGoster(Uri.parse(it)) }

        findViewById<Button>(R.id.btnGaleridenSec)
            .setOnClickListener {
                galeriSecici.launch("image/*")
            }

        findViewById<Button>(R.id.btnCiltKamera)
            .setOnClickListener {
                kameraAc()
            }

        findViewById<Button>(R.id.btnCiltAnalizBaslat)
            .setOnClickListener {
                ciltAnaliziniBaslat()
            }

    }

    private fun kameraAc() {
        try {
            val klasor = File(cacheDir, "kamera")
            klasor.mkdirs()

            val dosya = File.createTempFile(
                "cilt_", ".jpg", klasor
            )

            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                dosya
            )

            kameraUri = uri
            kameraCekici.launch(uri)

        } catch (e: Exception) {
            Log.e("Velora", "Kamera acilamadi", e)

            Toast.makeText(
                this,
                "Kamera açılamadı.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun fotografGoster(uri: Uri) {

        secilenUri = uri
        sonucKartlariniTemizle()

        val imgCilt = findViewById<ImageView>(R.id.imgCilt)

        imgCilt.setImageURI(uri)
        imgCilt.visibility = View.VISIBLE

        findViewById<Button>(R.id.btnCiltAnalizBaslat)
            .isEnabled = !analizDevamEdiyor
    }



    private fun dp(deger: Int): Int {
        return (deger * resources.displayMetrics.density).toInt()
    }

    private fun sonucKartlariniTemizle() {
        val alan = findViewById<LinearLayout>(R.id.ciltSonucKartlari)
        alan.removeAllViews()
        alan.visibility = View.GONE

        findViewById<TextView>(R.id.txtCiltSonuc)
            .visibility = View.GONE
    }

    private fun ciltSonucunuGoster(sonuc: JSONObject) {

        sonucKartlariniTemizle()

        val txt = findViewById<TextView>(R.id.txtCiltSonuc)
        txt.visibility = View.VISIBLE

        if (!sonuc.optBoolean("basarili", false)) {
            txt.text = sonuc.optString(
                "mesaj", "Cilt analizi tamamlanamadı."
            )
            return
        }

        val gorunum = sonuc.optJSONObject("gorunum")

        if (gorunum == null) {
            txt.text = "Analiz sonuçları okunamadı."
            return
        }

        val bolgeler = linkedMapOf(
            "alin" to "Alın",
            "burun" to "Burun",
            "sol_yanak" to "Sol yanak",
            "sag_yanak" to "Sağ yanak",
            "sol_goz_alti" to "Sol göz altı",
            "sag_goz_alti" to "Sağ göz altı",
            "cene" to "Çene"
        )

        val ozellikler = linkedMapOf(
            "kizariklik" to "Kızarıklık",
            "sivilce" to "Sivilce görünümü",
            "gozenek" to "Gözenek görünümü",
            "leke" to "Leke görünümü",
            "doku" to "Cilt doku puanı seviyesi",
            "ince_cizgi" to "İnce çizgi görünümü",
            "morluk_gorunumu" to "Morluk görünümü",
            "golgelenme_gorunumu" to "Gölgelenme görünümü"
        )

        val alan = findViewById<LinearLayout>(
            R.id.ciltSonucKartlari
        )

        val bolgeSayisi = bolgeler.keys.count {
            gorunum.optJSONObject(it) != null
        }

        txt.text = "Cilt analizi tamamlandı.\\n" +
            "$bolgeSayisi / 7 yüz bölgesi değerlendirildi."

        for ((anahtar, baslik) in bolgeler) {

            val bolge = gorunum.optJSONObject(anahtar)

            val kart = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))

                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), 0xFF9E9E9E.toInt())
                }

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            }

            val baslikView = TextView(this).apply {
                text = "$baslik  ▾"
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(8))
            }

            val detay = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
            }

            var olcumSayisi = 0

            if (bolge != null) {
                for ((kod, ad) in ozellikler) {

                    val olcum = bolge.optJSONObject(kod)
                        ?: continue

                    olcumSayisi++

                    val durum = olcum.optString("durum", "")
                    val seviye = olcum.optString("seviye", "")

                    val deger = when {
                        durum == "yetersiz_veri" ->
                            "Yetersiz görüntü verisi"

                        seviye.isBlank() || seviye == "null" ->
                            "Değerlendirilemedi"

                        else -> seviye
                    }

                    detay.addView(TextView(this).apply {
                        text = "$ad: $deger"
                        textSize = 15f
                        setPadding(0, dp(8), 0, dp(8))
                    })
                }
            }

            if (olcumSayisi == 0) {
                detay.addView(TextView(this).apply {
                    text = "Bu bölge için yeterli ölçüm bulunamadı."
                    textSize = 15f
                })
            }

            baslikView.setOnClickListener {
                val acik = detay.visibility == View.VISIBLE

                detay.visibility =
                    if (acik) View.GONE else View.VISIBLE

                baslikView.text =
                    if (acik) "$baslik  ▾" else "$baslik  ▴"
            }

            kart.addView(baslikView)
            kart.addView(detay)
            alan.addView(kart)
        }

        alan.addView(TextView(this).apply {
            text = "Sonuçlar deneysel görüntü işleme " +
                "algoritmalarına dayanır. Tıbbi teşhis değildir. " +
                "Göz altı gölgelenmesi fiziksel çöküklük " +
                "derinliğini göstermez."
            textSize = 13f
            setPadding(0, dp(12), 0, dp(16))
        })

        alan.visibility = View.VISIBLE
    }

    private fun ciltAnaliziniBaslat() {

        val uri = secilenUri ?: return

        if (analizDevamEdiyor) return

        val btnAnaliz = findViewById<Button>(
            R.id.btnCiltAnalizBaslat
        )

        val progress = findViewById<ProgressBar>(
            R.id.progressCilt
        )

        val txtSonuc = findViewById<TextView>(
            R.id.txtCiltSonuc
        )

        val btnGaleri = findViewById<Button>(
            R.id.btnGaleridenSec
        )

        val btnKamera = findViewById<Button>(
            R.id.btnCiltKamera
        )

        sonucKartlariniTemizle()
        analizDevamEdiyor = true

        btnAnaliz.isEnabled = false
        btnGaleri.isEnabled = false
        btnKamera.isEnabled = false

        progress.visibility = View.VISIBLE
        txtSonuc.visibility = View.GONE

        Thread {
            try {

                val sonuc = VeloraApi.ciltAnalizi(
                    applicationContext,
                    uri
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        ciltSonucunuGoster(sonuc)
                        txtSonuc.visibility = View.VISIBLE
                    }
                }

            } catch (e: Exception) {

                Log.e("Velora", "Cilt analizi hatasi", e)

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        txtSonuc.text = "Analiz gerçekleştirilemedi."
                        txtSonuc.visibility = View.VISIBLE
                    }
                }

            } finally {

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        analizDevamEdiyor = false

                        progress.visibility = View.GONE

                        btnAnaliz.isEnabled = true
                        btnGaleri.isEnabled = true
                        btnKamera.isEnabled = true
                    }
                }
            }
        }.start()
    }


    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("kameraUri", kameraUri?.toString())
        outState.putString("secilenUri", secilenUri?.toString())
        super.onSaveInstanceState(outState)
    }
}