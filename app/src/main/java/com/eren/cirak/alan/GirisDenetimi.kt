package com.eren.cirak.alan

import com.eren.cirak.format.GirisAlani

/**
 * Giriş alanlarını yalnızca BİÇİM olarak doğrular (CIRAK_BRIEF 3.5). Değerin gerçekten doğru olduğu
 * bilinemez; arayüz bunu kullanıcıya dürüstçe söyler.
 */
object GirisDenetimi {
    enum class Sonuc { BOS, UYGUN, UYMUYOR }

    fun denetle(alan: GirisAlani, deger: String): Sonuc {
        val d = deger.trim()
        if (d.isEmpty()) return Sonuc.BOS
        val desen = alan.desen ?: return Sonuc.UYGUN
        val uyar = runCatching { Regex(desen).matches(d) }.getOrDefault(true)
        return if (uyar) Sonuc.UYGUN else Sonuc.UYMUYOR
    }

    /**
     * Gönderimde veritabanına yazılacak değerler: yalnızca `saklanir: true` alanlar.
     * Şifre, MAC adresi gibi saklanmayan alanlar burada elenir ve hiçbir yere yazılmaz.
     */
    fun saklanacaklar(alanlar: List<GirisAlani>, degerler: Map<String, String>): Map<String, String> =
        alanlar.filter { it.saklanir }.associate { it.id to degerler[it.id].orEmpty().trim() }
}
