package com.velora.app

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File

class IcerikAnaliziActivity : AppCompatActivity() {

    private var kameraUri: Uri? = null
    private var secilenUri: Uri? = null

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
        setContentView(R.layout.activity_icerik_analizi)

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

        findViewById<Button>(R.id.btnIcerikGaleridenSec)
            .setOnClickListener {
                galeriSecici.launch("image/*")
            }

        findViewById<Button>(R.id.btnIcerikKamera)
            .setOnClickListener {
                kameraAc()
            }
    }

    private fun kameraAc() {
        try {
            val klasor = File(cacheDir, "kamera")
            klasor.mkdirs()

            val dosya = File.createTempFile(
                "urun_", ".jpg", klasor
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

        val imgIcerik = findViewById<ImageView>(R.id.imgIcerik)
        imgIcerik.setImageURI(uri)
        imgIcerik.visibility = View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("kameraUri", kameraUri?.toString())
        outState.putString("secilenUri", secilenUri?.toString())
        super.onSaveInstanceState(outState)
    }
}