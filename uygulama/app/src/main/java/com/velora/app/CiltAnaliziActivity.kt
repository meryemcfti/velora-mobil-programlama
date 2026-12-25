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

    private val tarama by lazy { VeloraTarama(this) }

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
        val ornek = findViewById<ImageView>(R.id.ciltOrnekResim)
        val bitmap = (ornek.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            val renk = bitmap.getPixel(bitmap.width / 20, bitmap.height / 20)
            (findViewById<View>(R.id.ciltOrnekPanel).background.mutate() as? GradientDrawable)?.setColor(renk)
            (ornek.background.mutate() as? GradientDrawable)?.setColor(renk)
        }

        findViewById<android.widget.Button>(R.id.btnAnalizGeri)
            .setOnClickListener { finish() }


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
        findViewById<Button>(R.id.btnCiltKaydet).visibility = View.GONE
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

        val alan = findViewById<LinearLayout>(R.id.ciltSonucKartlari)
        txt.text = "Cilt analizin hazır."
        raporCilt(alan, sonuc, true)
        alan.visibility = View.VISIBLE
        VeloraPremiumTeklif.kontrolEt(this, 2500L)
        val kayitId = sonuc.optInt("kayit_id", 0)
        if (kayitId > 0) {
            txt.text = "Cilt analizin hazır. Sonucun güvenle kaydedildi."
            findViewById<Button>(R.id.btnCiltKaydet).apply {
                visibility = View.VISIBLE
                text = "Analizimi kaydet"
                setOnClickListener {
                    text = "✓ Analiz kaydedildi"
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@CiltAnaliziActivity)
                        .setTitle("Analiz kaydedildi")
                        .setMessage("Sonucun analiz geçmişinde zaten kayıtlı. Tekrar kayıt oluşturulmadı.")
                        .setNegativeButton("Tamam", null)
                        .setPositiveButton("Cilt gelişimim") { _, _ ->
                            startActivity(android.content.Intent(this@CiltAnaliziActivity, CiltGelisimiActivity::class.java))
                        }.show()
                }
            }
        } else {
            txt.text = "Cilt analizin hazır, ancak kayıt doğrulanamadı."
        }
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

        tarama.baslat(
            VeloraTarama.Mod.CILT,
            findViewById<ImageView>(R.id.imgCilt)
        )

        val istekTokeni = OturumYoneticisi.tokenGetir()

        fun arayuzuAc() {
            analizDevamEdiyor = false
            progress.visibility = View.GONE
            btnAnaliz.isEnabled = true
            btnGaleri.isEnabled = true
            btnKamera.isEnabled = true
        }

        Thread {
            try {
                val sonuc = VeloraApi.ciltAnalizi(
                    applicationContext,
                    uri
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(
                            sonuc.optBoolean("basarili", false) &&
                                sonuc.optJSONObject("gorunum") != null
                        ) {
                            arayuzuAc()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {
                                ciltSonucunuGoster(sonuc)
                                txtSonuc.visibility = View.VISIBLE
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("Velora", "Cilt analizi hatasi", e)

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(false) {
                            arayuzuAc()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {
                                txtSonuc.text = "Analiz gerçekleştirilemedi."
                                txtSonuc.visibility = View.VISIBLE
                            }
                        }
                    }
                }
            }
        }.start()
    }


    override fun onDestroy() {
        tarama.kapat()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("kameraUri", kameraUri?.toString())
        outState.putString("secilenUri", secilenUri?.toString())
        super.onSaveInstanceState(outState)
    }
}
