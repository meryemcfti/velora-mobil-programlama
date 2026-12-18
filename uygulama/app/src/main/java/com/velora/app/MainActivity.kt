package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.util.Log
import android.widget.Toast

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        Thread {
            try {
                val sonuc = VeloraApi.saglikKontrol()

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "API durumu: ${sonuc.optString("durum")}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {
                Log.e("Velora", "API baglanti hatasi", e)

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "API bağlantısı kurulamadı.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.btnCiltAnalizi).setOnClickListener {
            startActivity(Intent(this, CiltAnaliziActivity::class.java))
        }

        findViewById<Button>(R.id.btnIcerikAnalizi).setOnClickListener {
            startActivity(Intent(this, IcerikAnaliziActivity::class.java))
        }
    }
}
