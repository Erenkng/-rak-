package com.eren.cirak.veri

import androidx.room.withTransaction
import com.eren.cirak.alan.GorevSecici
import com.eren.cirak.alan.HikayeSablonu
import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.SecimAdayi
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.format.GirisKontrol
import com.eren.cirak.format.GorevTuru
import com.eren.cirak.format.kanitCoz
import com.eren.cirak.format.kontrolCoz
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class GorevDurumu(
    val gorev: GorevEntity,
    val ilerleme: IlerlemeEntity?,
    val kilitli: Boolean,
    val paketSirasi: Int,
) {
    val durum: IlerlemeDurumu get() = IlerlemeDurumu.koddan(ilerleme?.durum)
    val enerji: Enerji get() = Enerji.koddan(gorev.enerji) ?: Enerji.NORMAL
    val tekrarTarihi: LocalDate? get() = ilerleme?.tekrarTarihi?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val bitti: Boolean get() = durum == IlerlemeDurumu.BITTI

    fun adayi() = SecimAdayi(
        key = gorev.key,
        modulId = gorev.modulId,
        paketSirasi = paketSirasi,
        sira = gorev.sira,
        enerji = enerji,
        sureDk = gorev.sureDk,
        durum = durum,
        tekrarTarihi = tekrarTarihi,
        kilitli = kilitli,
    )
}

data class DefterKaydi(
    val gorevKey: String,
    val baslik: String,
    val modulId: String,
    val modulAd: String,
    val renk: String,
    val bitis: Long,
    val hikaye: String,
    val cvSatiri: String?,
    val beceriler: List<String>,
)

class GorevDeposu(
    private val db: CirakVeritabani,
    private val saat: () -> Long = System::currentTimeMillis,
    private val bolge: () -> ZoneId = ZoneId::systemDefault,
) {
    private val dao = db.dao()

    val durumlar: Flow<List<GorevDurumu>> =
        combine(dao.aktifGorevlerAkis(), dao.ilerlemelerAkis(), dao.paketlerAkis()) { g, i, p -> durumlariHesapla(g, i, p) }

    val moduller: Flow<Map<String, ModulEntity>> = dao.modullerAkis().map { liste -> liste.associateBy { it.id } }
    val yildizlar: Flow<List<YildizEntity>> = dao.yildizlarAkis()
    val cizgiler: Flow<List<CizgiEntity>> = dao.cizgilerAkis()
    val enerjiKayitlari: Flow<List<EnerjiKaydiEntity>> = dao.enerjiKayitlariAkis()

    fun ilerlemeAkis(key: String): Flow<IlerlemeEntity?> = dao.ilerlemeAkis(key)
    fun gorevAkis(key: String): Flow<GorevEntity?> = dao.gorevAkis(key)

    suspend fun sec(
        enerji: Enerji,
        bugun: LocalDate,
        haric: Set<String> = emptySet(),
        enFazlaSureDk: Int? = null,
    ): SecimSonucu = GorevSecici.sec(durumlar.first().map { it.adayi() }, enerji, bugun, haric, enFazlaSureDk)

    suspend fun enerjiKaydet(tarih: LocalDate, enerji: Enerji) = dao.enerjiYaz(EnerjiKaydiEntity(tarih.toString(), enerji.kod))

    suspend fun bugunEnerjiVarMi(tarih: LocalDate): Boolean = dao.enerjiKaydi(tarih.toString()) != null

    suspend fun acildi(key: String) = guncelle(key) { IlerlemeKurallari.acildi(it, key, saat()) }

    suspend fun ipucuAc(key: String, ipucuSayisi: Int) =
        guncelle(key) { it?.let { i -> IlerlemeKurallari.ipucuAcildi(i, saat(), ipucuSayisi) } }

    suspend fun denemeKaydet(key: String) = guncelle(key) { it?.let(IlerlemeKurallari::denemeYapildi) }

    suspend fun soruCevapla(key: String, dogru: Boolean, ipucuSayisi: Int): SoruSonucu = db.withTransaction {
        val i = dao.ilerleme(key) ?: IlerlemeEntity(key, IlerlemeDurumu.YARIM.kod, acilis = saat())
        val (yeni, sonuc) = IlerlemeKurallari.soruCevaplandi(i, dogru, saat(), bugun(), ipucuSayisi)
        dao.ilerlemeYaz(yeni)
        sonuc
    }

    /** @return senaryo geçildiyse true. */
    suspend fun senaryoBitir(key: String, puan: Int, gecmePuani: Int): Boolean = db.withTransaction {
        val i = dao.ilerleme(key) ?: IlerlemeEntity(key, IlerlemeDurumu.YARIM.kod, acilis = saat())
        val yeni = IlerlemeKurallari.senaryoBitti(i, puan, gecmePuani, saat(), bugun())
        dao.ilerlemeYaz(yeni)
        yeni.durum == IlerlemeDurumu.BITTI.kod
    }

    suspend fun tamamla(key: String, not: String?, saklananGirisler: Map<String, String>?) = guncelle(key) {
        val i = it ?: IlerlemeEntity(key, IlerlemeDurumu.YARIM.kod, acilis = saat())
        IlerlemeKurallari.tamamlandi(i, saat(), not, saklananGirisler)
    }

    /** Biten görevlerin kanıt kayıtları, en yeni önce. Arşivlenmiş görevlerin kayıtları da korunur. */
    fun defterKayitlari(varsayilanHikaye: String): Flow<List<DefterKaydi>> =
        combine(dao.tumGorevlerAkis(), dao.ilerlemelerAkis(), dao.modullerAkis()) { gorevler, ilerlemeler, moduller ->
            val gorevHaritasi = gorevler.associateBy { it.key }
            val modulHaritasi = moduller.associateBy { it.id }
            ilerlemeler
                .filter { it.durum == IlerlemeDurumu.BITTI.kod && it.bitis != null }
                .mapNotNull { i ->
                    val g = gorevHaritasi[i.gorevKey] ?: return@mapNotNull null
                    val m = modulHaritasi[g.modulId]
                    val kanit = runCatching { kanitCoz(g.kanitJson) }.getOrNull()
                    DefterKaydi(
                        gorevKey = g.key,
                        baslik = g.baslik,
                        modulId = g.modulId,
                        modulAd = m?.ad ?: g.modulId,
                        renk = m?.renk ?: "#8AA8FF",
                        bitis = i.bitis!!,
                        hikaye = hikaye(g, i, kanit?.hikaye ?: varsayilanHikaye.replace("%1\$s", g.baslik)),
                        cvSatiri = kanit?.cvSatiri,
                        beceriler = kanit?.beceriler.orEmpty(),
                    )
                }
                .sortedByDescending { it.bitis }
        }

    private fun hikaye(g: GorevEntity, i: IlerlemeEntity, sablon: String): String {
        val tur = GorevTuru.koddan(g.tur)
        val gizli = if (tur == GorevTuru.GIRIS) {
            runCatching { (kontrolCoz(tur, g.kontrolJson) as GirisKontrol).alanlar.filter { !it.saklanir }.map { it.id }.toSet() }
                .getOrDefault(emptySet())
        } else {
            emptySet()
        }
        return HikayeSablonu.uret(
            sablon = sablon,
            tarih = Instant.ofEpochMilli(i.bitis ?: saat()).atZone(bolge()).toLocalDate(),
            not = i.notMetni,
            girisler = haritaCoz(i.girislerJson),
            gizliAlanlar = gizli,
            puan = i.puan,
        )
    }

    private fun bugun(): LocalDate = Instant.ofEpochMilli(saat()).atZone(bolge()).toLocalDate()

    private suspend fun guncelle(key: String, donustur: (IlerlemeEntity?) -> IlerlemeEntity?) {
        db.withTransaction {
            val yeni = donustur(dao.ilerleme(key))
            if (yeni != null) dao.ilerlemeYaz(yeni)
        }
    }

    companion object {
        fun durumlariHesapla(
            gorevler: List<GorevEntity>,
            ilerlemeler: List<IlerlemeEntity>,
            paketler: List<PaketEntity>,
        ): List<GorevDurumu> {
            val paketSirasi = paketler.withIndex().associate { (i, p) -> p.id to i }
            val ilerlemeHaritasi = ilerlemeler.associateBy { it.gorevKey }
            val aktif = gorevler.map { it.key }.toSet()
            // Bitmiş ya da en az bir kez denenip tekrar kuyruğuna düşmüş görevler sonrakilerin kilidini açar.
            val engelOlmayan = ilerlemeler
                .filter { it.durum == IlerlemeDurumu.BITTI.kod || it.tekrarSayisi > 0 }
                .map { it.gorevKey }
                .toSet()
            return gorevler
                .map { g ->
                    GorevDurumu(
                        gorev = g,
                        ilerleme = ilerlemeHaritasi[g.key],
                        kilitli = GorevSecici.kilitliMi(listeCoz(g.onkosulJson), engelOlmayan, aktif),
                        paketSirasi = paketSirasi[g.paketId] ?: Int.MAX_VALUE,
                    )
                }
                .sortedWith(compareBy({ it.paketSirasi }, { it.gorev.sira }))
        }
    }
}
