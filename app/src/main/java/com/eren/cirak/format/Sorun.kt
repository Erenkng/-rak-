package com.eren.cirak.format

enum class Seviye { HATA, UYARI }

/** Doğrulama sorunu. `yol` JSON içindeki konumdur, ör. `gorevler[3].kontrol.alanlar[0].desen`. */
data class Sorun(val yol: String, val mesaj: String, val seviye: Seviye) {
    val metin: String get() = if (yol.isEmpty()) mesaj else "$yol: $mesaj"
    override fun toString(): String = metin
}

/** Paket okumanın sonucu. Kritik hata varsa [paket] null'dır. */
data class OkumaSonucu(val paket: Paket?, val sorunlar: List<Sorun>) {
    val hatalar: List<Sorun> get() = sorunlar.filter { it.seviye == Seviye.HATA }
    val uyarilar: List<Sorun> get() = sorunlar.filter { it.seviye == Seviye.UYARI }
    val basarili: Boolean get() = paket != null
}
