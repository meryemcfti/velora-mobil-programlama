package com.velora.app

object OturumYoneticisi {

    @Volatile
    private var token: String? = null

    @Volatile
    var rehberBuOturumdaGosterildi = false
        internal set

    @Volatile
    var kullaniciId: Int = 0
        private set

    @Volatile
    var kullaniciAdi: String = ""
        private set

    @Synchronized
    fun oturumAc(yeniToken: String, ad: String, id: Int) {
        require(id > 0) { "Gecersiz kullanici kimligi" }
        kullaniciId = id
        rehberBuOturumdaGosterildi = false
        kullaniciAdi = ad
        token = yeniToken
    }

    fun tokenGetir(): String? = token

    fun oturumVarMi(): Boolean = !token.isNullOrBlank()

    @Synchronized
    fun oturumKapat() {
        token = null
        kullaniciAdi = ""
        kullaniciId = 0
        rehberBuOturumdaGosterildi = false
    }

    @Synchronized
    fun gecersizOturumuKapat(istekTokeni: String?) {
        if (istekTokeni != null && token == istekTokeni) {
            oturumKapat()
        }
    }
}
