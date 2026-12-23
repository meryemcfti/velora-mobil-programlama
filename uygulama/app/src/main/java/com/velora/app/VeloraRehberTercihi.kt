package com.velora.app

import android.content.Context

object VeloraRehberTercihi {

    private const val DOSYA = "velora_rehber_tercihleri"

    fun gosterilmeli(context: Context): Boolean {
        val id = OturumYoneticisi.kullaniciId

        if (id <= 0 || !OturumYoneticisi.oturumVarMi()) {
            return false
        }

        return !context.getSharedPreferences(
            DOSYA, Context.MODE_PRIVATE
        ).getBoolean("gizle_$id", false)
    }

    fun birDahaGosterme(context: Context, id: Int) {
        if (id <= 0 ||
            id != OturumYoneticisi.kullaniciId ||
            !OturumYoneticisi.oturumVarMi()) return

        context.getSharedPreferences(
            DOSYA, Context.MODE_PRIVATE
        ).edit()
            .putBoolean("gizle_$id", true)
            .apply()
    }
}
