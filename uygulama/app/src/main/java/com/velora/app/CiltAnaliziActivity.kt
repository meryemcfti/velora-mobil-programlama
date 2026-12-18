package com.velora.app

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


class CiltAnaliziActivity : AppCompatActivity() {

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

        val imgCilt = findViewById<ImageView>(R.id.imgCilt)

        imgCilt.setImageURI(uri)
        imgCilt.visibility = View.VISIBLE

        findViewById<Button>(R.id.btnCiltAnalizBaslat)
            .isEnabled = !analizDevamEdiyor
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
                        txtSonuc.text = sonuc.toString(2)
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