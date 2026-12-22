package com.velora.app

import android.os.Bundle
import android.view.LayoutInflater
import androidx.fragment.app.Fragment
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject

class ListelerFragment : Fragment(R.layout.activity_urun_listeleri) {

    private lateinit var kartlar: LinearLayout
    private lateinit var durum: TextView
    private lateinit var progress: ProgressBar
    private var islemSuruyor = false
    private var gorunumSurumu = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val icerik = inflater.inflate(
            R.layout.activity_urun_listeleri, container, false
        )

        return androidx.swiperefreshlayout.widget.SwipeRefreshLayout(
            requireContext()
        ).apply {
            setColorSchemeColors(
                android.graphics.Color.parseColor("#526D5B")
            )
            setProgressBackgroundColorSchemeColor(
                android.graphics.Color.parseColor("#FAF8F3")
            )
            addView(
                icerik,
                android.view.ViewGroup.LayoutParams(-1, -1)
            )
            setOnChildScrollUpCallback { _, _ ->
                icerik.canScrollVertically(-1) || islemSuruyor
            }
            setOnRefreshListener {
                if (islemSuruyor || !isAdded ||
                    !OturumYoneticisi.oturumVarMi()) {
                    isRefreshing = false
                } else {
                    listeleriYukle()
                }
            }
        }
    }

    private fun yenilemeBitir() {
        (view as? androidx.swiperefreshlayout.widget.SwipeRefreshLayout)
            ?.isRefreshing = false
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        gorunumSurumu++
        islemSuruyor = false


        kartlar = view.findViewById(R.id.listeKartlari)
        durum = view.findViewById(R.id.txtListeDurum)
        progress = view.findViewById(R.id.progressListeler)

        view.findViewById<Button>(R.id.btnListeOlustur)
            .setOnClickListener {
                if (!islemSuruyor) listeDialog()
            }

        view.findViewById<Button>(R.id.btnListeYenile)
            .visibility = View.GONE

        view.findViewById<Button>(R.id.btnListeGeri)
            .visibility = View.GONE

    }


    override fun onResume() {
        super.onResume()
        listeleriYukle()
    }

    override fun onDestroyView() {
        yenilemeBitir()
        gorunumSurumu++
        islemSuruyor = false
        super.onDestroyView()
    }

    private fun dp(deger: Int): Int =
        (deger * resources.displayMetrics.density).toInt()

    private fun metin(
        veri: JSONObject, anahtar: String
    ): String =
        if (veri.isNull(anahtar)) ""
        else veri.optString(anahtar)

    private fun <T> islemYap(
        islem: () -> T,
        tamamlandi: (T) -> Unit
    ) {
        if (islemSuruyor) return

        val istekSurumu = gorunumSurumu
        islemSuruyor = true
        progress.visibility = View.VISIBLE
        durum.text = "İşlem yapılıyor..."

        Thread {
            try {
                val sonuc = islem()

                activity?.runOnUiThread {
                    if (istekSurumu == gorunumSurumu && isAdded && view != null && activity?.isFinishing == false) {
                        islemSuruyor = false
                        yenilemeBitir()
                        progress.visibility = View.GONE
                        durum.text = ""
                        tamamlandi(sonuc)
                    }
                }
            } catch (e: Exception) {
                activity?.runOnUiThread {
                    if (istekSurumu == gorunumSurumu && isAdded && view != null && activity?.isFinishing == false) {
                        islemSuruyor = false
                        yenilemeBitir()
                        progress.visibility = View.GONE

                        durum.text = if (e is VeloraHata)
                            e.message ?: "İşlem başarısız."
                        else
                            "Bağlantı veya işlem hatası."
                    }
                }
            }
        }.start()
    }

    private fun listeleriYukle() {
        islemYap(
            { VeloraApi.listeleriGetir() },
            { listeleriGoster(it) }
        )
    }

    private fun listeDegistir(islem: () -> JSONObject) {
        islemYap(
            {
                islem()
                VeloraApi.listeleriGetir()
            },
            { listeleriGoster(it) }
        )
    }

    private fun listeleriGoster(listeler: JSONArray) {
        kartlar.removeAllViews()

        durum.text = if (listeler.length() == 0)
            "Henüz listeniz bulunmuyor."
        else
            "${listeler.length()} listeniz var."

        for (i in 0 until listeler.length()) {
            listeKartiEkle(listeler.getJSONObject(i))
        }
    }

    private fun butonEkle(
        alan: LinearLayout,
        baslik: String,
        tikla: () -> Unit
    ) {
        alan.addView(veloraKartButonu(requireContext()).apply {
            text = baslik
            setOnClickListener {
                if (!islemSuruyor) tikla()
            }
        })
    }

    private fun listeKartiEkle(liste: JSONObject) {
        val id = liste.getInt("id")

        val kart = LinearLayout(requireContext()).apply {
            veloraKartDuzeni()
        }

        kart.addView(TextView(requireContext()).apply {
            text = liste.optString("liste_adi")
            textSize = 22f
            veloraBaslik()
        })

        val aciklama = metin(liste, "aciklama")

        if (aciklama.isNotBlank()) {
            kart.addView(TextView(requireContext()).apply {
                text = aciklama
            })
        }

        val aktif = liste.optBoolean("paylasim_aktif")

        kart.addView(TextView(requireContext()).apply {
            text = "${liste.optInt("urun_sayisi")} ürün • " +
                if (aktif) "Paylaşım açık" else "Özel liste"
        })

        val urunler = liste.getJSONArray("urunler")

        for (i in 0 until urunler.length()) {
            val urun = urunler.getJSONObject(i)
            val urunId = urun.getInt("urun_id")

            kart.addView(TextView(requireContext()).apply {
                text = "• " + urun.optString("urun_adi")
                textSize = 17f
                setPadding(0, dp(8), 0, 0)
            })

            butonEkle(kart, "Listeden çıkar") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Ürünü listeden çıkar")
                    .setMessage(
                        "Ürün kendi koleksiyonunuzda kalacaktır."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Çıkar") { _, _ ->
                        listeDegistir {
                            VeloraApi.listedenUrunSil(id, urunId)
                        }
                    }
                    .show()
            }
        }

        butonEkle(kart, "Koleksiyonumdan ürün ekle") {
            urunSec(liste)
        }


        if (aktif) {
            butonEkle(kart, "QR kodunu göster ve paylaş") {
                islemYap(
                    { VeloraApi.listeGetir(id) },
                    { guncel ->
                        if (guncel.optBoolean("paylasim_aktif")) {
                            qrGoster(guncel)
                        } else {
                            listeleriYukle()
                        }
                    }
                )
            }

            butonEkle(kart, "Paylaşımı kapat") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Paylaşımı kapat")
                    .setMessage(
                        "Daha önce gönderdiğiniz QR kodları " +
                        "geçersiz olacaktır."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Kapat") { _, _ ->
                        listeDegistir {
                            VeloraApi.listePaylasiminiKapat(id)
                        }
                    }
                    .show()
            }

        } else {
            butonEkle(kart, "QR ile paylaşımı aç") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Listeyi paylaş")
                    .setMessage(
                        "QR koduna sahip Velora kullanıcıları " +
                        "listenizi görüntüleyebilir ve ürünleri " +
                        "kendi koleksiyonlarına ekleyebilir."
                    )
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Paylaş") { _, _ ->
                        islemYap(
                            {
                                val paylasilan =
                                    VeloraApi.listePaylas(id)
                                val listeler =
                                    VeloraApi.listeleriGetir()
                                Pair(paylasilan, listeler)
                            },
                            { sonuc ->
                                listeleriGoster(sonuc.second)
                                qrGoster(sonuc.first)
                            }
                        )
                    }
                    .show()
            }
        }

        butonEkle(kart, "Listeyi düzenle") {
            listeDialog(liste)
        }

        butonEkle(kart, "Listeyi sil") {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Listeyi sil")
                .setMessage(
                    "Liste ve paylaşım bağlantısı silinecek. " +
                    "Koleksiyonunuzdaki ürünler korunacak."
                )
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Sil") { _, _ ->
                    listeDegistir { VeloraApi.listeSil(id) }
                }
                .show()
        }

        kartlar.addView(kart)

        kartlar.addView(View(requireContext()).apply {
            setBackgroundColor(0x00FFFFFF)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
            )
        })
    }

    private fun listeDialog(liste: JSONObject? = null) {
        val alan = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        val ad = EditText(requireContext()).apply {
            hint = "Liste adı"
            setText(liste?.optString("liste_adi") ?: "")
        }

        val aciklama = EditText(requireContext()).apply {
            hint = "Liste açıklaması"
            setText(
                if (liste == null) ""
                else metin(liste, "aciklama")
            )
        }

        alan.addView(ad)
        alan.addView(aciklama)

        alan.addView(TextView(requireContext()).apply {
            text = "Liste adı ve açıklaması, paylaşım açıldığında " +
                "QR koduna sahip Velora kullanıcıları tarafından görülebilir."
        })

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle(
                if (liste == null) "Yeni liste"
                else "Listeyi düzenle"
            )
            .setView(alan)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val listeAdi = ad.text.toString().trim()

                    if (listeAdi.isBlank() || listeAdi.length > 150) {
                        ad.error = "1–150 karakter arasında olmalıdır."
                        return@setOnClickListener
                    }

                    val aciklamaMetni = aciklama.text.toString().trim()

                    if (aciklamaMetni.length > 1000) {
                        aciklama.error = "En fazla 1000 karakter."
                        return@setOnClickListener
                    }

                    val veri = JSONObject().apply {
                        put("liste_adi", listeAdi)
                        put("aciklama", aciklamaMetni)
                    }

                    dialog.dismiss()

                    listeDegistir {
                        if (liste == null)
                            VeloraApi.listeOlustur(veri)
                        else
                            VeloraApi.listeGuncelle(
                                liste.getInt("id"), veri
                            )
                    }
                }
        }

        dialog.show()
    }


    private fun urunSec(liste: JSONObject) {
        val listeId = liste.getInt("id")

        islemYap(
            {
                Pair(
                    VeloraApi.listeGetir(listeId),
                    VeloraApi.urunleriGetir()
                )
            },
            { sonuc ->
                val mevcut = sonuc.first.getJSONArray("urunler")
                val mevcutIdler = (0 until mevcut.length()).map {
                    mevcut.getJSONObject(it).getInt("urun_id")
                }.toSet()

                val dizi = sonuc.second.getJSONArray("urunler")

                val adaylar = (0 until dizi.length())
                    .map { dizi.getJSONObject(it) }
                    .filter {
                        it.getInt("urun_id") !in mevcutIdler
                    }

                if (adaylar.isEmpty()) {
                    durum.text = "Eklenebilecek başka ürün bulunmuyor."
                } else {
                    val adlar = adaylar.map {
                        (if (it.optBoolean("favori")) "♥ " else "") +
                            it.optString("urun_adi")
                    }.toTypedArray()

                    val secimler = BooleanArray(adaylar.size)

                    val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Listeye ürün ekle")
                        .setMultiChoiceItems(adlar, secimler) { pencere, sira, secili ->
                            secimler[sira] = secili

                            val adet = secimler.count { it }
                            val d = pencere as AlertDialog

                            d.setTitle("$adet / ${adaylar.size} ürün seçildi")

                            d.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                                text = "$adet ürün ekle"
                                isEnabled = adet in 1..100
                            }
                        }
                        .setNeutralButton("Tümünü seç", null)
                        .setNegativeButton("Vazgeç", null)
                        .setPositiveButton("0 ürün ekle") { _, _ ->
                            val idler = adaylar.indices
                                .filter { secimler[it] }
                                .map { adaylar[it].getInt("urun_id") }

                            listeDegistir {
                                VeloraApi.listeyeTopluUrunEkle(listeId, idler)
                            }
                        }
                        .create()

                    dialog.setOnShowListener {
                        val ekle = dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                        )

                        val tumu = dialog.getButton(
                            AlertDialog.BUTTON_NEUTRAL
                        )

                        fun sayaciGuncelle() {
                            val adet = secimler.count { it }

                            dialog.setTitle(
                                "$adet / ${adaylar.size} ürün seçildi"
                            )

                            ekle.text = "$adet ürün ekle"
                            ekle.isEnabled = adet in 1..100

                            tumu.text = if (adet > 0)
                                "Seçimi temizle"
                            else if (adaylar.size > 100)
                                "İlk 100'ü seç"
                            else
                                "Tümünü seç"
                        }

                        tumu.setOnClickListener {
                            val temizle = secimler.any { it }

                            for (i in secimler.indices) {
                                secimler[i] = !temizle && i < 100

                                dialog.listView.setItemChecked(
                                    i, secimler[i]
                                )
                            }

                            sayaciGuncelle()
                        }

                        dialog.listView.setOnItemClickListener { _, _, sira, _ ->
                            secimler[sira] =
                                dialog.listView.isItemChecked(sira)

                            if (secimler.count { it } > 100) {
                                secimler[sira] = false
                                dialog.listView.setItemChecked(sira, false)

                                android.widget.Toast.makeText(
                                    requireContext(),
                                    "Tek seferde en fazla 100 ürün eklenebilir.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }

                            sayaciGuncelle()
                        }

                        sayaciGuncelle()
                    }

                    dialog.show()
                }
            }
        )
    }

    private fun qrGoster(liste: JSONObject) {
        val qr = metin(liste, "qr_verisi")

        if (qr.isBlank()) {
            durum.text = "Paylaşım kodu bulunamadı."
            return
        }

        try {
            val bitmap = VeloraQr.olustur(qr)

            val alan = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(12), dp(20), dp(12))
            }

            alan.addView(ImageView(requireContext()).apply {
                setImageBitmap(bitmap)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(280)
                )
                contentDescription = "Velora liste paylaşım QR kodu"
            })

            alan.addView(TextView(requireContext()).apply {
                text = "Bu QR kodunu arkadaşlarınla paylaşabilirsin. " +
                    "Paylaşımı kapatarak kodu geçersiz kılabilirsin."
            })

            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(liste.optString("liste_adi"))
                .setView(alan)
                .setNegativeButton("Kapat", null)
                .setPositiveButton("Görseli paylaş") { _, _ ->
                    try {
                        VeloraQr.paylas(requireContext(), bitmap)
                    } catch (e: Exception) {
                        durum.text = "QR görseli paylaşılamadı."
                    }
                }
                .show()

        } catch (e: Exception) {
            durum.text = "QR kodu oluşturulamadı."
        }
    }

}
