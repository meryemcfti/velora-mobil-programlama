package com.velora.app

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject
import java.util.Locale

class HatirlatmalarActivity : GuvenliActivity() {

    private var rutinId = -1
    private var mesgul = false
    private lateinit var alan: LinearLayout
    private lateinit var durum: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rutinId = intent.getIntExtra("rutin_id", -1)

        if (rutinId <= 0) {
            finish()
            return
        }

        setContentView(R.layout.activity_hatirlatmalar)

        veloraYenileme(
            { mesgul },
            { islem {} }
        )


        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                1709
            )
        }


        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val alarm = getSystemService(ALARM_SERVICE)
                as android.app.AlarmManager

            if (!alarm.canScheduleExactAlarms()) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("Hatırlatma izni")
                    .setMessage("Hatırlatmaların zamanında ulaşması için alarm iznini etkinleştirin.")
                    .setPositiveButton("Ayarları aç") { _, _ ->
                        startActivity(android.content.Intent(
                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            android.net.Uri.parse("package:$packageName")
                        ))
                    }
                    .setNegativeButton("Daha sonra", null)
                    .show()
            }
        }

        alan = findViewById(R.id.hatirlatmaListesi)
        durum = findViewById(R.id.txtHatirlatmaDurum)

        findViewById<Button>(R.id.btnYeniHatirlatma)
            .setOnClickListener { form(null) }

        findViewById<Button>(R.id.btnHatirlatmaGeri)
            .setOnClickListener { finish() }

        islem {}
    }

    private fun saatMetni(saat: Int, dakika: Int): String =
        String.format(Locale.getDefault(), "%02d:%02d", saat, dakika)

    private fun islem(gorev: () -> Unit) {
        if (mesgul || !OturumYoneticisi.oturumVarMi()) return

        mesgul = true
        durum.text = "İşlem yapılıyor..."

        Thread {
            try {
                gorev()

                HatirlatmaYoneticisi.senkronizeEt(applicationContext)
                val kayitlar = VeloraApi.hatirlatmalariGetir(rutinId)

                runOnUiThread {
                    mesgul = false

                    if (isFinishing || isDestroyed ||
                        !OturumYoneticisi.oturumVarMi()) return@runOnUiThread

                    alan.removeAllViews()

                    durum.text = if (kayitlar.length() == 0)
                        "Henüz hatırlatma yok."
                    else "${kayitlar.length()} hatırlatma var."

                    for (i in 0 until kayitlar.length()) {
                        val h = kayitlar.getJSONObject(i)

                        val kart = android.widget.LinearLayout(this).apply { veloraKartDuzeni() }
                        alan.addView(kart)
                        kart.addView(TextView(this).apply {
                            val saat = saatMetni(
                                h.getInt("saat"),
                                h.getInt("dakika")
                            )
                            val aktif = if (h.getBoolean("aktif"))
                                "Aktif" else "Pasif"

                            text = "${h.getString("baslik")}\n$saat • $aktif"
                            textSize = 21f
                            veloraBaslik()
                            setPadding(0, 0, 0, 8)
                        })

                        kart.addView(veloraKartButonu(this).apply {
                            text = "Düzenle"
                            setOnClickListener { form(h) }
                        })

                        kart.addView(veloraKartButonu(this).apply {
                            text = "Sil"
                            veloraTehlikeliEylem()
                            setOnClickListener {
                                com.google.android.material.dialog.MaterialAlertDialogBuilder(this@HatirlatmalarActivity)
                                    .setTitle("Hatırlatmayı sil")
                                    .setMessage("Bu hatırlatma silinsin mi?")
                                    .setNegativeButton("Vazgeç", null)
                                    .setPositiveButton("Sil") { _, _ ->
                                        islem {
                                            VeloraApi.hatirlatmaSil(
                                                rutinId, h.getInt("id")
                                            )
                                        }
                                    }.show()
                            }
                        })
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    mesgul = false
                    if (!isFinishing && !isDestroyed) {
                        durum.text = HataYoneticisi.mesaj(e)
                    }
                }
            }
        }.start()
    }

    private fun form(h: JSONObject?) {
        if (mesgul) return

        var saat = h?.optInt("saat", 8) ?: 8
        var dakika = h?.optInt("dakika", 0) ?: 0

        val alan = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 16)
        }

        val baslik = EditText(this).apply {
            hint = "Hatırlatma başlığı"
            setSingleLine(true)
            setText(h?.optString("baslik") ?: "Bakım zamanı")
        }

        val saatButonu = veloraKartButonu(this).apply {
            text = saatMetni(saat, dakika)
        }

        saatButonu.setOnClickListener {
            TimePickerDialog(
                this,
                { _, yeniSaat, yeniDakika ->
                    saat = yeniSaat
                    dakika = yeniDakika
                    saatButonu.text = saatMetni(saat, dakika)
                },
                saat,
                dakika,
                true
            ).show()
        }

        val aktif = CheckBox(this).apply {
            text = "Hatırlatma aktif"
            isChecked = h?.optBoolean("aktif", true) ?: true
        }

        alan.addView(baslik)
        alan.addView(saatButonu)
        alan.addView(aktif)

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Günlük bakım hatırlatması")
            .setView(alan)
            .setNegativeButton("Vazgeç", null)
            .setPositiveButton("Kaydet", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {
                    val metin = baslik.text.toString().trim()

                    if (metin.isEmpty() || metin.length > 150) {
                        baslik.error = "1-150 karakter giriniz."
                        return@setOnClickListener
                    }

                    val veri = JSONObject().apply {
                        put("baslik", metin)
                        put("saat", saat)
                        put("dakika", dakika)
                        put("aktif", aktif.isChecked)
                    }

                    dialog.dismiss()

                    islem {
                        if (h == null) {
                            VeloraApi.hatirlatmaEkle(rutinId, veri)
                        } else {
                            VeloraApi.hatirlatmaGuncelle(
                                rutinId, h.getInt("id"), veri
                            )
                        }
                    }
                }
        }

        dialog.show()
    }
}
