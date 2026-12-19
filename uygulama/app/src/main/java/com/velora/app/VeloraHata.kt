package com.velora.app

import java.net.SocketTimeoutException
import java.io.IOException

class VeloraHata(
    val kod: Int,
    mesaj: String
) : Exception(mesaj)

object HataYoneticisi {

    fun httpMesaji(
        kod: Int,
        yetkili: Boolean = true
    ): String = when (kod) {

        400 -> "İstek işlenemedi."

        401 -> if (yetkili)
            "Oturumunuz sona erdi. Lütfen tekrar giriş yapın."
        else
            "E-posta veya şifre hatalı."

        403 -> "Bu işlem için yetkiniz bulunmuyor."

        404 -> "İstenen kayıt bulunamadı."

        409 -> "Bu kayıt zaten mevcut."

        413 -> "Dosya boyutu izin verilen sınırı aşıyor."

        415 -> "Desteklenmeyen dosya biçimi."

        422 -> "Lütfen girdiğiniz bilgileri kontrol edin."

        429 -> "Çok fazla istek gönderdiniz. Lütfen daha sonra tekrar deneyin."

        in 500..599 ->
            "Sunucuda geçici bir sorun oluştu."

        else -> "İşlem tamamlanamadı."
    }

    fun mesaj(hata: Throwable): String = when (hata) {

        is VeloraHata ->
            hata.message ?: "İşlem tamamlanamadı."

        is SocketTimeoutException ->
            "İşlem beklenenden uzun sürdü. Lütfen tekrar deneyin."

        is IOException ->
            "Sunucuya bağlanılamadı. Bağlantınızı kontrol edin."

        else ->
            "Beklenmeyen bir sorun oluştu. Lütfen tekrar deneyin."
    }
}
