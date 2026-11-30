package com.eren.cirak.alan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class IpucuKilidiTest {
    private val acilis = 1_000_000L

    private fun durum(indeks: Int, acilan: Int = 0, deneme: Int = 0, sonIpucu: Long? = null, simdi: Long) =
        IpucuKilidi.durum(indeks, acilan, acilis, deneme, sonIpucu, simdi)

    @Test
    fun `ilk ipucu uc dakika bekler`() {
        assertEquals(IpucuKilidi.Durum.Bekliyor(2 * 60_000L), durum(0, simdi = acilis + 60_000L))
        assertEquals(IpucuKilidi.Durum.Acilabilir, durum(0, simdi = acilis + 3 * 60_000L))
    }

    @Test
    fun `deneme yapinca ilk ipucu hemen acilir`() =
        assertEquals(IpucuKilidi.Durum.Acilabilir, durum(0, deneme = 1, simdi = acilis + 1_000L))

    @Test
    fun `sonraki ipucu bir oncekinden bir dakika sonra`() {
        val ilk = acilis + 200_000L
        assertEquals(IpucuKilidi.Durum.Sirada, durum(1, acilan = 0, simdi = ilk))
        assertEquals(IpucuKilidi.Durum.Acik, durum(0, acilan = 1, sonIpucu = ilk, simdi = ilk + 1))
        assertEquals(IpucuKilidi.Durum.Bekliyor(30_000L), durum(1, acilan = 1, sonIpucu = ilk, simdi = ilk + 30_000L))
        assertEquals(IpucuKilidi.Durum.Acilabilir, durum(1, acilan = 1, sonIpucu = ilk, simdi = ilk + 60_000L))
    }
}

class TekrarKuyruguTest {
    @Test
    fun `uc sonra yedi gun`() {
        val bugun = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 12, 4), TekrarKuyrugu.sonrakiTarih(bugun, 1))
        assertEquals(LocalDate.of(2026, 12, 8), TekrarKuyrugu.sonrakiTarih(bugun, 2))
        assertEquals(LocalDate.of(2026, 12, 8), TekrarKuyrugu.sonrakiTarih(bugun, 5))
    }
}

class SonrakiBildirimTest {
    private val istanbul = ZoneId.of("Europe/Istanbul")
    private val ayar = BildirimAyari()

    private fun an(gun: Int, saat: Int, dakika: Int = 0) =
        ZonedDateTime.of(LocalDate.of(2026, 11, gun), LocalTime.of(saat, dakika), istanbul)

    // 30 Kasım 2026 Pazartesi
    @Test
    fun `hafta ici aksam`() {
        assertEquals(an(30, 18, 30), SonrakiBildirim.hesapla(an(30, 17, 0), ayar))
        assertEquals(an(30 + 0, 18, 30).plusDays(1), SonrakiBildirim.hesapla(an(30, 18, 30), ayar))
    }

    @Test
    fun `cuma aksamindan sonra cumartesi sabahi`() {
        val cuma = an(27, 19, 0)
        assertEquals(an(28, 11, 0), SonrakiBildirim.hesapla(cuma, ayar))
        assertEquals(an(29, 11, 0), SonrakiBildirim.hesapla(an(28, 12, 0), ayar))
    }

    @Test
    fun `hafta sonu kapaliysa pazartesiye atlanir`() =
        assertEquals(an(30, 18, 30), SonrakiBildirim.hesapla(an(27, 19, 0), ayar.copy(haftaSonuAcik = false)))

    @Test
    fun `ozel saat kullanilir`() =
        assertEquals(an(30, 19, 15), SonrakiBildirim.hesapla(an(30, 9, 0), ayar.copy(aksamSaati = LocalTime.of(19, 15))))

    @Test
    fun `hepsi kapaliysa bildirim yok`() =
        assertNull(SonrakiBildirim.hesapla(an(30, 9, 0), ayar.copy(aksamAcik = false, haftaSonuAcik = false)))
}

class ZenginMetinCozucuTest {
    @Test
    fun `kalin ve kod`() {
        assertEquals(
            listOf(MetinParcasi("Ayarlar", kalin = true), MetinParcasi("'ı aç, "), MetinParcasi("ipconfig", kod = true), MetinParcasi(" yaz")),
            ZenginMetinCozucu.coz("**Ayarlar**'ı aç, `ipconfig` yaz"),
        )
    }

    @Test
    fun `kalin icinde kod`() = assertEquals(
        listOf(MetinParcasi("cmd", kalin = true, kod = true), MetinParcasi(" yaz", kalin = true)),
        ZenginMetinCozucu.coz("**`cmd` yaz**"),
    )

    @Test
    fun `kapanmayan isaret oldugu gibi kalir`() =
        assertEquals(listOf(MetinParcasi("**yarım ve `tek")), ZenginMetinCozucu.coz("**yarım ve `tek"))

    @Test
    fun `kacisli satir sonu gercek satir sonuna doner`() =
        assertEquals(listOf(MetinParcasi("bir\niki\nüç")), ZenginMetinCozucu.coz("bir\\niki\nüç"))
}
