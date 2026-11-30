package com.eren.cirak.format

import com.eren.cirak.format.TestPaketi.SIL
import com.eren.cirak.format.TestPaketi.degistir
import com.eren.cirak.format.TestPaketi.json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PaketOkuyucuTest {

    private fun hatalar(metin: String, mevcut: Set<String> = emptySet()): List<String> {
        val sonuc = PaketOkuyucu.oku(metin, mevcut)
        assertNull("Bozuk paket kabul edilmemeli", sonuc.paket)
        return sonuc.hatalar.map { it.metin }
    }

    private fun hataIcerir(metin: String, beklenen: String, mevcut: Set<String> = emptySet()) {
        val liste = hatalar(metin, mevcut)
        assertTrue("Beklenen hata: \"$beklenen\"\nGelenler:\n${liste.joinToString("\n")}", liste.any { it.startsWith(beklenen) })
    }

    // ------------------------------------------------------------- geçerli paketler

    @Test
    fun `ilk paket hatasiz ve uyarisiz okunur`() {
        val metin = File("src/main/assets/ilk-paket.cirak").readText()
        val sonuc = PaketOkuyucu.oku(metin)
        assertEquals("Sorunlar: ${sonuc.sorunlar}", emptyList<Sorun>(), sonuc.sorunlar)
        val paket = sonuc.paket!!
        assertEquals("ag-temelleri-1", paket.bilgi.id)
        assertEquals(15, paket.gorevler.size)
        assertEquals(listOf("ag", "windows", "destek"), paket.moduller.map { it.id })
        assertEquals(GorevTuru.entries.toSet(), paket.gorevler.map { it.tur }.toSet())
        assertTrue(paket.gorevler.all { it.ipuclari.size == 2 && it.aciklama.isNotBlank() && it.kanit.cvSatiri != null })
        // Her görevin haritada bir yıldızı var.
        val yildizlar = paket.moduller.flatMap { m -> m.takimyildiz!!.yildizlar.map { it.gorev } }.toSet()
        assertEquals(paket.gorevler.map { it.id }.toSet(), yildizlar)
    }

    @Test
    fun `format spesifikasyonu asset olarak mevcut`() {
        val spec = File("src/main/assets/cirak_format_v1.md").readText()
        assertTrue(spec.contains("\"format\": \"cirak\""))
        Simgeler.adlar.forEach { assertTrue("Spesifikasyonda simge eksik: $it", spec.contains("`$it`")) }
    }

    @Test
    fun `temel paket okunur`() {
        val sonuc = PaketOkuyucu.oku(TestPaketi.temel)
        assertEquals(emptyList<Sorun>(), sonuc.sorunlar)
        val paket = sonuc.paket!!
        assertEquals(5, paket.gorevler.size)
        val giris = paket.gorevler.first { it.id == "g-giris" }.kontrol as GirisKontrol
        assertTrue(giris.alanlar.single().saklanir)
        val kesif = paket.gorevler.first { it.id == "g-kesif" }.kontrol as KesifKontrol
        assertEquals(10, kesif.enAzKarakter)
        assertEquals(listOf("g-uygulama"), paket.gorevler.first { it.id == "g-soru" }.onkosul)
        val ty = paket.moduller.single().takimyildiz!!
        assertEquals(2, ty.yildizlar.size)
        assertEquals(listOf("g-uygulama" to "g-soru"), ty.cizgiler)
    }

    @Test
    fun `kontrol json gidis donus ayni kalir`() {
        val paket = PaketOkuyucu.oku(TestPaketi.temel).paket!!
        paket.gorevler.forEach { g -> assertEquals(g.kontrol, kontrolCoz(g.tur, g.kontrol.jsonMetni())) }
        paket.gorevler.forEach { g -> assertEquals(g.kanit, kanitCoz(g.kanit.jsonMetni())) }
    }

    @Test
    fun `bilinmeyen alanlar yok sayilir`() {
        val metin = degistir(
            "gelecek_alan" to 1,
            "paket.renk_temasi" to "gece",
            "gorevler[0].video" to json("""{"url": "x"}"""),
            "gorevler[2].kontrol.alanlar[0].maske" to "###",
        )
        val sonuc = PaketOkuyucu.oku(metin)
        assertEquals(emptyList<Sorun>(), sonuc.sorunlar)
    }

    @Test
    fun `sondaki virgul ve yorum satiri kabul edilir`() {
        val metin = TestPaketi.temel
            .replace("\"surum\": 1,", "\"surum\": 1, // satır yorumu")
            .replace("\"paket_surumu\": 1 }", "\"paket_surumu\": 1, /* blok yorumu */ }")
            .replace("\"liste\": [\"a\", \"b\"]", "\"liste\": [\"a\", \"b\",]")
        assertTrue(PaketOkuyucu.oku(metin).basarili)
    }

    @Test
    fun `mevcut modul pakette tanimlanmadan kullanilabilir`() {
        val metin = degistir("gorevler[2].modul" to "windows")
        assertTrue(PaketOkuyucu.oku(metin, mevcutModuller = setOf("windows")).basarili)
        hataIcerir(metin, "gorevler[2].modul: tanımsız modül \"windows\"")
    }

    // ------------------------------------------------------------- kök ve paket bilgisi

    @Test
    fun `bos metin reddedilir`() = hataIcerir("   ", "Metin boş")

    @Test
    fun `bozuk json satir ve sutun bildirir`() {
        val metin = TestPaketi.temel.replace("\"surum\": 1,", "\"surum\": 1")
        hataIcerir(metin, "JSON okunamadı (satır ")
    }

    @Test
    fun `kok nesne olmali`() = hataIcerir("[1, 2]", "Paket bir JSON nesnesi")

    @Test
    fun `format cirak olmali`() = hataIcerir(degistir("format" to "zip"), "format: \"cirak\" olmalı")

    @Test
    fun `defter dosyasi taninir`() = hataIcerir(degistir("format" to "cirak-defter"), "format: Bu bir .defter dosyası")

    @Test
    fun `daha yeni surum reddedilir`() {
        val sonuc = PaketOkuyucu.oku(degistir("surum" to 2))
        assertNull(sonuc.paket)
        assertEquals(listOf(PaketOkuyucu.YENI_SURUM_MESAJI), sonuc.sorunlar.map { it.metin })
    }

    @Test
    fun `zorunlu alan eksik`() {
        hataIcerir(degistir("paket.ad" to SIL), "paket.ad: zorunlu alan eksik")
        hataIcerir(degistir("paket.paket_surumu" to "1"), "paket.paket_surumu: tam sayı olmalı")
        hataIcerir(degistir("gorevler[1].hedef" to SIL), "gorevler[1].hedef: zorunlu alan eksik")
        hataIcerir(degistir("gorevler[1].kontrol" to SIL), "gorevler[1].kontrol: zorunlu alan eksik")
        hataIcerir(degistir("gorevler[0].baslik" to "  "), "gorevler[0].baslik: boş olamaz")
        hataIcerir(degistir("gorevler" to SIL), "gorevler: zorunlu alan eksik")
        hataIcerir(degistir("gorevler" to json("[]")), "gorevler: pakette hiç görev yok")
    }

    // ------------------------------------------------------------- id'ler ve referanslar

    @Test
    fun `id deseni denetlenir`() {
        hataIcerir(degistir("paket.id" to "Test Paketi"), "paket.id: geçersiz id \"Test Paketi\"")
        hataIcerir(degistir("moduller[0].id" to "a"), "moduller[0].id: geçersiz id \"a\"")
        hataIcerir(degistir("gorevler[3].id" to "g_kesif"), "gorevler[3].id: geçersiz id \"g_kesif\"")
    }

    @Test
    fun `yinelenen id reddedilir`() {
        hataIcerir(degistir("gorevler[3].id" to "g-giris"), "gorevler[3].id: yinelenen görev id'si \"g-giris\" (gorevler[2] ile aynı)")
        hataIcerir(
            degistir("moduller[1]" to json("""{"id": "ag", "ad": "İkinci", "renk": "#000000"}""")),
            "moduller[1].id: yinelenen modül id'si \"ag\" (moduller[0] ile aynı)",
        )
    }

    @Test
    fun `tanimsiz modul reddedilir`() = hataIcerir(degistir("gorevler[2].modul" to "yok"), "gorevler[2].modul: tanımsız modül \"yok\"")

    @Test
    fun `tanimsiz onkosul reddedilir`() =
        hataIcerir(degistir("gorevler[1].onkosul" to json("""["yok-gorev"]""")), "gorevler[1].onkosul[0]: tanımsız görev \"yok-gorev\"")

    @Test
    fun `gorev kendisine onkosul olamaz`() =
        hataIcerir(degistir("gorevler[0].onkosul" to json("""["g-uygulama"]""")), "gorevler[0].onkosul[0]: görev kendisine önkoşul olamaz")

    @Test
    fun `dongusel onkosul reddedilir`() = hataIcerir(
        degistir("gorevler[0].onkosul" to json("""["g-soru"]""")),
        "gorevler[0].onkosul: döngüsel önkoşul: g-uygulama → g-soru → g-uygulama",
    )

    @Test
    fun `uzun dongu de bulunur`() = hataIcerir(
        degistir(
            "gorevler[2].onkosul" to json("""["g-soru"]"""),
            "gorevler[3].onkosul" to json("""["g-giris"]"""),
            "gorevler[0].onkosul" to json("""["g-kesif"]"""),
        ),
        "gorevler[0].onkosul: döngüsel önkoşul: g-uygulama → g-kesif → g-giris → g-soru → g-uygulama",
    )

    // ------------------------------------------------------------- değerler

    @Test
    fun `renk bicimi denetlenir`() {
        hataIcerir(degistir("moduller[0].renk" to "mavi"), "moduller[0].renk: #RRGGBB biçiminde olmalı")
        hataIcerir(degistir("moduller[0].renk" to "#5B8CF"), "moduller[0].renk: #RRGGBB biçiminde olmalı")
        assertTrue(PaketOkuyucu.oku(degistir("moduller[0].renk" to "#5b8cff")).basarili)
    }

    @Test
    fun `enerji ve sure denetlenir`() {
        hataIcerir(degistir("gorevler[0].enerji" to "uykulu"), "gorevler[0].enerji: \"yorgun\", \"normal\" ya da \"enerjik\" olmalı")
        hataIcerir(degistir("gorevler[0].sure_dk" to 0), "gorevler[0].sure_dk: 1 ile 240 arasında olmalı")
        hataIcerir(degistir("gorevler[0].sure_dk" to 12.5), "gorevler[0].sure_dk: tam sayı olmalı")
        assertTrue(PaketOkuyucu.oku(degistir("gorevler[0].sure_dk" to 12.0)).basarili)
    }

    @Test
    fun `gecersiz regex yol ile bildirilir`() =
        hataIcerir(degistir("gorevler[2].kontrol.alanlar[0].desen" to "([a-z"), "gorevler[2].kontrol.alanlar[0].desen: geçersiz regex")

    @Test
    fun `soru dogru indeksi aralikta olmali`() {
        hataIcerir(degistir("gorevler[1].kontrol.dogru" to json("[4]")), "gorevler[1].kontrol.dogru[0]: indeks 4 aralık dışında (0–3)")
        hataIcerir(degistir("gorevler[1].kontrol.dogru" to json("[]")), "gorevler[1].kontrol.dogru: en az bir doğru cevap olmalı")
        hataIcerir(degistir("gorevler[1].kontrol.dogru" to json("[0, 2]")), "gorevler[1].kontrol.dogru: coklu false iken yalnızca bir doğru cevap olabilir")
        hataIcerir(degistir("gorevler[1].kontrol.secenekler" to json("""["tek"]""")), "gorevler[1].kontrol.secenekler: en az 2 öğe olmalı")
        val coklu = PaketOkuyucu.oku(degistir("gorevler[1].kontrol.dogru" to json("[2, 0]"), "gorevler[1].kontrol.coklu" to true))
        assertEquals(listOf(0, 2), (coklu.paket!!.gorevler[1].kontrol as SoruKontrol).dogru)
    }

    @Test
    fun `uygulama listesi bos olamaz`() =
        hataIcerir(degistir("gorevler[0].kontrol.liste" to json("[]")), "gorevler[0].kontrol.liste: en az 1 öğe olmalı")

    @Test
    fun `kesif not istemi zorunlu`() =
        hataIcerir(degistir("gorevler[3].kontrol.not_istemi" to SIL), "gorevler[3].kontrol.not_istemi: zorunlu alan eksik")

    // ------------------------------------------------------------- senaryo

    @Test
    fun `senaryo tanimsiz sonraki`() = hataIcerir(
        degistir("gorevler[4].kontrol.dugumler[0].secenekler[0].sonraki" to "d9"),
        "gorevler[4].kontrol.dugumler[0].secenekler[0].sonraki: tanımsız düğüm \"d9\"",
    )

    @Test
    fun `senaryo tanimsiz baslangic`() =
        hataIcerir(degistir("gorevler[4].kontrol.baslangic" to "d7"), "gorevler[4].kontrol.baslangic: tanımsız düğüm \"d7\"")

    @Test
    fun `senaryo dongusu reddedilir`() = hataIcerir(
        degistir("gorevler[4].kontrol.dugumler[1].secenekler[0].sonraki" to "d1"),
        "gorevler[4].kontrol.dugumler: senaryo döngü içeriyor: d1 → d2 → d1",
    )

    @Test
    fun `gecilemeyen senaryo reddedilir`() = hataIcerir(
        degistir("gorevler[4].kontrol.gecme_puani" to 5),
        "gorevler[4].kontrol.gecme_puani: geçme puanı 5 ama ulaşılabilir en yüksek puan 3",
    )

    @Test
    fun `senaryoda ulasilamayan dugum uyaridir`() {
        val metin = degistir(
            "gorevler[4].kontrol.dugumler[2]" to json("""{"id": "d3", "musteri": "yalnız", "secenekler": [{"metin": "x"}]}"""),
        )
        val sonuc = PaketOkuyucu.oku(metin)
        assertTrue(sonuc.basarili)
        assertEquals(listOf("gorevler[4].kontrol.dugumler[2]: bu düğüme hiçbir yoldan ulaşılamıyor"), sonuc.uyarilar.map { it.metin })
    }

    // ------------------------------------------------------------- uyarılar

    @Test
    fun `desteklenmeyen tur atlanir ve uyari verir`() {
        val metin = degistir(
            "gorevler[5]" to json(
                """{"id": "g-video", "modul": "ag", "baslik": "V", "enerji": "yorgun", "sure_dk": 5, "tur": "video", "hedef": "h", "kontrol": {}}""",
            ),
            "gorevler[3].onkosul" to json("""["g-video"]"""),
        )
        val sonuc = PaketOkuyucu.oku(metin)
        val paket = sonuc.paket!!
        assertEquals(listOf("g-video"), paket.atlananGorevler)
        assertEquals(5, paket.gorevler.size)
        assertTrue(paket.gorevler.first { it.id == "g-kesif" }.onkosul.isEmpty())
        val uyarilar = sonuc.uyarilar.map { it.metin }
        assertTrue(uyarilar.contains("gorevler[5].tur: desteklenmeyen tür \"video\"; görev atlandı"))
        assertTrue(uyarilar.contains("gorevler[3].onkosul[0]: önkoşul \"g-video\" desteklenmeyen bir görev; yok sayıldı"))
    }

    @Test
    fun `bilinmeyen simge uyaridir`() {
        val sonuc = PaketOkuyucu.oku(degistir("moduller[0].simge" to "uzay_gemisi"))
        assertTrue(sonuc.basarili)
        assertEquals(listOf("moduller[0].simge: bilinmeyen simge \"uzay_gemisi\"; varsayılan simge kullanılacak"), sonuc.uyarilar.map { it.metin })
    }

    @Test
    fun `hassas alan hicbir zaman saklanmaz`() {
        val metin = degistir(
            "gorevler[2].kontrol.alanlar[1]" to json("""{"id": "modem_sifresi", "etiket": "Modem şifresi", "saklanir": true}"""),
        )
        val sonuc = PaketOkuyucu.oku(metin)
        val alanlar = (sonuc.paket!!.gorevler[2].kontrol as GirisKontrol).alanlar
        assertFalse(alanlar.first { it.id == "modem_sifresi" }.saklanir)
        assertTrue(alanlar.first { it.id == "ip" }.saklanir)
        assertTrue(sonuc.uyarilar.any { it.yol == "gorevler[2].kontrol.alanlar[1]" })
    }

    @Test
    fun `gecersiz yildiz ve cizgi yok sayilir`() {
        val metin = degistir(
            "moduller[0].takimyildiz.yildizlar[2]" to json("""{"gorev": "yok", "x": 0.5, "y": 0.5}"""),
            "moduller[0].takimyildiz.yildizlar[3]" to json("""{"gorev": "g-kesif", "x": 1.4, "y": -0.2}"""),
            "moduller[0].takimyildiz.cizgiler[1]" to json("""["g-soru", "g-giris"]"""),
        )
        val sonuc = PaketOkuyucu.oku(metin)
        val ty = sonuc.paket!!.moduller.single().takimyildiz!!
        assertEquals(listOf("g-uygulama", "g-soru", "g-kesif"), ty.yildizlar.map { it.gorev })
        val kesif = ty.yildizlar.last()
        assertEquals(1f, kesif.x)
        assertEquals(0f, kesif.y)
        assertEquals(1, ty.cizgiler.size)
        assertEquals(3, sonuc.uyarilar.size)
    }

    @Test
    fun `hikayede bilinmeyen degisken uyaridir`() {
        val sonuc = PaketOkuyucu.oku(degistir("gorevler[2].kanit.hikaye" to "{tarih} {giris.ipp} {puan}"))
        assertTrue(sonuc.basarili)
        assertEquals(listOf("gorevler[2].kanit.hikaye: bilinmeyen değişken {giris.ipp}; olduğu gibi kalacak"), sonuc.uyarilar.map { it.metin })
    }

    @Test
    fun `ornek desene uymuyorsa uyari`() {
        val sonuc = PaketOkuyucu.oku(degistir("gorevler[2].kontrol.alanlar[0].ornek" to "abc"))
        assertTrue(sonuc.basarili)
        assertEquals(listOf("gorevler[2].kontrol.alanlar[0].ornek: örnek değer desene uymuyor"), sonuc.uyarilar.map { it.metin })
    }

    @Test
    fun `hatali gorev zincirleme sahte uyari uretmez`() {
        // g-uygulama'nın enerjisi bozuk: yalnızca o hata bildirilmeli; yıldızı, çizgisi ve g-soru'nun önkoşulu sorun sayılmamalı.
        val sonuc = PaketOkuyucu.oku(degistir("gorevler[0].enerji" to "uykulu"))
        assertNull(sonuc.paket)
        assertEquals(listOf("gorevler[0].enerji: \"yorgun\", \"normal\" ya da \"enerjik\" olmalı"), sonuc.sorunlar.map { it.metin })
    }
}
