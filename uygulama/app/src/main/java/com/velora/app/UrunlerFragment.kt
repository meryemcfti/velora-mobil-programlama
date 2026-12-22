package com.velora.app

import android.os.Bundle
import android.view.LayoutInflater
import androidx.fragment.app.Fragment
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject

class UrunlerFragment : Fragment(R.layout.activity_urunler) {

    private lateinit var kartlar: LinearLayout
    private lateinit var durum: TextView
    private lateinit var kapasite: TextView
    private lateinit var progress: ProgressBar
    private var islemSuruyor = false
    private var gorunumSurumu = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val icerik = inflater.inflate(
            R.layout.activity_urunler, container, false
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
                    urunleriYukle()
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


        kartlar = view.findViewById(R.id.urunKartlari)
        durum = view.findViewById(R.id.txtUrunDurum)
        kapasite = view.findViewById(R.id.txtUrunKapasitesi)
        progress = view.findViewById(R.id.progressUrunler)

        view.findViewById<Button>(R.id.btnUrunEkle)
            .setOnClickListener {
                if (!islemSuruyor) urunEkleDialog()
            }

        view.findViewById<Button>(R.id.btnUrunYenile)
            .visibility = View.GONE

        view.findViewById<Button>(R.id.btnUrunGeri)
            .visibility = View.GONE

    }


    override fun onResume() {
        super.onResume()
        urunleriYukle()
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

    private fun islemYap(islem: () -> JSONObject) {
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
                        urunleriGoster(sonuc)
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

    private fun urunleriYukle() {
        islemYap { VeloraApi.urunleriGetir() }
    }

    private fun urunleriGoster(sonuc: JSONObject) {
        kartlar.removeAllViews()

        val toplam = sonuc.optInt("toplam")
        val premium = sonuc.optString("paket") == "premium"

        kapasite.text = if (premium)
            "Premium • $toplam ürün • Sınırsız kapasite"
        else
            "Free • $toplam / ${sonuc.optInt("limit", 5)} ürün"

        val urunler = sonuc.getJSONArray("urunler")

        durum.text = if (urunler.length() == 0)
            "Henüz koleksiyonunuzda ürün yok."
        else
            "$toplam ürün kayıtlı."

        for (i in 0 until urunler.length()) {
            urunKartiEkle(urunler.getJSONObject(i))
        }
    }

    private fun urunKartiEkle(urun: JSONObject) {
        val id = urun.getInt("id")
        val favori = urun.optBoolean("favori")

        val kart = LinearLayout(requireContext()).apply {
            veloraKartDuzeni()
        }

        val baslik = TextView(requireContext()).apply {
            text = (if (favori) "♥ " else "") +
                urun.optString("urun_adi")
            textSize = 21f
            veloraBaslik()
        }

        kart.addView(baslik)

        val bilgiler = listOf(
            metin(urun, "marka"),
            metin(urun, "kategori"),
            metin(urun, "barkod")
        ).filter { it.isNotBlank() }

        kart.addView(TextView(requireContext()).apply {
            text = bilgiler.joinToString(" • ")
        })

        val not = metin(urun, "notlar")

        if (not.isNotBlank()) {
            kart.addView(TextView(requireContext()).apply {
                text = "Not: $not"
            })
        }

        kart.addView(veloraKartButonu(requireContext()).apply {
            text = "İçerikleri görüntüle"
            setOnClickListener {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle(urun.optString("urun_adi"))
                    .setMessage(
                        metin(urun, "icerikler").ifBlank {
                            "İçerik bilgisi bulunmuyor."
                        }
                    )
                    .setPositiveButton("Kapat", null)
                    .show()
            }
        })

        kart.addView(veloraKartButonu(requireContext()).apply {
            text = if (favori)
                "Favorilerden çıkar"
            else
                "Favorilere ekle"

            setOnClickListener {
                islemYap {
                    VeloraApi.urunGuncelle(
                        id,
                        JSONObject().put("favori", !favori)
                    )
                    VeloraApi.urunleriGetir()
                }
            }
        })

        kart.addView(veloraKartButonu(requireContext()).apply {
            text = "Notu düzenle"
            setOnClickListener {
                if (!islemSuruyor) notDuzenle(id, not)
            }
        })

        kart.addView(veloraKartButonu(requireContext()).apply {
            text = "Koleksiyondan sil"
                veloraTehlikeliEylem()
            setOnClickListener {
                if (!islemSuruyor) urunSilDialog(id)
            }
        })

        kartlar.addView(kart)

        kartlar.addView(View(requireContext()).apply {
            setBackgroundColor(0x00FFFFFF)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
            )
        })
    }

    private fun urunEkleDialog() {
        val alan = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        fun girdi(ipucu: String): EditText =
            EditText(requireContext()).apply {
                hint = ipucu
                alan.addView(this)
            }

        val ad = girdi("Ürün adı *")
        val marka = girdi("Marka")
        val kategori = girdi("Kategori")
        val barkod = girdi("Barkod (isteğe bağlı)")
        barkod.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        val icerik = girdi("İçerikler")
        val not = girdi("Kişisel not")

        val favori = CheckBox(requireContext()).apply {
            text = "Favorilerime ekle"
        }

        alan.addView(favori)

        val kaydirma = ScrollView(requireContext()).apply {
            addView(alan)
        }

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Yeni ürün")
            .setView(kaydirma)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val urunAdi = ad.text.toString().trim()

                    if (urunAdi.isBlank()) {
                        ad.error = "Ürün adı zorunludur."
                        return@setOnClickListener
                    }

                    val veri = JSONObject().apply {
                        put("urun_adi", urunAdi)
                        put("marka", marka.text.toString().trim())
                        put("kategori", kategori.text.toString().trim())
                        put("icerikler", icerik.text.toString().trim())
                        put("notlar", not.text.toString().trim())
                        put("favori", favori.isChecked)

                        val kod = barkod.text.toString().trim()
                        if (kod.isNotBlank()) put("barkod", kod)
                    }

                    dialog.dismiss()

                    islemYap {
                        VeloraApi.urunEkle(veri)
                        VeloraApi.urunleriGetir()
                    }
                }
        }

        dialog.show()
    }

    private fun notDuzenle(id: Int, eskiNot: String) {
        val girdi = EditText(requireContext()).apply {
            setText(eskiNot)
            hint = "Kişisel notunuz"
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Notu düzenle")
            .setView(girdi)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet") { _, _ ->
                val not = girdi.text.toString().trim()

                islemYap {
                    VeloraApi.urunGuncelle(
                        id,
                        JSONObject().put("notlar", not)
                    )
                    VeloraApi.urunleriGetir()
                }
            }
            .show()
    }

    private fun urunSilDialog(id: Int) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Ürünü sil")
            .setMessage("Ürün koleksiyonunuzdan kaldırılsın mı?")
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Sil") { _, _ ->
                islemYap {
                    VeloraApi.urunSil(id)
                    VeloraApi.urunleriGetir()
                }
            }
            .show()
    }
}
