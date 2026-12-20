package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.tabs.TabLayout

class KoleksiyonActivity : GuvenliActivity() {

    private var seciliSekme = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_koleksiyon)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.koleksiyonKok)
        ) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(
                bars.left, bars.top, bars.right, bars.bottom
            )
            insets
        }

        findViewById<Button>(R.id.btnKoleksiyonGeri)
            .setOnClickListener { finish() }

        findViewById<Button>(R.id.btnKoleksiyonQr)
            .setOnClickListener {
                startActivity(
                    Intent(this, PaylasilanListeActivity::class.java)
                )
            }

        seciliSekme = (
            savedInstanceState?.getInt("sekme")
                ?: intent.getIntExtra("sekme", 0)
        ).coerceIn(0, 1)

        val sekmeler = findViewById<TabLayout>(
            R.id.koleksiyonSekmeleri
        )

        sekmeler.addTab(sekmeler.newTab().setText("Ürünlerim"))
        sekmeler.addTab(sekmeler.newTab().setText("Listelerim"))

        sekmeler.getTabAt(seciliSekme)?.select()

        sekmeler.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {

                override fun onTabSelected(tab: TabLayout.Tab) {
                    sekiliGoster(tab.position)
                }

                override fun onTabUnselected(tab: TabLayout.Tab) {}

                override fun onTabReselected(tab: TabLayout.Tab) {}
            }
        )

        if (savedInstanceState == null) {
            sekiliGoster(seciliSekme)
        }
    }

    private fun sekiliGoster(sira: Int) {
        seciliSekme = sira

        val fragment = if (sira == 0)
            UrunlerFragment()
        else
            ListelerFragment()

        supportFragmentManager.beginTransaction()
            .replace(R.id.koleksiyonIcerik, fragment)
            .commit()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("sekme", seciliSekme)
        super.onSaveInstanceState(outState)
    }
}
