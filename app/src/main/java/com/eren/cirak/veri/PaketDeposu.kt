package com.eren.cirak.veri

import androidx.room.withTransaction
import com.eren.cirak.format.Paket
import com.eren.cirak.format.PaketMetniAyiklayici
import com.eren.cirak.format.PaketOkuyucu
import com.eren.cirak.format.Sorun
import kotlinx.coroutines.flow.Flow

sealed interface Onizleme {
    data class Hatali(val hatalar: List<Sorun>, val uyarilar: List<Sorun>) : Onizleme
    data class ZatenYuklu(val plan: IceAktarmaPlani.ZatenYuklu) : Onizleme
    data class Hazir(val paket: Paket, val plan: IceAktarmaPlani.Hazir, val uyarilar: List<Sorun>) : Onizleme
}

class PaketDeposu(
    private val db: CirakVeritabani,
    private val saat: () -> Long = System::currentTimeMillis,
) {
    private val dao = db.dao()

    val paketler: Flow<List<PaketEntity>> = dao.paketlerAkis()

    /** Önizleme hiçbir şey yazmaz (CIRAK_BRIEF 3.7: kullanıcı "Ekle" demeden yazılmaz). */
    suspend fun onizle(hamMetin: String): Onizleme {
        val metin = PaketMetniAyiklayici.ayikla(hamMetin)
        val moduller = dao.moduller().associateBy { it.id }
        val sonuc = PaketOkuyucu.oku(metin, moduller.keys)
        val paket = sonuc.paket ?: return Onizleme.Hatali(sonuc.hatalar, sonuc.uyarilar)
        val yuklu = dao.paket(paket.bilgi.id)
        val eskiGorevler = if (yuklu != null) dao.paketGorevleri(paket.bilgi.id) else emptyList()
        return when (val plan = IceAktarmaPlanlayici.planla(paket, yuklu, eskiGorevler, moduller, saat())) {
            is IceAktarmaPlani.ZatenYuklu -> Onizleme.ZatenYuklu(plan)
            is IceAktarmaPlani.Hazir -> Onizleme.Hazir(paket, plan, sonuc.uyarilar)
        }
    }

    /** Planı tek bir işlemde yazar. Bu arada aynı paket yüklendiyse hiçbir şey yazmaz ve false döner. */
    suspend fun uygula(plan: IceAktarmaPlani.Hazir): Boolean = db.withTransaction {
        val yuklu = dao.paket(plan.paket.id)
        if (yuklu != null && yuklu.paketSurumu >= plan.paket.paketSurumu) return@withTransaction false
        dao.paketYaz(plan.paket)
        dao.modullerYaz(plan.moduller)
        dao.yildizlarYaz(plan.yildizlar)
        dao.cizgilerYaz(plan.cizgiler)
        dao.gorevlerYaz(plan.gorevler)
        if (plan.arsivlenecek.isNotEmpty()) dao.arsivle(plan.arsivlenecek)
        true
    }

    /** İlk açılışta, veritabanı boşsa paketi doğrudan yükler. Yüklenen paketi döndürür. */
    suspend fun ilkPaketiYukle(metin: String): PaketEntity? {
        if (dao.paketSayisi() > 0) return null
        val onizleme = onizle(metin) as? Onizleme.Hazir ?: return null
        return if (uygula(onizleme.plan)) onizleme.plan.paket else null
    }
}
