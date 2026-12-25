
package com.velora.app

import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning


import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import org.json.JSONObject
import java.io.File
import java.util.Locale
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.text.Normalizer
import java.util.concurrent.Executors

class IcerikAnaliziActivity : GuvenliActivity() {

    private var kameraUri: Uri? = null
    private var secilenUri: Uri? = null

    private var ocrDevamEdiyor = false
    private var analizDevamEdiyor = false

    private val tarama by lazy { VeloraTarama(this) }

    private val inciHandler = Handler(Looper.getMainLooper())
    private val inciExecutor = Executors.newSingleThreadExecutor()
    private var aramaGorevi: Runnable? = null
    private var aramaSurumu = 0
    private var duzenlenenIcerik: String? = null
    private var oneriSeciliyor = false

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

        findViewById<android.widget.Button>(R.id.btnAnalizGeri)
            .setOnClickListener { finish() }


        findViewById<android.widget.Button>(
            R.id.btnBarkodOkut
        ).setOnClickListener {
            barkodOkut()
        }

        findViewById<android.widget.Button>(
            R.id.btnManuelBarkod
        ).setOnClickListener {
            manuelBarkodGir()
        }


        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                bars.left,
                bars.top,
                bars.right,
                bars.bottom
            )

            insets
        }

        kameraUri = savedInstanceState
            ?.getString("kameraUri")
            ?.let { Uri.parse(it) }

        savedInstanceState
            ?.getString("secilenUri")
            ?.let {
                fotografGoster(
                    Uri.parse(it),
                    yeniFotograf = false
                )
            }

        findViewById<Button>(R.id.btnIcerikGaleridenSec)
            .setOnClickListener {
                if (!islemDevamEdiyor()) {
                    galeriSecici.launch("image/*")
                }
            }

        findViewById<Button>(R.id.btnIcerikKamera)
            .setOnClickListener {
                if (!islemDevamEdiyor()) {
                    kameraAc()
                }
            }

        findViewById<Button>(R.id.btnOcrBaslat)
            .setOnClickListener {
                ocrYontemiSec()
            }

        val chkOnay =
            findViewById<CheckBox>(R.id.chkIcerikOnay)

        val btnAnaliz =
            findViewById<Button>(R.id.btnIcerikAnalizBaslat)

        val edtIcerikler =
            findViewById<EditText>(R.id.edtIcerikler)

        chkOnay.setOnCheckedChangeListener { _, _ ->
            onayDurumunuGuncelle()
        }

        edtIcerikler.doAfterTextChanged {
            chkOnay.isChecked = false
            etiketleriGoster()
            onayDurumunuGuncelle()
        }

        akilliIcerikKur()
        etiketleriGoster()

        btnAnaliz.setOnClickListener {
            icerikAnaliziniBaslat()
        }

        onayDurumunuGuncelle()
    }


    private fun icerikAnahtari(ad: String): String {
        return Normalizer.normalize(ad, Normalizer.Form.NFKC)
            .trim()
            .replace(Regex("\\s+"), " ")
            .trimEnd('.')
            .trim()
            .uppercase(Locale.ROOT)
    }

    private fun icerikleriAyir(metin: String): List<String> {
        val temiz = metin.replace(
            Regex(
                "^\\s*(INGREDIENTS|ICINDEKILER|İÇİNDEKİLER|INCI)\\s*:\\s*",
                RegexOption.IGNORE_CASE
            ),
            ""
        ).replace(Regex("\\s+"), " ").trim()

        val liste = mutableListOf<String>()
        val parca = StringBuilder()
        var derinlik = 0

        for ((i, c) in temiz.withIndex()) {
            if (c == '(') derinlik++
            if (c == ')') derinlik--

            val tire = c in "-–—" &&
                i > 0 && i < temiz.lastIndex &&
                temiz[i - 1].isWhitespace() &&
                temiz[i + 1].isWhitespace()

            if (derinlik == 0 && (c in ",;•·" || tire)) {
                if (parca.isNotBlank()) {
                    liste.add(parca.toString().trim())
                }
                parca.clear()
            } else {
                parca.append(c)
            }
        }

        if (parca.isNotBlank()) {
            liste.add(parca.toString().trim())
        }

        return liste.distinctBy { icerikAnahtari(it) }
    }

    private fun mevcutIcerikler(): List<String> {
        return icerikleriAyir(
            findViewById<EditText>(R.id.edtIcerikler)
                .text.toString()
        )
    }

    private fun etiketleriGoster() {
        val grup = this@IcerikAnaliziActivity.findViewById<ChipGroup>(R.id.chipIcerikler)
        val liste = mevcutIcerikler()

        grup.removeAllViews()

        for (ad in liste) {
            val chip = Chip(this).apply {
                text = ad
                isCheckable = false
                isClickable = true
                isCloseIconVisible = true
                chipBackgroundColor = androidx.core.content.ContextCompat.getColorStateList(
                    context, R.color.velora_v2_tonal_tint
                )
                setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.velora_primary))
                chipStrokeWidth = 0f
                chipMinHeight = dp(38).toFloat()
                isEnabled = !islemDevamEdiyor()

                setOnClickListener {
                    if (!islemDevamEdiyor()) {
                        duzenlenenIcerik = ad

                        val alan = this@IcerikAnaliziActivity.findViewById<AutoCompleteTextView>(
                            R.id.edtYeniIcerik
                        )

                        alan.setText(ad, false)
                        alan.requestFocus()
                        alan.setSelection(ad.length)

                        this@IcerikAnaliziActivity.findViewById<Button>(R.id.btnIcerikEkle)
                            .text = "Değişikliği kaydet"

                        this@IcerikAnaliziActivity.findViewById<Button>(R.id.btnDuzenlemeIptal)
                            .visibility = View.VISIBLE
                    }
                }

                setOnCloseIconClickListener {
                    if (!islemDevamEdiyor()) {
                        duzenlemeyiBitir()

                        listeyiKaydet(
                            mevcutIcerikler().filterNot {
                                icerikAnahtari(it) == icerikAnahtari(ad)
                            }
                        )
                    }
                }
            }

            grup.addView(chip)
        }

        this@IcerikAnaliziActivity.findViewById<TextView>(R.id.txtIcerikSayisi).text =
            if (liste.isEmpty()) {
                "Henüz içerik eklenmedi."
            } else {
                "${liste.size} içerik • Düzenlemek için etikete dokunun."
            }
    }

    private fun listeyiKaydet(liste: List<String>) {
        val metin = liste.distinctBy {
            icerikAnahtari(it)
        }.joinToString(", ")

        findViewById<EditText>(R.id.edtIcerikler)
            .setText(metin)

        onayiSifirla()
    }

    private fun duzenlemeyiBitir() {
        aramaGorevi?.let { inciHandler.removeCallbacks(it) }
        aramaGorevi = null
        aramaSurumu++

        duzenlenenIcerik = null

        val alan = findViewById<AutoCompleteTextView>(
            R.id.edtYeniIcerik
        )

        alan.setText("", false)
        alan.dismissDropDown()

        findViewById<Button>(R.id.btnIcerikEkle)
            .text = "İçerik ekle"

        findViewById<Button>(R.id.btnDuzenlemeIptal)
            .visibility = View.GONE
        findViewById<TextView>(R.id.txtInciDurum).text = ""

    }

    private fun icerikEkleVeyaDuzenle(ad: String) {
        if (islemDevamEdiyor()) return

        val temiz = ad.trim()

        if (temiz.isBlank()) {
            Toast.makeText(
                this, "Bir içerik adı girin.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        var derinlik = 0
        var parantezGecerli = true

        for (c in temiz) {
            if (c == '(') derinlik++
            if (c == ')') derinlik--
            if (derinlik < 0) parantezGecerli = false
        }

        if (!parantezGecerli || derinlik != 0 ||
            icerikleriAyir(temiz).size != 1 ||
            temiz.length > 255
        ) {
            Toast.makeText(
                this,
                "Tek bir geçerli içerik adı girin.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val liste = mevcutIcerikler().toMutableList()
        val eski = duzenlenenIcerik

        val tekrar = liste.any {
            icerikAnahtari(it) == icerikAnahtari(temiz) &&
                it != eski
        }

        if (tekrar) {
            Toast.makeText(
                this, "Bu içerik zaten listede.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val index = liste.indexOf(eski)

        if (index >= 0) {
            liste[index] = temiz
        } else {
            liste.add(temiz)
        }

        if (liste.joinToString(", ").length > 15000) {
            Toast.makeText(
                this, "İçerik listesi çok uzun.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        listeyiKaydet(liste)
        duzenlemeyiBitir()
    }

    private fun akilliIcerikKur() {
        val alan = findViewById<AutoCompleteTextView>(
            R.id.edtYeniIcerik
        )

        val durum = findViewById<TextView>(R.id.txtInciDurum)

        alan.threshold = 1

        findViewById<Button>(R.id.btnIcerikEkle)
            .setOnClickListener {
                icerikEkleVeyaDuzenle(alan.text.toString())
            }

        findViewById<Button>(R.id.btnDuzenlemeIptal)
            .setOnClickListener {
                duzenlemeyiBitir()
            }

        alan.setOnItemClickListener { _, _, _, _ ->
            val ad = alan.text.toString().trim()

            oneriSeciliyor = true
            try {
                icerikEkleVeyaDuzenle(ad)
            } finally {
                oneriSeciliyor = false
            }
        }

        alan.doAfterTextChanged {
            if (alan.isPerformingCompletion || oneriSeciliyor) {
                aramaGorevi?.let {
                    inciHandler.removeCallbacks(it)
                }
                aramaSurumu++
                return@doAfterTextChanged
            }

            aramaGorevi?.let {
                inciHandler.removeCallbacks(it)
            }

            aramaSurumu++
            val surum = aramaSurumu
            val sorgu = alan.text.toString().trim()

            alan.dismissDropDown()

            if (sorgu.isBlank() || oneriSeciliyor ||
                islemDevamEdiyor()
            ) {
                durum.text = ""
                return@doAfterTextChanged
            }

            durum.text = "İçerik önerileri aranıyor..."

            val gorev = Runnable {
                inciExecutor.execute {
                    try {
                        val oneriler = VeloraApi.inciAra(sorgu)

                        runOnUiThread {
                            if (!isFinishing && !isDestroyed &&
                                surum == aramaSurumu &&
                                !islemDevamEdiyor()
                            ) {
                                val adapter = ArrayAdapter(
                                    this,
                                    android.R.layout.simple_dropdown_item_1line,
                                    oneriler
                                )

                                alan.setAdapter(adapter)

                                durum.text = if (oneriler.isEmpty()) {
                                    "Öneri bulunamadı. Manuel ekleyebilirsiniz."
                                } else {
                                    "${oneriler.size} içerik önerisi bulundu."
                                }

                                if (oneriler.isNotEmpty() &&
                                    alan.hasFocus()
                                ) {
                                    alan.showDropDown()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed &&
                                surum == aramaSurumu
                            ) {
                                durum.text =
                                    "Öneriler alınamadı. Manuel ekleyebilirsiniz."
                            }
                        }
                    }
                }
            }

            aramaGorevi = gorev
            inciHandler.postDelayed(gorev, 350)
        }
    }

    override fun onDestroy() {
        tarama.kapat()
        inciHandler.removeCallbacksAndMessages(null)
        inciExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun kisiselFiltreleriAl(): List<String> {

        val filtreMetni =
            findViewById<EditText>(R.id.edtKisiselFiltreler)
                .text.toString()

        return filtreMetni
            .split(',', '\n', '\r')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
    }

    private fun icerikAnaliziniBaslat() {

        val chkOnay =
            findViewById<CheckBox>(R.id.chkIcerikOnay)

        val edtIcerikler =
            findViewById<EditText>(R.id.edtIcerikler)

        val metin = edtIcerikler.text.toString().trim()

        if (
            islemDevamEdiyor() ||
            !chkOnay.isChecked ||
            metin.isBlank()
        ) return

        if (metin.length > 15000) {

            Toast.makeText(
                this,
                "İçerik listesi çok uzun.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val filtreler = kisiselFiltreleriAl()

        if (filtreler.size > 100) {

            Toast.makeText(
                this,
                "En fazla 100 kişisel filtre girebilirsiniz.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        analizDevamEdiyor = true

        islemArayuzunuGuncelle()

        tarama.baslat(VeloraTarama.Mod.ICERIK)
        val istekTokeni = OturumYoneticisi.tokenGetir()

        Thread {

            try {

                val sonuc = VeloraApi.icerikAnalizi(
                    metin = metin,
                    onaylandi = true,
                    filtreler = filtreler
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(sonuc.optBoolean("basarili", false)) {
                            analizDevamEdiyor = false
                            islemArayuzunuGuncelle()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {
                        analizSonucunuGoster(
                            sonuc,
                            filtreler
                        )
                            }
                        }
                    }
                }

            } catch (e: Exception) {

                Log.e("Velora", "Icerik analizi hatasi", e)

                runOnUiThread {

                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(false) {
                            analizDevamEdiyor = false
                            islemArayuzunuGuncelle()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {

                        Toast.makeText(
                            this,
                            "Analiz başarısız: ${HataYoneticisi.mesaj(e)}",
                            Toast.LENGTH_LONG
                        ).show()
                            }
                        }
                    }
                }

            }
        }.start()
    }

    private fun analizSonucunuGoster(
        sonuc: JSONObject,
        filtreler: List<String>
    ) {

        if (!sonuc.optBoolean("basarili", false)) {

            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Analiz tamamlanamadı")
                .setMessage(
                    sonuc.optString(
                        "mesaj",
                        "İçerik analizi gerçekleştirilemedi."
                    )
                )
                .setPositiveButton("Tamam", null)
                .show()

            return
        }

        val toplam = sonuc.optInt("toplam_icerik", 0)

        val taninan = sonuc.optInt("taninan", 0)

        val taninmayan = sonuc.optInt("taninmayan", 0)

        val eslesmeSayisi =
            sonuc.optInt("kisisel_eslesme_sayisi", 0)

        val sonuclar = sonuc.optJSONArray("sonuclar")

        val uyari = sonuc.optString(
            "uyari",
            "İçeriğin tanınması ürünün güvenli olduğu anlamına gelmez."
        )

        val degerlendirme =
            sonuc.optString("degerlendirme", "")

        val scrollView = ScrollView(this)

        val sonucAlani = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(20)
            )
        }

        scrollView.addView(sonucAlani)

        sonucAlani.addView(
            sonucMetni("Analiz özeti", 20f, true)
        )

        sonucAlani.addView(
            veloraOzet(this, "Toplam" to toplam.toString(),
                "Tanınan" to taninan.toString(), "Tanınmayan" to taninmayan.toString())
        )

        sonucAlani.addView(
            sonucMetni(
                "Kişiselleştirilmiş filtreler",
                18f,
                true
            )
        )

        val uygulananDizi =
            sonuc.optJSONArray("uygulanan_filtreler")

        val uygulananFiltreler = mutableListOf<String>()

        if (uygulananDizi != null) {
            for (i in 0 until uygulananDizi.length()) {
                uygulananFiltreler.add(
                    uygulananDizi.optString(i)
                )
            }
        }

        if (uygulananFiltreler.isEmpty()) {

            sonucAlani.addView(
                sonucMetni(
                    "Uygulanan kişisel filtre bulunmuyor.",
                    14f
                )
            )

        } else {

            sonucAlani.addView(
                sonucMetni(
                    "Uygulanan filtreler: ${uygulananFiltreler.joinToString(", ")}",
                    14f
                )
            )

            sonucAlani.addView(
                sonucMetni(
                    "Kişisel eşleşme sayısı: $eslesmeSayisi",
                    15f,
                    true
                )
            )

            if (eslesmeSayisi > 0) {

                sonucAlani.addView(
                    sonucMetni(
                        "Kaçınmak istediğiniz içeriklerle eşleşme bulundu.",
                        14f,
                        true
                    )
                )

            } else {

                sonucAlani.addView(
                    sonucMetni(
                        "Seçtiğiniz filtrelerle eşleşme bulunamadı.",
                        14f
                    )
                )
            }
        }

        sonucAlani.addView(
            sonucMetni("İçerik detayları", 20f, true)
        )

        if (sonuclar != null) {

            for (i in 0 until sonuclar.length()) {

                val icerik =
                    sonuclar.optJSONObject(i) ?: continue

                val ad = icerik.optString(
                    "okunan_ad",
                    "Bilinmeyen içerik"
                )

                val inci = icerik.optString(
                    "inci",
                    "Belirtilmemiş"
                )

                val durum = icerik.optString(
                    "durum",
                    "Belirtilmemiş"
                )

                val islev = icerik.optString(
                    "islev",
                    "Bilgi bulunamadı"
                )

                val kaynak =
                    icerik.optString("kaynak", "")

                val kisiselEslesme =
                    icerik.optBoolean(
                        "kisisel_eslesme",
                        false
                    )

                val icerikKarti = LinearLayout(this).apply { veloraKartDuzeni() }
                sonucAlani.addView(icerikKarti)

                icerikKarti.addView(
                    sonucMetni(
                        ad,
                        18f,
                        true
                    )
                )

                icerikKarti.addView(
                    sonucMetni("INCI: $inci", 14f)
                )

                icerikKarti.addView(veloraBilgiSatiri(this, "Durum", durum))

                icerikKarti.addView(
                    sonucMetni("İşlev: $islev", 14f)
                )

                if (kisiselEslesme) {

                    icerikKarti.addView(
                        sonucMetni(
                            "Dikkat: Kişisel filtrenizle eşleşiyor.",
                            14f,
                            true
                        ).apply {
                            setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.velora_error))
                            background = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.velora_v2_rose)
                            setPadding(dp(10), dp(8), dp(10), dp(8))
                        }
                    )
                }

                if (kaynak.startsWith("https://")) {

                    val kaynakButonu = veloraKartButonu(this).apply {

                        text = "İçerik kaynağını görüntüle"

                        setOnClickListener {
                            kaynakAc(kaynak)
                        }
                    }

                    icerikKarti.addView(kaynakButonu)
                }
            }

        } else {

            sonucAlani.addView(
                sonucMetni(
                    "İçerik detayları alınamadı.",
                    14f
                )
            )
        }

        if (degerlendirme.isNotBlank()) {

            sonucAlani.addView(
                sonucMetni(
                    "Değerlendirme",
                    18f,
                    true
                )
            )

            sonucAlani.addView(
                sonucMetni(degerlendirme, 14f)
            )
        }

        sonucAlani.addView(
            sonucMetni("Önemli bilgilendirme", 18f, true)
        )

        sonucAlani.addView(
            sonucMetni(uyari, 14f)
        )

        sonucAlani.addView(
            sonucMetni(
                "Kişisel filtre eşleşmeleri tıbbi risk veya alerji tanısı değildir.",
                14f
            )
        )

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("İçerik Analizi Sonuçları")
            .setView(scrollView)
            .setNeutralButton("Koleksiyonuma kaydet") { _, _ ->
                koleksiyonaKaydetDialog(
                    mevcutIcerikler().joinToString(", ")
                )
            }
            .setPositiveButton("Tamam") { _, _ ->
                VeloraPremiumTeklif.kontrolEt(this, 300L)
            }
            .show()
    }

    private fun sonucMetni(
        metin: String,
        boyut: Float,
        kalin: Boolean = false
    ): TextView {

        return TextView(this).apply {

            text = metin

            textSize = boyut

            setPadding(
                0,
                dp(6),
                0,
                dp(6)
            )

            if (kalin) {

                typeface = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.velora_inter_bold)
            }
        }
    }

    private fun dp(deger: Int): Int {

        return (
                deger * resources.displayMetrics.density + 0.5f
                ).toInt()
    }

    private fun kaynakAc(kaynak: String) {

        try {

            val uri = Uri.parse(kaynak)

            if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
                return
            }

            val intent = Intent(
                Intent.ACTION_VIEW,
                uri
            )

            startActivity(intent)

        } catch (e: Exception) {

            Log.e("Velora", "Kaynak acilamadi", e)

            Toast.makeText(
                this,
                "Kaynak bağlantısı açılamadı.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun islemDevamEdiyor(): Boolean {

        return ocrDevamEdiyor || analizDevamEdiyor || barkodDevamEdiyor
    }

    private fun islemArayuzunuGuncelle() {
        findViewById<android.widget.Button>(
            R.id.btnBarkodOkut
        ).isEnabled = !islemDevamEdiyor()

        findViewById<android.widget.Button>(
            R.id.btnManuelBarkod
        ).isEnabled = !islemDevamEdiyor()


        val islemVar = islemDevamEdiyor()

        findViewById<Button>(R.id.btnOcrBaslat)
            .isEnabled = secilenUri != null && !islemVar

        findViewById<Button>(R.id.btnIcerikGaleridenSec)
            .isEnabled = !islemVar

        findViewById<Button>(R.id.btnIcerikKamera)
            .isEnabled = !islemVar

        findViewById<EditText>(R.id.edtIcerikler)
            .isEnabled = !islemVar

        findViewById<EditText>(R.id.edtKisiselFiltreler)
            .isEnabled = !islemVar

        findViewById<AutoCompleteTextView>(R.id.edtYeniIcerik)
            .isEnabled = !islemVar

        findViewById<Button>(R.id.btnIcerikEkle)
            .isEnabled = !islemVar

        findViewById<Button>(R.id.btnDuzenlemeIptal)
            .isEnabled = !islemVar

        etiketleriGoster()

        findViewById<ProgressBar>(R.id.progressIcerik)
            .visibility = if (islemVar) {
            View.VISIBLE
        } else {
            View.GONE
        }

        onayDurumunuGuncelle()
    }

    private fun onayDurumunuGuncelle() {

        val chkOnay =
            findViewById<CheckBox>(R.id.chkIcerikOnay)

        val btnAnaliz =
            findViewById<Button>(R.id.btnIcerikAnalizBaslat)

        val edtIcerikler =
            findViewById<EditText>(R.id.edtIcerikler)

        val metinVar = edtIcerikler.text.isNotBlank()

        chkOnay.isEnabled =
            metinVar && !islemDevamEdiyor()

        btnAnaliz.isEnabled =
            chkOnay.isChecked &&
                    metinVar &&
                    !islemDevamEdiyor()
    }

    private fun onayiSifirla() {

        findViewById<CheckBox>(R.id.chkIcerikOnay)
            .isChecked = false

        onayDurumunuGuncelle()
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

    private fun fotografGoster(
        uri: Uri,
        yeniFotograf: Boolean = true
    ) {

        secilenUri = uri

        val imgIcerik =
            findViewById<ImageView>(R.id.imgIcerik)

        imgIcerik.setImageURI(uri)

        imgIcerik.visibility = View.VISIBLE

        findViewById<Button>(R.id.btnOcrBaslat)
            .isEnabled = !islemDevamEdiyor()

        if (yeniFotograf) {
            urunBilgileriniSifirla()

            duzenlemeyiBitir()

            findViewById<EditText>(R.id.edtIcerikler)
                .text.clear()

            val txtDurum =
                findViewById<TextView>(R.id.txtOcrDurum)

            txtDurum.text = ""

            txtDurum.visibility = View.GONE

            onayiSifirla()
        }
    }

    private fun ocrYontemiSec() {
        if (islemDevamEdiyor() || secilenUri == null) return

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("İçerik okuma yöntemi")
            .setMessage(
                "Yapay zekâ destekli okumada ürün fotoğrafı " +
                "Google Gemini servisine gönderilir. " +
                "Kişisel bilgi veya yüz içeren fotoğrafları göndermeyin. " +
                "Velora INCI AI kendi yerel modelimizle OCR hatalarını düzeltir. Harici servise fotoğraf göndermez."
            )
            .setPositiveButton("Velora Akıllı OCR") { _, _ ->
                ocrBaslat(true)
            }
            .setNeutralButton("Velora INCI AI") { _, _ ->
                ocrBaslat(false)
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun ocrBaslat(aiAktif: Boolean = false) {

        val uri = secilenUri ?: return

        if (islemDevamEdiyor()) return

        val txtDurum =
            findViewById<TextView>(R.id.txtOcrDurum)

        val edtIcerikler =
            findViewById<EditText>(R.id.edtIcerikler)

        ocrDevamEdiyor = true

        duzenlemeyiBitir()
        onayiSifirla()

        edtIcerikler.text.clear()

        islemArayuzunuGuncelle()

        txtDurum.visibility = View.VISIBLE

        txtDurum.text = if (aiAktif)
            "Velora AI ürün etiketini inceliyor..."
        else "Velora INCI AI içerikleri inceliyor..."

        tarama.baslat(VeloraTarama.Mod.OCR, findViewById<ImageView>(R.id.imgIcerik))
        val istekTokeni = OturumYoneticisi.tokenGetir()

        Thread {

            try {

                val sonuc = VeloraApi.ocrAnalizi(
                    applicationContext,
                    uri,
                    aiAktif
                )

                val metin =
                    sonuc.optString("metin", "")

                val karar = VeloraOcrDogrulama.degerlendir(sonuc)
                val skor = karar.skor ?: 0.0

                val uyari =
                    sonuc.optString("guven_uyarisi", "")

                val bolgeUyarisi =
                    sonuc.optString("bolge_uyarisi", "")

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(
                            karar.durum != VeloraOcrDogrulama.Durum.GECERSIZ
                        ) {
                            ocrDevamEdiyor = false
                            islemArayuzunuGuncelle()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {

                        fun icerikleriAktar() {
                        if (metin.isNotBlank()) {

                            edtIcerikler.setText(
                                icerikleriAyir(metin)
                                    .joinToString(", ")
                            )

                            txtDurum.text =
                                if (sonuc.optBoolean("ai_kullanildi")) {
                                    "Velora Akıllı OCR • Gemini destekli okuma\n\n" +
                                    sonuc.optString("marka", "") + " " +
                                    sonuc.optString("urun_adi", "") +
                                    "\n\n$uyari\n\n$bolgeUyarisi"
                                } else {
                                    val yedekMesaji = if (aiAktif)
                                        "Gemini sonucu alınamadı. Yerel OCR kullanıldı.\n\n"
                                    else ""
                                    val modelMesaji =
                                        if (sonuc.optBoolean("yerel_ai_kullanildi"))
                                            "Velora INCI AI • Yerel model\n\n"
                                        else "Klasik OCR\n\n"

                                    yedekMesaji + modelMesaji +
                                        "OCR güven skoru: $skor\n\n" +
                                        "$uyari\n\n$bolgeUyarisi"
                                }

                            val duzeltmeler =
                                sonuc.optJSONArray("otomatik_duzeltmeler")

                            if (duzeltmeler != null &&
                                duzeltmeler.length() > 0) {

                                val degisiklikler =
                                    (0 until duzeltmeler.length()).mapNotNull {
                                        duzeltmeler.optJSONObject(it)
                                    }

                                val aciklama =
                                    degisiklikler.joinToString("\n\n") {
                                        it.optString("orijinal") +
                                            " → " + it.optString("sonuc")
                                    }

                                txtDurum.append(
                                    "\n\n${degisiklikler.size} otomatik düzeltme yapıldı."
                                )

                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                                    .setTitle("Velora INCI AI düzeltmeleri")
                                    .setMessage(
                                        aciklama +
                                            "\n\nİçerikleri ürün ambalajından doğrulayın."
                                    )
                                    .setPositiveButton("Düzeltmeleri koru", null)
                                    .setNegativeButton("Geri al") { _, _ ->
                                        val eskiMetin = sonuc.optString(
                                            "orijinal_ocr_metni", metin
                                        )

                                        duzenlemeyiBitir()
                                        listeyiKaydet(
                                            icerikleriAyir(eskiMetin)
                                        )

                                        txtDurum.text =
                                            "Otomatik düzeltmeler geri alındı."
                                    }
                                    .setCancelable(false)
                                    .show()
                            }

                        } else {

                            txtDurum.text =
                                "İçerik okunamadı. Yeni bir fotoğraf deneyin."
                        }
                        }

                        when (karar.durum) {
                            VeloraOcrDogrulama.Durum.GUVENILIR -> {
                                icerikleriAktar()
                            }

                            VeloraOcrDogrulama.Durum.SUPHELI -> {
                                txtDurum.text = karar.mesaj

                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                                    .setTitle("İçerikleri doğrulayın")
                                    .setMessage(
                                        karar.mesaj +
                                        "\n\nOkunan metin:\n\n" +
                                        metin.take(2000) +
                                        "\n\nYalnızca ürün ambalajıyla eşleşiyorsa aktarın."
                                    )
                                    .setPositiveButton("İçerikleri aktar") { _, _ ->
                                        if (!isFinishing && !isDestroyed &&
                                            !islemDevamEdiyor() &&
                                            istekTokeni == OturumYoneticisi.tokenGetir()) {
                                            icerikleriAktar()
                                        }
                                    }
                                    .setNegativeButton("Aktarma", null)
                                    .show()
                            }

                            VeloraOcrDogrulama.Durum.GECERSIZ -> {
                                txtDurum.text =
                                    karar.mesaj +
                                    "\n\nÜrünün içindekiler bölümünü yeniden fotoğraflayın."

                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                                    .setTitle("İçerik listesi doğrulanamadı")
                                    .setMessage(
                                        "Ürünün içindekiler bölümünü net ve yeterli ışık altında yeniden fotoğraflayın." +
                                        "\n\nDilerseniz içerikleri manuel olarak ekleyebilirsiniz."
                                    )
                                    .setPositiveButton("Tamam", null)
                                    .show()
                            }
                        }
                            }
                        }
                    }
                }

            } catch (e: Exception) {

                Log.e("Velora", "OCR hatasi", e)

                runOnUiThread {

                    if (!isFinishing && !isDestroyed) {
                        tarama.tamamla(false) {
                            ocrDevamEdiyor = false
                            islemArayuzunuGuncelle()

                            if (istekTokeni != null &&
                                istekTokeni == OturumYoneticisi.tokenGetir()) {

                        txtDurum.text =
                            "OCR işlemi başarısız: ${HataYoneticisi.mesaj(e)}"
                            }
                        }
                    }
                }

            }
        }.start()
    }

    override fun onRestoreInstanceState(
        savedInstanceState: Bundle
    ) {

        super.onRestoreInstanceState(savedInstanceState)

        onayiSifirla()

        islemArayuzunuGuncelle()
    }

    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString(
            "kameraUri",
            kameraUri?.toString()
        )

        outState.putString(
            "secilenUri",
            secilenUri?.toString()
        )

        super.onSaveInstanceState(outState)
    }

    private var barkodDevamEdiyor = false

    private var urunBarkodu = ""
    private var urunAdi = ""
    private var urunMarkasi = ""

    private fun urunBilgileriniSifirla() {
        urunBarkodu = ""
        urunAdi = ""
        urunMarkasi = ""
    }


    private fun barkodOkut() {
        if (islemDevamEdiyor()) return

        val secenekler = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_ITF
            )
            .build()

        GmsBarcodeScanning.getClient(this, secenekler)
            .startScan()
            .addOnSuccessListener { sonuc ->
                if (!isFinishing && !isDestroyed) {
                    barkodSorgula(sonuc.rawValue.orEmpty())
                }
            }
            .addOnFailureListener {
                if (!isFinishing && !isDestroyed) {
                    android.widget.Toast.makeText(
                        this,
                        "Barkod okuyucu acilamadi. Manuel girisi kullanabilirsiniz.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun manuelBarkodGir() {
        if (islemDevamEdiyor()) return

        val giris = android.widget.EditText(this).apply {
            hint = "Urun barkodu"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(
                android.text.InputFilter.LengthFilter(14)
            )
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Manuel Barkod Gir")
            .setView(giris)
            .setPositiveButton("Sorgula") { _, _ ->
                barkodSorgula(giris.text.toString())
            }
            .setNegativeButton("Iptal", null)
            .show()
    }

    private fun barkodSorgula(deger: String) {
        if (islemDevamEdiyor()) return

        val barkod = deger.trim()

        if (
            barkod.length !in listOf(8, 12, 13, 14) ||
            !barkod.all { it in '0'..'9' }
        ) {
            android.widget.Toast.makeText(
                this,
                "Gecerli bir urun barkodu okutunuz.",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }

        barkodDevamEdiyor = true
        islemArayuzunuGuncelle()

        Thread {
            try {
                val sonuc = VeloraApi.barkodSorgula(barkod)

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        barkodSonucunuGoster(sonuc, barkod)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(
                            this
                        )
                            .setTitle("Barkod sorgulanamadi")
                            .setMessage(
                                "Barkodu kontrol edin veya OCR kullanin."
                            )
                            .setPositiveButton("Tamam", null)
                            .show()
                    }
                }
            } finally {
                runOnUiThread {
                    barkodDevamEdiyor = false
                    if (!isFinishing && !isDestroyed) {
                        islemArayuzunuGuncelle()
                    }
                }
            }
        }.start()
    }

    private fun barkodSonucunuGoster(sonuc: JSONObject, barkod: String) {
        val bulundu = sonuc.optBoolean("bulundu")
        val kategori = sonuc.optString("kategori_durumu")
        val icerikler = sonuc.optString("icerikler")

        val urun = sonuc.optString("urun_adi")
        val marka = sonuc.optString("marka")

        val mesaj = when {
            !bulundu ->
                "Urun veri tabaninda bulunamadi."
            kategori == "kozmetik_degil" ->
                "Bu urun kozmetik kategorisinde degil."
            kategori != "kozmetik" ->
                "Urunun kozmetik kategorisi dogrulanamadi."
            icerikler.isBlank() ->
                "Urunun icerik listesi bulunamadi."
            else -> ""
        }

        if (mesaj.isNotEmpty()) {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Barkod sorgulama sonucu")
                .setMessage(
                    "$mesaj\n\nKozmetik urununuzun icerik etiketini OCR ile okuyabilirsiniz."
                )
                .setPositiveButton("Tamam", null)
                .show()
            return
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(urun.ifBlank { "Urun bulundu" })
            .setMessage(
                "Marka: $marka\n" +
                "Kaynak: Open Beauty Facts\n\n" +
                "$icerikler\n\n" +
                "Icerikleri ambalajdan dogrulayiniz. " +
                "Aktarirsaniz mevcut icerik listeniz degistirilecektir."
            )
            .setPositiveButton("Icerikleri Aktar") { _, _ ->
                duzenlemeyiBitir()
                urunBarkodu = barkod
                urunAdi = if (sonuc.isNull("urun_adi")) "" else urun
                urunMarkasi = if (sonuc.isNull("marka")) "" else marka

                listeyiKaydet(icerikleriAyir(icerikler))
            }
            .setNegativeButton("Vazgec", null)
            .show()
    }


    private fun koleksiyonaKaydetDialog(icerikler: String) {
        if (icerikler.isBlank()) return

        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        fun girdi(ipucu: String, deger: String = ""): EditText =
            EditText(this).apply {
                hint = ipucu
                setText(deger)
                alan.addView(this)
            }

        val ad = girdi("Ürün adı *", urunAdi)
        val marka = girdi("Marka", urunMarkasi)
        val kategori = girdi("Kategori")
        val barkod = girdi("Barkod", urunBarkodu)

        barkod.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        val not = girdi("Kişisel not")

        val favori = CheckBox(this).apply {
            text = "Favorilerime ekle"
        }

        alan.addView(favori)

        alan.addView(sonucMetni(
            "Kaydedilecek içerikler",
            16f,
            true
        ))

        alan.addView(sonucMetni(icerikler, 14f))

        val kaydirma = ScrollView(this).apply {
            addView(alan)
        }

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Koleksiyonuma kaydet")
            .setView(kaydirma)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            val kaydet = dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            )

            kaydet.setOnClickListener {
                val urunAdiMetni = ad.text.toString().trim()

                if (urunAdiMetni.isBlank() ||
                    urunAdiMetni.length > 255
                ) {
                    ad.error = "Geçerli bir ürün adı girin."
                    return@setOnClickListener
                }

                val kod = barkod.text.toString().trim()

                if (kod.isNotEmpty() &&
                    (kod.length !in listOf(8, 12, 13, 14) ||
                    !kod.all { it in '0'..'9' })
                ) {
                    barkod.error = "Geçerli bir barkod girin."
                    return@setOnClickListener
                }

                if (marka.text.length > 150 ||
                    kategori.text.length > 100 ||
                    not.text.length > 2000
                ) {
                    Toast.makeText(
                        this,
                        "Ürün bilgileri çok uzun.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val veri = JSONObject().apply {
                    put("urun_adi", urunAdiMetni)
                    put("marka", marka.text.toString().trim())
                    put("kategori", kategori.text.toString().trim())
                    put("icerikler", icerikler)
                    put("notlar", not.text.toString().trim())
                    put("favori", favori.isChecked)

                    if (kod.isNotBlank()) put("barkod", kod)
                }

                kaydet.isEnabled = false
                kaydet.text = "Kaydediliyor..."
                dialog.setCancelable(false)
                dialog.getButton(
                    AlertDialog.BUTTON_NEGATIVE
                ).isEnabled = false

                Thread {
                    try {
                        VeloraApi.urunEkle(veri)

                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                dialog.dismiss()

                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                                    .setTitle("Ürün kaydedildi")
                                    .setMessage(
                                        "Ürün koleksiyonunuza eklendi."
                                    )
                                    .setNegativeButton("Tamam", null)
                                    .setPositiveButton("Ürünlerime git") { _, _ ->
                                        startActivity(
                                            Intent(
                                                this,
                                                KoleksiyonActivity::class.java
                                            )
                                        )
                                    }
                                    .show()
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                kaydet.isEnabled = true
                                kaydet.text = "Kaydet"
                                dialog.setCancelable(true)

                                dialog.getButton(
                                    AlertDialog.BUTTON_NEGATIVE
                                ).isEnabled = true

                                Toast.makeText(
                                    this,
                                    HataYoneticisi.mesaj(e),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }.start()
            }
        }

        dialog.show()
    }

}
