package com.eren.cirak

import android.app.Application
import android.content.Context
import android.util.Log
import com.eren.cirak.bildirim.AksamZamanlayici
import com.eren.cirak.bildirim.Bildirimler
import com.eren.cirak.veri.Ayarlar
import com.eren.cirak.veri.CirakVeritabani
import com.eren.cirak.veri.GorevDeposu
import com.eren.cirak.veri.GunlukAkis
import com.eren.cirak.veri.PaketDeposu
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CirakUygulamasi : Application() {
    lateinit var konteyner: Konteyner
        private set

    override fun onCreate() {
        super.onCreate()
        konteyner = Konteyner(this)
        Bildirimler.kanalOlustur(this)
        konteyner.baslat()
    }
}

val Context.konteyner: Konteyner get() = (applicationContext as CirakUygulamasi).konteyner

/** Elle bağımlılık enjeksiyonu (Hilt bilerek kullanılmadı; uygulama küçük). */
class Konteyner(private val uygulama: Application) {
    val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val veritabani: CirakVeritabani by lazy { CirakVeritabani.olustur(uygulama) }
    val paketDeposu: PaketDeposu by lazy { PaketDeposu(veritabani) }
    val gorevDeposu: GorevDeposu by lazy { GorevDeposu(veritabani) }
    val ayarlar: Ayarlar by lazy { Ayarlar(uygulama, uygulama.getString(R.string.varsayilan_ad)) }
    val gunlukAkis: GunlukAkis by lazy { GunlukAkis(gorevDeposu, ayarlar) }
    val zamanlayici: AksamZamanlayici by lazy { AksamZamanlayici(uygulama, ayarlar) }

    /** Paylaşımdan, dosyadan ya da panodan gelen ve önizlemesi bekleyen paket metni. */
    val bekleyenIceAktarma = MutableStateFlow<String?>(null)

    private val _hazir = MutableStateFlow(false)

    /** İlk paket yüklenene kadar false. */
    val hazir: StateFlow<Boolean> = _hazir.asStateFlow()

    fun baslat() {
        kapsam.launch {
            try {
                val metin = uygulama.assets.open(ILK_PAKET).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val yuklenen = paketDeposu.ilkPaketiYukle(metin)
                if (yuklenen?.karsilama != null) ayarlar.karsilamaBekliyor(yuklenen.id)
            } catch (e: Exception) {
                Log.e("Cirak", "İlk paket yüklenemedi", e)
            } finally {
                _hazir.value = true
            }
            runCatching { zamanlayici.yenidenZamanla() }.onFailure { Log.e("Cirak", "Bildirim kurulamadı", it) }
        }
    }

    companion object {
        const val ILK_PAKET = "ilk-paket.cirak"
        const val FORMAT_SPESIFIKASYONU = "cirak_format_v1.md"
    }
}
