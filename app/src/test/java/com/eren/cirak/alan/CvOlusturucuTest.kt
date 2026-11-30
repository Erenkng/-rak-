package com.eren.cirak.alan

import org.junit.Assert.assertEquals
import org.junit.Test

class CvOlusturucuTest {
    private val kayitlar = listOf(
        CvKaydi("Windows komut satırında ipconfig ile ağ yapılandırmasını görüntüleme", listOf("Windows", "Ağ temelleri"), 2),
        CvKaydi("Android cihazlarda ağ ayarlarını inceleme", listOf("Ağ temelleri", "Android"), 1),
        CvKaydi("android cihazlarda  ağ ayarlarını inceleme.", listOf("Android"), 3),
        CvKaydi(null, listOf("Windows"), 4),
        CvKaydi("ping ile bağlantı testi", emptyList(), 5),
        CvKaydi(null, listOf("Windows"), 6),
    )

    @Test
    fun `satirlar tekillestirilip ilk beceriye gore gruplanir`() {
        val g = CvOlusturucu.grupla(kayitlar)
        assertEquals(
            listOf(
                CvGrubu("Ağ temelleri", listOf("Android cihazlarda ağ ayarlarını inceleme")),
                CvGrubu("Windows", listOf("Windows komut satırında ipconfig ile ağ yapılandırmasını görüntüleme")),
                CvGrubu(CvOlusturucu.DIGER, listOf("ping ile bağlantı testi")),
            ),
            g,
        )
    }

    @Test
    fun `beceriler siklige sonra turk alfabesine gore`() =
        // Windows 3 kez; "Ağ temelleri" ve "Android" 2'şer kez: Türk alfabesinde ğ, n'den önce gelir.
        assertEquals(listOf("Windows", "Ağ temelleri", "Android"), CvOlusturucu.beceriler(kayitlar))

    @Test
    fun `ascii etiketler okunakli olur`() {
        assertEquals("Ağ temelleri", CvOlusturucu.beceriAdi("ag-temelleri"))
        assertEquals("Komut satırı", CvOlusturucu.beceriAdi("komut-satiri"))
        assertEquals("Bulut hizmetleri", CvOlusturucu.beceriAdi("bulut-hizmetleri"))
        assertEquals("İşletim sistemi", CvOlusturucu.beceriAdi("işletim sistemi"))
    }

    @Test
    fun `kopyalanacak metin`() {
        val g = listOf(CvGrubu("Ağ temelleri", listOf("A", "B")), CvGrubu("Windows", listOf("C")))
        assertEquals("Beceriler: Ağ temelleri, Windows\n\nAğ temelleri\n• A\n• B\n\nWindows\n• C", CvOlusturucu.metin(g, listOf("Ağ temelleri", "Windows"), "Beceriler"))
    }
}
