package com.eren.cirak.veri

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** Gerçek Room şemasıyla (bellek içi) depo ve kural testleri. */
@RunWith(RobolectricTestRunner::class)
class VeritabaniTest {
    private val bolge = ZoneId.of("Europe/Istanbul")
    private val bugun = LocalDate.of(2026, 12, 1)
    private var simdi = bugun.atTime(19, 0).atZone(bolge).toInstant().toEpochMilli()
    private lateinit var db: CirakVeritabani
    private lateinit var paketler: PaketDeposu
    private lateinit var gorevler: GorevDeposu
    private val ilkPaket = File("src/main/assets/ilk-paket.cirak").readText()

    private fun key(id: String) = "ag-temelleri-1/$id"

    @Before
    fun kur() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CirakVeritabani::class.java).allowMainThreadQueries().build()
        paketler = PaketDeposu(db) { simdi }
        gorevler = GorevDeposu(db, { simdi }, { bolge })
    }

    @After
    fun kapat() = db.close()

    @Test
    fun `ilk paket bir kez yuklenir ve kilitler dogru`() = runBlocking {
        assertNotNull(paketler.ilkPaketiYukle(ilkPaket))
        assertNull("İkinci açılışta tekrar yüklenmemeli", paketler.ilkPaketiYukle(ilkPaket))
        val d = gorevler.durumlar.first()
        assertEquals(15, d.size)
        assertEquals(key("ag-01"), d.first().gorev.key)
        assertTrue(d.first { it.gorev.key == key("ag-03") }.kilitli)
        assertFalse(d.first { it.gorev.key == key("ag-01") }.kilitli)
        assertEquals(SecimSonucu.Secildi(key("ag-01"), false), gorevler.sec(Enerji.YORGUN, bugun))
        assertEquals(SecimSonucu.Secildi(key("ag-02"), false), gorevler.sec(Enerji.NORMAL, bugun))
        assertEquals(SecimSonucu.Secildi(key("ag-02"), false), gorevler.sec(Enerji.ENERJIK, bugun))
    }

    @Test
    fun `gorev bitince sonraki kilit acilir ve defter kaydi olusur`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        gorevler.acildi(key("ag-02"))
        simdi += 7 * 60_000
        gorevler.tamamla(key("ag-02"), "İkisi de 192.168.1 ile başlıyor.", null)
        val d = gorevler.durumlar.first()
        assertFalse(d.first { it.gorev.key == key("ag-03") }.kilitli)
        val i = d.first { it.gorev.key == key("ag-02") }.ilerleme!!
        assertEquals(IlerlemeDurumu.BITTI.kod, i.durum)
        assertEquals(7, i.sureDk)

        gorevler.acildi(key("ag-01"))
        gorevler.tamamla(key("ag-01"), null, mapOf("ip" to "192.168.1.35"))
        val kayitlar = gorevler.defterKayitlari("{tarih} %1\$s {not}").first()
        assertEquals(2, kayitlar.size)
        val ag01 = kayitlar.first { it.gorevKey == key("ag-01") }
        assertEquals("01.12.2026 tarihinde Samsung telefonumun ayarlarından ev ağındaki IP adresini (192.168.1.35) buldum.", ag01.hikaye)
        assertEquals("#5B8CFF", ag01.renk)
    }

    @Test
    fun `soru iki kez yanlis cevaplaninca tekrar kuyruguna girer`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        val soru = key("destek-01")
        gorevler.acildi(soru)
        assertEquals(SoruSonucu.TEKRAR_DENE, gorevler.soruCevapla(soru, dogru = false, ipucuSayisi = 2))
        assertEquals(1, db.dao().ilerleme(soru)!!.acilanIpucu)
        assertEquals(SoruSonucu.YANLIS_BITTI, gorevler.soruCevapla(soru, dogru = false, ipucuSayisi = 2))
        val i = db.dao().ilerleme(soru)!!
        assertEquals(IlerlemeDurumu.TEKRAR.kod, i.durum)
        assertEquals(bugun.plusDays(3).toString(), i.tekrarTarihi)
        // Tekrar kuyruğundaki görev bağımlısının (destek-02) kilidini açar.
        assertFalse(gorevler.durumlar.first().first { it.gorev.key == key("destek-02") }.kilitli)
        // Üç gün sonra yorgun enerjide önce tekrar zamanı gelen soru önerilir.
        assertEquals(SecimSonucu.Secildi(soru, tekrar = true), gorevler.sec(Enerji.YORGUN, bugun.plusDays(3)))
        // Yeni denemede ilk cevap doğruysa tam puan.
        assertEquals(SoruSonucu.DOGRU, gorevler.soruCevapla(soru, dogru = true, ipucuSayisi = 2))
        assertEquals(2, db.dao().ilerleme(soru)!!.puan)
    }

    @Test
    fun `senaryo gecme puaninin altinda kalirsa tekrar kuyruguna girer`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        val s = key("destek-02")
        gorevler.acildi(s)
        assertFalse(gorevler.senaryoBitir(s, puan = 2, gecmePuani = 6))
        assertEquals(IlerlemeDurumu.TEKRAR.kod, db.dao().ilerleme(s)!!.durum)
        assertTrue(gorevler.senaryoBitir(s, puan = 8, gecmePuani = 6))
        assertEquals(IlerlemeDurumu.BITTI.kod, db.dao().ilerleme(s)!!.durum)
    }

    @Test
    fun `paket guncellemesi ilerlemeyi korur ve cikarilan gorevi arsivler`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        gorevler.acildi(key("ag-01"))
        gorevler.tamamla(key("ag-01"), "not", mapOf("ip" to "192.168.1.35"))

        // Aynı sürüm: zaten yüklü.
        assertTrue(paketler.onizle(ilkPaket) is Onizleme.ZatenYuklu)

        // Sürüm 2: ag-09 çıkarıldı, ag-01'in başlığı değişti.
        val v2 = ilkPaket
            .replace("\"paket_surumu\": 1", "\"paket_surumu\": 2")
            .replace("\"baslik\": \"Telefonunun IP adresini bul\"", "\"baslik\": \"Telefonunun IP adresini bul (yeni)\"")
        val v2SonGorevsiz = v2.substring(0, v2.indexOf("    {\n      \"id\": \"ag-09\"")).trimEnd().removeSuffix(",") + "\n  ]\n}\n"
        val o = paketler.onizle(v2SonGorevsiz)
        assertTrue("Önizleme: $o", o is Onizleme.Hazir)
        o as Onizleme.Hazir
        assertEquals(0, o.plan.yeniGorevSayisi)
        assertEquals(14, o.plan.guncellenenGorevSayisi)
        assertEquals(listOf(key("ag-09")), o.plan.arsivlenecek)
        assertEquals(1, o.plan.eskiSurum)
        assertTrue(paketler.uygula(o.plan))

        val d = gorevler.durumlar.first()
        assertEquals(14, d.size)
        val ag01 = d.first { it.gorev.key == key("ag-01") }
        assertEquals("Telefonunun IP adresini bul (yeni)", ag01.gorev.baslik)
        assertTrue("İlerleme korunmalı", ag01.bitti)
        assertTrue(db.dao().gorev(key("ag-09"))!!.arsiv)
        // Defter kaydı kaybolmaz.
        assertEquals(1, gorevler.defterKayitlari("{tarih}").first().size)
    }

    @Test
    fun `yeni paket mevcut module baglanir ve yildizlar birlesir`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        val ikinci = """
            {"format":"cirak","surum":1,
             "paket":{"id":"ag-temelleri-2","ad":"Ağ 2","aciklama":"Devam","paket_surumu":1},
             "moduller":[{"id":"ag","ad":"Ev Ağı","renk":"#4A7BF0",
               "takimyildiz":{"yildizlar":[{"gorev":"ag-10","x":0.5,"y":0.9}]}}],
             "gorevler":[{"id":"ag-10","modul":"ag","baslik":"Yeni","enerji":"yorgun","sure_dk":5,"tur":"kesif",
               "hedef":"h","kontrol":{"not_istemi":"?"}}]}
        """.trimIndent()
        val o = paketler.onizle(ikinci) as Onizleme.Hazir
        assertTrue(o.plan.yeniModuller.isEmpty())
        assertEquals(listOf("ag"), o.plan.guncellenenModuller.map { it.id })
        assertTrue(paketler.uygula(o.plan))
        val modul = gorevler.moduller.first().getValue("ag")
        assertEquals("#4A7BF0", modul.renk)
        assertEquals("router", modul.simge) // simge verilmedi: eskisi korunur
        assertEquals("Ağ Kuşağı", modul.takimyildizAd)
        assertEquals(10, gorevler.yildizlar.first().count { it.modulId == "ag" })
        // Paket sırası: önce eski paketin görevleri.
        assertEquals("ag-temelleri-2/ag-10", gorevler.durumlar.first().last().gorev.key)
    }

    @Test
    fun `enerji kaydi gunde bir tane tutulur`() = runBlocking {
        gorevler.enerjiKaydet(bugun, Enerji.YORGUN)
        gorevler.enerjiKaydet(bugun, Enerji.NORMAL)
        assertEquals(listOf(EnerjiKaydiEntity("2026-12-01", "normal")), db.dao().enerjiKayitlari())
        assertTrue(gorevler.bugunEnerjiVarMi(bugun))
    }

    @Test
    fun `arsivlenen gorev yeni surumde geri gelirse arsivden cikar ve ilerlemesi korunur`() = runBlocking {
        paketler.ilkPaketiYukle(ilkPaket)
        gorevler.tamamla(key("ag-09"), "DNS'i öğrendim", null)
        fun surum(n: Int) = ilkPaket.replace("\"paket_surumu\": 1", "\"paket_surumu\": $n")
        val v2 = surum(2).let { it.substring(0, it.indexOf("    {\n      \"id\": \"ag-09\"")).trimEnd().removeSuffix(",") + "\n  ]\n}\n" }
        assertTrue(paketler.uygula((paketler.onizle(v2) as Onizleme.Hazir).plan))
        assertTrue(db.dao().gorev(key("ag-09"))!!.arsiv)

        val o3 = paketler.onizle(surum(3)) as Onizleme.Hazir
        assertEquals(0, o3.plan.yeniGorevSayisi)
        assertEquals(15, o3.plan.guncellenenGorevSayisi)
        assertTrue(o3.plan.arsivlenecek.isEmpty())
        assertTrue(paketler.uygula(o3.plan))
        assertFalse(db.dao().gorev(key("ag-09"))!!.arsiv)
        assertTrue(gorevler.durumlar.first().first { it.gorev.key == key("ag-09") }.bitti)
        // Düşük sürüm reddedilir.
        assertTrue(paketler.onizle(surum(2)) is Onizleme.ZatenYuklu)
    }
}
