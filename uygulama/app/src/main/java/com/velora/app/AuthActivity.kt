package com.velora.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

abstract class AuthActivity : AppCompatActivity() {

    protected abstract val kayitModu: Boolean

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)

        val ad = findViewById<EditText>(R.id.edtAd)
        val email = findViewById<EditText>(R.id.edtEmail)
        val sifre = findViewById<EditText>(R.id.edtSifre)
        val baslik = findViewById<TextView>(R.id.txtBaslik)
        val durum = findViewById<TextView>(R.id.txtDurum)
        val onay = findViewById<Button>(R.id.btnOnay)
        val gecis = findViewById<Button>(R.id.btnGecis)
        val progress = findViewById<ProgressBar>(R.id.progressAuth)

        baslik.text = if (kayitModu) "Hesap oluştur" else "Hoş geldiniz"
        onay.text = if (kayitModu) "Kayıt ol" else "Giriş yap"
        gecis.text = if (kayitModu) "Zaten hesabım var" else "Yeni hesap oluştur"

        ad.visibility = if (kayitModu) View.VISIBLE else View.GONE

        gecis.setOnClickListener {
            if (kayitModu) {
                finish()
            } else {
                startActivity(Intent(this, KayitActivity::class.java))
            }
        }

        onay.setOnClickListener {
            val adDegeri = ad.text.toString().trim()
            val emailDegeri = email.text.toString().trim()
            val sifreDegeri = sifre.text.toString()

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailDegeri).matches()) {
                email.error = "Geçerli bir e-posta giriniz."
                return@setOnClickListener
            }

            if (sifreDegeri.isEmpty() ||
                (kayitModu && sifreDegeri.length < 8)) {
                sifre.error = if (kayitModu)
                    "Şifre en az 8 karakter olmalıdır."
                else "Şifrenizi giriniz."
                return@setOnClickListener
            }

            if (kayitModu && adDegeri.length < 2) {
                ad.error = "Adınızı giriniz."
                return@setOnClickListener
            }

            onay.isEnabled = false
            gecis.isEnabled = false
            progress.visibility = View.VISIBLE
            durum.text = "İşlem yapılıyor..."

            Thread {
                try {
                    if (kayitModu) {
                        VeloraApi.kayitOl(adDegeri, emailDegeri, sifreDegeri)
                    }

                    VeloraApi.girisYap(emailDegeri, sifreDegeri)

                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            val intent = Intent(this, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            durum.text = e.message ?: "İşlem başarısız."
                            onay.isEnabled = true
                            gecis.isEnabled = true
                            progress.visibility = View.GONE
                        }
                    }
                }
            }.start()
        }
    }
}
