package com.velora.app

object OturumYoneticisi {

    @Volatile
    private var token: String? = null

    @Volatile
    var kullaniciAdi: String = ""
        private set

    fun oturumAc(yeniToken: String, ad: String) {
        kullaniciAdi = ad
        token = yeniToken
    }

    fun tokenGetir(): String? = token

    fun oturumVarMi(): Boolean = !token.isNullOrBlank()

    fun oturumKapat() {
        token = null
        kullaniciAdi = ""
    }
}
