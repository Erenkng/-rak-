package com.eren.cirak.alan

data class MetinParcasi(val metin: String, val kalin: Boolean = false, val kod: Boolean = false)

/**
 * Paket metinlerinde desteklenen satır içi işaretler: `**kalın**`, `` `kod` `` ve satır sonu.
 * HTML desteklenmez; kapanmayan işaretler olduğu gibi gösterilir.
 */
object ZenginMetinCozucu {
    fun coz(metin: String): List<MetinParcasi> {
        val sonuc = mutableListOf<MetinParcasi>()

        fun ekle(t: String, kalin: Boolean, kod: Boolean) {
            if (t.isEmpty()) return
            val son = sonuc.lastOrNull()
            if (son != null && son.kalin == kalin && son.kod == kod) {
                sonuc[sonuc.lastIndex] = son.copy(metin = son.metin + t)
            } else {
                sonuc += MetinParcasi(t, kalin, kod)
            }
        }

        fun isle(t: String, kalin: Boolean) {
            val tampon = StringBuilder()
            var i = 0
            while (i < t.length) {
                if (!kalin && t.startsWith("**", i)) {
                    val son = t.indexOf("**", i + 2)
                    if (son > i + 2) {
                        ekle(tampon.toString(), kalin = false, kod = false)
                        tampon.clear()
                        isle(t.substring(i + 2, son), kalin = true)
                        i = son + 2
                        continue
                    }
                }
                if (t[i] == '`') {
                    val son = t.indexOf('`', i + 1)
                    if (son > i + 1) {
                        ekle(tampon.toString(), kalin, kod = false)
                        tampon.clear()
                        ekle(t.substring(i + 1, son), kalin, kod = true)
                        i = son + 1
                        continue
                    }
                }
                tampon.append(t[i])
                i++
            }
            ekle(tampon.toString(), kalin, kod = false)
        }

        isle(metin.replace("\\n", "\n"), kalin = false)
        return sonuc
    }
}
