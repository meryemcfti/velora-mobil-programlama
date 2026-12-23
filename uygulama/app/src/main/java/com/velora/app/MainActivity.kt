package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.util.Log
import android.widget.Toast

class MainActivity : GuvenliActivity() {

    private var veloraYukleniyor = false
    private var haftaIstek = 0

    private var miniSohbetAcik = false
    private var rehberAcik = false
    private var rehber: VeloraRehber? = null

    private fun rehberiAc(zorunlu: Boolean = false) {
        if (!anaEkranAktif || rehberAcik ||
            isFinishing || isDestroyed ||
            !OturumYoneticisi.oturumVarMi() ||
            OturumYoneticisi.kullaniciId <= 0) return

        if (!zorunlu &&
            (OturumYoneticisi.rehberBuOturumdaGosterildi ||
                !VeloraRehberTercihi.gosterilmeli(this))) return

        rehberAcik = true
        OturumYoneticisi.rehberBuOturumdaGosterildi = true

        oneriler.durdur()
        miniSohbet.kapat()

        rehber = VeloraRehber(this) {
            rehberAcik = false
            rehber = null

            if (anaEkranAktif && !isFinishing &&
                !isDestroyed &&
                OturumYoneticisi.oturumVarMi()) {
                oneriler.baslat()
            }
        }

        rehber?.ac()
    }
    private val miniSohbet by lazy {
        VeloraMiniSohbet(this)
    }
    private var anaEkranAktif = false

    private val oneriler by lazy {
        VeloraOneriBalonu(this) { konu -> miniSohbetAc(konu) }
    }

    fun miniSohbetAc(konu: String = "") {
        if (!anaEkranAktif || miniSohbetAcik || rehberAcik ||
            !OturumYoneticisi.oturumVarMi()) return

        miniSohbetAcik = true
        oneriler.durdur()

        miniSohbet.ac(konu) {
            miniSohbetAcik = false
            if (anaEkranAktif && !rehberAcik && !isFinishing &&
                !isDestroyed) {
                oneriler.baslat()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!OturumYoneticisi.oturumVarMi()) {
            startActivity(Intent(this, GirisActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        veloraYenileme(
            { veloraYukleniyor },
            { bakimTakviminiYukle() }
        )

        androidx.core.view.WindowCompat.getInsetsController(
            window, window.decorView
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        findViewById<Button>(R.id.btnCiltGelisim)
            .setOnClickListener {
                startActivity(Intent(this, CiltGelisimiActivity::class.java))
            }


        findViewById<Button>(R.id.btnKoleksiyon)
            .setOnClickListener {
                startActivity(
                    Intent(this, KoleksiyonActivity::class.java)
                )
            }

        val ad = OturumYoneticisi.kullaniciAdi
        findViewById<TextView>(R.id.txtHosgeldin).apply {
            text = "Hoş geldin, $ad!"
            editorial("$ad!")
        }
        findViewById<TextView>(R.id.txtHeroBaslik).editorial("keşfet.")

        findViewById<Button>(R.id.btnBakimAsistani).setOnClickListener {
            startActivity(Intent(this, BakimAsistaniActivity::class.java))
        }

        findViewById<Button>(R.id.btnRutinler).setOnClickListener {
            startActivity(Intent(this, RutinlerActivity::class.java))
        }

        findViewById<Button>(R.id.btnProfil).setOnClickListener {
            startActivity(Intent(this, ProfilActivity::class.java))
        }


        Thread {
            try {
                VeloraApi.saglikKontrol()

                try {
                    HatirlatmaYoneticisi.senkronizeEt(applicationContext)
                } catch (e: Exception) {
                    Log.w("Velora", "Hatirlatma senkronizasyonu basarisiz")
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


    override fun onResume() {
        super.onResume()
        anaEkranAktif = true
        bakimTakviminiYukle()

        findViewById<android.view.View>(R.id.main).post {
            if (!anaEkranAktif || isFinishing ||
                isDestroyed) return@post

            val manuel = intent.getBooleanExtra(
                "rehberi_ac", false
            )

            if (manuel) {
                intent.removeExtra("rehberi_ac")
            }

            rehberiAc(manuel)

            if (!rehberAcik && !miniSohbetAcik &&
                OturumYoneticisi.oturumVarMi()) {
                oneriler.baslat()
            }
        }
    }

    override fun onPause() {
        anaEkranAktif = false
        oneriler.durdur()
        miniSohbet.kapat()
        rehber?.kapat()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    @Deprecated("Android geri tusu uyumlulugu")
    override fun onBackPressed() {
        if (rehberAcik) {
            rehber?.kapat(true)
            return
        }
        super.onBackPressed()
    }

    override fun onDestroy() {
        anaEkranAktif = false
        oneriler.durdur()
        miniSohbet.kapat()
        rehber?.kapat()
        super.onDestroy()
    }

    private fun bakimTakviminiYukle() {
        if (veloraYukleniyor) return

        if (!OturumYoneticisi.oturumVarMi() || isFinishing) return
        val hafta = findViewById<VeloraHaftaView>(R.id.anaHafta) ?: return
        val istek = ++haftaIstek
        val gunler = hafta.bakimHaftasi()
        hafta.bakimDurum("Bakım kayıtların yükleniyor…")
        veloraYukleniyor = true
        Thread {
            try {
                val rutinler = VeloraApi.rutinleriGetir()
                val aktif = (0 until rutinler.length()).map { rutinler.getJSONObject(it) }
                    .filter { it.optBoolean("aktif") }.map { it.getInt("id") }.toSet()
                val bugun = hafta.bakimBugun()
                val gunDurumlari = mutableMapOf<String, Int>()
                for (gun in gunler) {
                    if (gun > bugun || aktif.isEmpty()) continue
                    val kayitlar = VeloraApi.bakimTakviminiGetir(gun, gun)
                    val tamamlanan = (0 until kayitlar.length())
                        .map { kayitlar.getJSONObject(it) }
                        .filter { it.optBoolean("tamamlandi") }
                        .map { it.optInt("rutin_id") }.toSet().intersect(aktif)
                    gunDurumlari[gun] = when {
                        tamamlanan.containsAll(aktif) -> 2
                        tamamlanan.isNotEmpty() -> 1
                        else -> 0
                    }
                }
                runOnUiThread {
                    veloraYukleniyor = false
                    if (isFinishing || isDestroyed || istek != haftaIstek || !OturumYoneticisi.oturumVarMi()) return@runOnUiThread
                    hafta.bakimAta(gunDurumlari) { gun ->
                        startActivity(Intent(this, RutinlerActivity::class.java).putExtra("secili_gun", gun))
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    veloraYukleniyor = false
                    if (!isFinishing && !isDestroyed && istek == haftaIstek) {
                        hafta.bakimDurum("Kayıtlar yüklenemedi. Dokunup tekrar dene.") { bakimTakviminiYukle() }
                    }
                }
            }
        }.start()
    }


}
