package com.velora.app

import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.io.File

object VeloraQr {

    fun olustur(veri: String, boyut: Int = 768): Bitmap {
        require(
            Regex("velora://liste/[A-Za-z0-9_-]{43}")
                .matches(veri)
        ) {
            "Gecersiz Velora QR kodu."
        }

        val matris = MultiFormatWriter().encode(
            veri,
            BarcodeFormat.QR_CODE,
            boyut,
            boyut
        )

        val pikseller = IntArray(boyut * boyut)

        for (y in 0 until boyut) {
            for (x in 0 until boyut) {
                pikseller[y * boyut + x] =
                    if (matris[x, y])
                        Color.BLACK
                    else
                        Color.WHITE
            }
        }

        return Bitmap.createBitmap(
            pikseller,
            boyut,
            boyut,
            Bitmap.Config.ARGB_8888
        )
    }

    fun paylas(context: Context, bitmap: Bitmap) {
        val klasor = File(context.cacheDir, "qr_paylasim")
        klasor.mkdirs()

        val dosya = File.createTempFile(
            "velora_liste_", ".png", klasor
        )

        dosya.outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            dosya
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Velora QR", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(intent, "Velora listeni paylaş")
        )
    }
}
