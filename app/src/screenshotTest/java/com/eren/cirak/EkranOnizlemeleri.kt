package com.eren.cirak

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxSize
import com.android.tools.screenshot.PreviewTest
import com.eren.cirak.alan.BildirimAyari
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.format.PaketOkuyucu
import com.eren.cirak.ui.ayarlar.AyarlarIcerik
import com.eren.cirak.ui.bugun.BugunDurumu
import com.eren.cirak.ui.bugun.BugunIcerik
import com.eren.cirak.ui.bugun.GorevKarti
import com.eren.cirak.ui.bugun.HaftalikDurum
import com.eren.cirak.ui.defter.DefterIcerik
import com.eren.cirak.ui.harita.HaritaIcerik
import com.eren.cirak.ui.haftalik.HaftalikIcerik
import com.eren.cirak.ui.haftalik.HaftalikSayfaCizici
import com.eren.cirak.ui.haftalik.HaftalikSayfaIcerik
import com.eren.cirak.ui.haftalik.haftalikSayfaVerisi
import com.eren.cirak.ui.haftalik.sayfaMetinleri
import com.eren.cirak.alan.HaftalikPlan
import com.eren.cirak.alan.PlanAdayi
import com.eren.cirak.veri.GorevDeposu
import com.eren.cirak.veri.listeCoz
import com.eren.cirak.ui.harita.HaritaOlusturucu
import com.eren.cirak.veri.CizgiEntity
import com.eren.cirak.veri.GorevDurumu
import com.eren.cirak.veri.YildizEntity
import com.eren.cirak.veri.varlik
import com.eren.cirak.ui.karsilama.IzinEkrani
import com.eren.cirak.ui.oynatici.OynaticiIcerik
import com.eren.cirak.ui.oynatici.SenaryoAdimi
import com.eren.cirak.ui.oynatici.SenaryoOturumu
import com.eren.cirak.ui.oynatici.Yerel
import com.eren.cirak.ui.paketler.OnizlemeIcerigi
import com.eren.cirak.ui.paketler.PaketOzeti
import com.eren.cirak.ui.paketler.PaketlerIcerik
import com.eren.cirak.ui.tema.CirakTemasi
import com.eren.cirak.ui.tema.ModulTemasi
import com.eren.cirak.veri.AyarDegerleri
import com.eren.cirak.veri.DefterKaydi
import com.eren.cirak.veri.IceAktarmaPlani
import com.eren.cirak.veri.IceAktarmaPlanlayici
import com.eren.cirak.veri.IlerlemeEntity
import com.eren.cirak.veri.Onizleme
import com.eren.cirak.veri.PaketEntity
import com.eren.cirak.veri.SoruSonucu
import com.eren.cirak.veri.TemaSecimi
import com.eren.cirak.veri.haritaJson
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private const val W = 384
private const val H = 832
private const val UZUN = 1900
private val SIMDI = System.currentTimeMillis()

@Composable
private fun Koyu(icerik: @Composable () -> Unit) = CirakTemasi(karanlik = true, content = icerik)

@Composable
private fun Acik(icerik: @Composable () -> Unit) = CirakTemasi(karanlik = false, content = icerik)

@Composable
private fun Zemin(icerik: @Composable () -> Unit) =
    androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.background, content = icerik)

private val ARALIKLAR = mapOf(Enerji.YORGUN to 5..10, Enerji.NORMAL to 5..15, Enerji.ENERJIK to 20..25)

private fun kart(id: String, bitti: Boolean = false, baslandi: Boolean = false): GorevKarti {
    val g = OrnekVeri.gorev(id)
    val m = OrnekVeri.paket.moduller.first { it.id == g.modul }
    return GorevKarti(g.id, g.baslik, g.hedef, m.ad, m.renk, m.simge, g.sureDk, g.cihaz, tekrar = false, baslandi = baslandi, bitti = bitti)
}

@Composable
private fun Bugun(d: BugunDurumu, sonuc: SecimSonucu? = null, saat: Int = 19) = BugunIcerik(
    d = d, sonuc = sonuc, snackbar = remember { SnackbarHostState() }, yenidenSec = false, onYenidenSec = {}, onEnerji = {},
    onBasla = {}, onBaska = {}, onSiradaki = {}, onYineDe = {}, onYeniPaket = {}, onPanodan = {}, saat = saat,
)

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Bugun1EnerjiSecimi() = Koyu { Bugun(BugunDurumu("Eren", ARALIKLAR, null, true, null, null)) }

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Bugun2GorevKarti() = Koyu { Bugun(BugunDurumu("Eren", ARALIKLAR, kart("ag-01"), true, null, null)) }

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Bugun3Tamam() = Koyu { Bugun(BugunDurumu("Eren", ARALIKLAR, kart("ag-02", bitti = true), false, HaftalikDurum(1, 15, false), null), saat = 11) }

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Bugun4HepsiBittiAcik() = Acik {
    Bugun(BugunDurumu("Eren", emptyMap(), null, true, null, null), SecimSonucu.HepsiBitti(1, LocalDate.now().plusDays(3)), saat = 8)
}

@Composable
private fun Oynatici(id: String, ilerleme: IlerlemeEntity?, yerel: Yerel, kilitli: Boolean = false, eksik: List<String> = emptyList(), baska: Boolean = false) {
    val v = OrnekVeri.veri(id, kilitli, eksik)
    ModulTemasi(v.renk) { OynaticiIcerik(v, ilerleme, yerel, baska, OrnekVeri.bosEylemler, geri = {}) }
}

private fun ilerleme(id: String, vararg degistir: (IlerlemeEntity) -> IlerlemeEntity): IlerlemeEntity {
    var i = IlerlemeEntity("ag-temelleri-1/$id", "yarim", acilis = SIMDI - 10 * 60_000)
    degistir.forEach { i = it(i) }
    return i
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici5Giris() = Koyu {
    Oynatici("ag-01", ilerleme("ag-01"), Yerel(girisler = mapOf("ip" to "192.168.1.35")), baska = true)
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici6SoruYanlis() = Koyu {
    Oynatici(
        "ag-04",
        ilerleme("ag-04", { it.copy(deneme = 1, acilanIpucu = 1, yanlisSayisi = 1, sonIpucuAcilis = SIMDI - 10 * 60_000) }),
        Yerel(soruSonucu = SoruSonucu.TEKRAR_DENE),
    )
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici7UygulamaAcik() = Acik {
    Oynatici("ag-02", ilerleme("ag-02"), Yerel(isaretler = setOf(0, 1), not = "İkisi de 192.168.1 ile başlıyor."))
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici8Kesif() = Koyu {
    Oynatici("ag-06", ilerleme("ag-06"), Yerel(not = "Power ve Wi-Fi yanıyor, İnternet ışığı sabit yeşil."))
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici9Senaryo() = Koyu {
    val k = OrnekVeri.gorev("destek-02").kontrol as com.eren.cirak.format.SenaryoKontrol
    val d1 = k.dugumler.first { it.id == "d1" }
    val ilk = d1.secenekler[0]
    Oynatici(
        "destek-02",
        IlerlemeEntity("ag-temelleri-1/destek-02", "yarim", acilis = SIMDI - 10 * 60_000),
        Yerel(senaryo = SenaryoOturumu("d2", listOf(SenaryoAdimi(d1.musteri, ilk.metin, ilk.geriBildirim)), ilk.puan)),
    )
}

@PreviewTest
@Preview(widthDp = W, heightDp = UZUN)
@Composable
fun Oynatici10Bitti() = Koyu {
    Oynatici(
        "ag-03",
        ilerleme("ag-03", {
            it.copy(durum = "bitti", bitis = SIMDI, deneme = 1, girislerJson = haritaJson(mapOf("gecit" to "192.168.1.1", "pc_ip" to "192.168.1.20")))
        }),
        Yerel(yeniTamamlandi = true),
    )
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Oynatici11Kilitli() = Koyu { Oynatici("ag-04", null, Yerel(), kilitli = true, eksik = listOf("Modeminin adresini bul")) }

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun IceAktarma12Hazir() = Koyu {
    val p = OrnekVeri.paket
    val plan = IceAktarmaPlanlayici.planla(p, null, emptyList(), emptyMap(), SIMDI) as IceAktarmaPlani.Hazir
    Zemin { OnizlemeIcerigi(Onizleme.Hazir(p, plan, emptyList()), remember { SnackbarHostState() }, onEkle = {}, onVazgec = {}) }
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun IceAktarma13Hatali() = Koyu {
    val bozuk = OrnekVeri.metin
        .replace("\"enerji\": \"yorgun\"", "\"enerji\": \"uykulu\"")
        .replace("\"#FFB86B\"", "\"turuncu\"")
    val sonuc = PaketOkuyucu.oku(bozuk)
    Zemin { OnizlemeIcerigi(Onizleme.Hatali(sonuc.hatalar.take(4), sonuc.uyarilar), remember { SnackbarHostState() }, onEkle = {}, onVazgec = {}) }
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Defter14Kayitlar() = Koyu {
    val kayitlar = listOf("ag-03" to "03.12.2026 tarihinde ev ağımın ağ geçidini (192.168.1.1) ve bilgisayarımın IP adresini (192.168.1.20) belirledim.",
        "windows-01" to "02.12.2026 tarihinde Görev Yöneticisi ile bilgisayarımın işlemci ve bellek kullanımını inceledim. Chrome 1,2 GB kullanıyordu.",
        "ag-01" to "01.12.2026 tarihinde Samsung telefonumun ayarlarından ev ağındaki IP adresini (192.168.1.35) buldum.")
        .mapIndexed { i, (id, hikaye) ->
            val g = OrnekVeri.gorev(id)
            val m = OrnekVeri.paket.moduller.first { it.id == g.modul }
            DefterKaydi("ag-temelleri-1/$id", g.baslik, m.id, m.ad, m.renk, SIMDI - i * 86_400_000L, hikaye, g.kanit.cvSatiri, g.kanit.beceriler)
        }
    DefterIcerik(kayitlar, gorevAc = {})
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Paketler15() = Koyu {
    val b = OrnekVeri.paket.bilgi
    val p = PaketEntity(b.id, b.ad, b.aciklama, b.paketSurumu, b.yazar, b.karsilama, b.haftalikOdak, SIMDI)
    PaketlerIcerik(listOf(PaketOzeti(p, 4, 15, OrnekVeri.paket.moduller.map { it.renk })), remember { SnackbarHostState() }, {}, {}, {})
}

@PreviewTest
@Preview(widthDp = W, heightDp = 1400)
@Composable
fun Ayarlar16() = Koyu {
    AyarlarIcerik(
        a = AyarDegerleri(ad = "Eren", tema = TemaSecimi.KOYU, bildirim = BildirimAyari(), izinSoruldu = true),
        sonraki = ZonedDateTime.now(ZoneId.of("Europe/Istanbul")).plusDays(1).withHour(18).withMinute(30),
        izinVar = false,
        geri = {}, onIzinIste = {}, onAd = {}, onTema = {}, onBildirim = {}, onDeneme = {}, onSistemAyarlari = {},
    )
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Izin17() = Koyu { IzinEkrani(onBitti = {}) }

private fun ornekKayitlar(): List<DefterKaydi> = listOf(
    "ag-03" to "03.12.2026 tarihinde ev ağımın ağ geçidini (192.168.1.1) ve bilgisayarımın IP adresini (192.168.1.20) belirledim.",
    "windows-01" to "02.12.2026 tarihinde Görev Yöneticisi ile bilgisayarımın işlemci ve bellek kullanımını inceledim. Chrome 1,2 GB kullanıyordu.",
    "ag-02" to "02.12.2026 tarihinde Windows bilgisayarımda ipconfig komutuyla IP adresini, alt ağ maskesini ve varsayılan ağ geçidini inceledim.",
    "destek-02" to "01.12.2026 tarihinde \"internet çalışmıyor\" şikâyetini ele alan bir Help Desk canlandırmasını 8 puanla tamamladım.",
    "ag-01" to "01.12.2026 tarihinde Samsung telefonumun ayarlarından ev ağındaki IP adresini (192.168.1.35) buldum.",
).mapIndexed { i, (id, hikaye) ->
    val g = OrnekVeri.gorev(id)
    val m = OrnekVeri.paket.moduller.first { it.id == g.modul }
    DefterKaydi("ag-temelleri-1/$id", g.baslik, m.id, m.ad, m.renk, SIMDI - i * 86_400_000L, hikaye, g.kanit.cvSatiri, g.kanit.beceriler)
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun Harita18() = Koyu {
    val p = OrnekVeri.paket
    val bitenler = setOf("ag-01", "ag-02", "ag-03", "ag-06")
    val durumlar = p.gorevler.mapIndexed { i, g ->
        val ilerleme = when {
            g.id in bitenler -> IlerlemeEntity("ag-temelleri-1/${g.id}", "bitti", bitis = SIMDI)
            g.id == "ag-04" -> IlerlemeEntity("ag-temelleri-1/${g.id}", "tekrar", tekrarSayisi = 1)
            g.id == "ag-05" -> IlerlemeEntity("ag-temelleri-1/${g.id}", "yarim")
            else -> null
        }
        GorevDurumu(g.varlik(p.bilgi.id, i), ilerleme, kilitli = g.id in setOf("ag-07", "ag-09"), paketSirasi = 0)
    }
    val yildizlar = p.moduller.flatMap { m -> m.takimyildiz!!.yildizlar.map { YildizEntity(m.id, "ag-temelleri-1/${it.gorev}", it.x, it.y) } }
    val cizgiler = p.moduller.flatMap { m -> m.takimyildiz!!.cizgiler.map { (a, b) -> CizgiEntity(m.id, "ag-temelleri-1/$a", "ag-temelleri-1/$b") } }
    HaritaIcerik(HaritaOlusturucu.olustur(durumlar, OrnekVeri.modulVarliklari, yildizlar, cizgiler), gorevAc = {}, parlama = false)
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun DefterCv19() = Koyu { DefterIcerik(ornekKayitlar(), gorevAc = {}, baslangicSekmesi = 1) }

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun DefterHikayeler20() = Koyu { DefterIcerik(ornekKayitlar(), gorevAc = {}, baslangicSekmesi = 2) }

@Composable
private fun ornekHaftalikVeri(): com.eren.cirak.ui.haftalik.HaftalikSayfaVerisi {
    val p = OrnekVeri.paket
    val gorevVarliklari = p.gorevler.mapIndexed { i, g -> g.varlik(p.bilgi.id, i) }
    val ilerlemeler = listOf(IlerlemeEntity("ag-temelleri-1/ag-01", "bitti", bitis = SIMDI))
    val paketVarligi = PaketEntity(p.bilgi.id, p.bilgi.ad, p.bilgi.aciklama, 1, null, null, p.bilgi.haftalikOdak, 0)
    val durumlar = GorevDeposu.durumlariHesapla(gorevVarliklari, ilerlemeler, listOf(paketVarligi))
    val bugun = LocalDate.of(2026, 12, 2)
    val adaylar = durumlar.map { d ->
        PlanAdayi(d.gorev.key, d.gorev.modulId, d.paketSirasi, d.gorev.sira, d.enerji, d.gorev.sureDk, d.durum, d.tekrarTarihi,
            listeCoz(d.gorev.onkosulJson), d.bitti)
    }
    val secilen = HaftalikPlan.oner(adaylar, bugun).map { key -> durumlar.first { it.gorev.key == key } }
    val haftaBasi = HaftalikPlan.haftaBasi(bugun)
    val icerik = HaftalikIcerik(
        odak = p.bilgi.haftalikOdak,
        haftaBasi = haftaBasi,
        gorevler = secilen.map { it to OrnekVeri.modulVarliklari[it.gorev.modulId] },
        enerjiler = mapOf(haftaBasi to Enerji.YORGUN, haftaBasi.plusDays(1) to Enerji.NORMAL),
    )
    return haftalikSayfaVerisi(icerik, bugun)
}

@PreviewTest
@Preview(widthDp = W, heightDp = H)
@Composable
fun HaftalikSayfa21() = Koyu {
    val bmp = HaftalikSayfaCizici.bitmap(ornekHaftalikVeri(), sayfaMetinleri(), 2f)
    HaftalikSayfaIcerik(bmp.asImageBitmap(), hazir = true, geri = {}, onYazdir = {}, onPdf = {})
}

@PreviewTest
@Preview(widthDp = 595, heightDp = 842)
@Composable
fun HaftalikSayfaA4_22() = Koyu {
    val bmp = HaftalikSayfaCizici.bitmap(ornekHaftalikVeri(), sayfaMetinleri(), 2f)
    androidx.compose.foundation.Image(bmp.asImageBitmap(), contentDescription = null, modifier = androidx.compose.ui.Modifier.fillMaxSize())
}
