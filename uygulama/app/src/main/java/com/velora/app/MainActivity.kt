package com.velora.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val btnCilt = findViewById<Button>(R.id.btnCiltAnalizi)
        val btnIcerik = findViewById<Button>(R.id.btnIcerikAnalizi)
        val txtSecim = findViewById<TextView>(R.id.txtSecim)

        btnCilt.setOnClickListener {
            txtSecim.text = "Cilt analizi seçildi."
        }

        btnIcerik.setOnClickListener {
            txtSecim.text = "Ürün içerik analizi seçildi."
        }
    }
}