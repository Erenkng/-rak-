package com.eren.cirak.format

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.time.LocalDate
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import kotlin.math.floor

/**
 * `.cirak` v1 paket okuyucusu ve doğrulayıcısı (CIRAK_BRIEF bölüm 3).
 *
 * Kritik hatalarda paket döndürülmez; uyarılar (desteklenmeyen tür, bilinmeyen simge, …)
 * içe aktarmayı engellemez. Her sorun JSON yolu ve Türkçe açıklamayla raporlanır.
 */
object PaketOkuyucu {
    const val DESTEKLENEN_SURUM = 1
    const val EN_UZUN_SURE_DK = 240
    const val YENI_SURUM_MESAJI = "Bu paket uygulamanın daha yeni bir sürümü için. Uygulamayı güncelle."

    val ID_DESENI = Regex("^[a-z0-9-]{2,40}$")
    val ALT_ID_DESENI = Regex("^[a-z0-9_-]{1,40}$")
    val RENK_DESENI = Regex("^#[0-9A-Fa-f]{6}$")
    val CIHAZLAR = setOf("telefon", "pc", "modem", "kagit")
    private val DEGISKEN_DESENI = Regex("\\{([^{}\\s]+)\\}")

    @OptIn(ExperimentalSerializationApi::class)
    private val paketJson = Json(CirakJson) {
        allowTrailingComma = true
        allowComments = true
    }

    /**
     * @param mevcutModuller Daha önce yüklenmiş paketlerden gelen modül id'leri.
     *   Görevler bu modüllere, pakette yeniden tanımlanmadan da bağlanabilir.
     */
    fun oku(metin: String, mevcutModuller: Set<String> = emptySet()): OkumaSonucu {
        val d = Denetim()
        if (metin.isBlank()) {
            d.hata("", "Metin boş. Paketin JSON içeriğini yapıştır ya da bir .cirak dosyası seç.")
            return d.sonuc(null)
        }
        val kok = try {
            paketJson.parseToJsonElement(metin)
        } catch (e: IllegalArgumentException) {
            d.hata("", jsonHataMesaji(metin, e))
            return d.sonuc(null)
        }
        if (kok !is JsonObject) {
            d.hata("", "Paket bir JSON nesnesi ({ … }) olmalı.")
            return d.sonuc(null)
        }

        // format ve surum
        val format = kok["format"]
        when {
            format.yok() -> d.hata("format", "zorunlu alan eksik (\"cirak\" olmalı)")
            format !is JsonPrimitive || !format.isString -> d.hata("format", "\"cirak\" olmalı")
            format.content == "cirak-defter" -> {
                d.hata("format", "Bu bir .defter dosyası. İçe aktarılacak dosya bir .cirak paketi olmalı.")
                return d.sonuc(null)
            }
            format.content != "cirak" -> d.hata("format", "\"cirak\" olmalı")
        }
        val surum = d.tamSayi(kok, "surum", "", zorunlu = true)
        if (surum != null) {
            if (surum > DESTEKLENEN_SURUM) {
                return OkumaSonucu(null, listOf(Sorun("", YENI_SURUM_MESAJI, Seviye.HATA)))
            }
            if (surum < 1) d.hata("surum", "1 olmalı")
        }

        val bilgi = d.paketBilgisiOku(kok)

        // Modüller (takımyıldızlar görevler okunduktan sonra denetlenir)
        val modulYerleri = linkedMapOf<String, Int>()
        val modulTaslaklari = mutableListOf<ModulTaslagi>()
        d.dizi(kok, "moduller", "", zorunlu = false)?.forEachIndexed { i, el ->
            d.modulOku(el, "moduller[$i]", i, modulYerleri)?.let { modulTaslaklari += it }
        }

        // Görevler
        val tanimliModuller = modulYerleri.keys + mevcutModuller
        val gorevYerleri = linkedMapOf<String, Int>()
        // Kendi alanlarında hata olsa bile tanımlanmış görevler (id → modül). Referans denetimleri buna
        // bakar; böylece tek bir hatalı alan "tanımsız görev" ve "yıldız yok sayıldı" zincirine dönüşmez.
        val tanimliGorevler = linkedMapOf<String, String?>()
        val okunanlar = mutableListOf<Pair<Int, Gorev>>()
        val atlananlar = mutableListOf<String>()
        val gorevDizisi = d.dizi(kok, "gorevler", "", zorunlu = true)
        if (gorevDizisi != null && gorevDizisi.isEmpty()) d.hata("gorevler", "pakette hiç görev yok")
        gorevDizisi?.forEachIndexed { i, el ->
            d.gorevOku(el, "gorevler[$i]", i, tanimliModuller, gorevYerleri, atlananlar, tanimliGorevler)
                ?.let { okunanlar += i to it }
        }
        if (gorevDizisi != null && gorevDizisi.isNotEmpty() && okunanlar.isEmpty() && atlananlar.size == gorevDizisi.size) {
            d.hata("gorevler", "pakette desteklenen türde görev yok")
        }

        val gorevler = d.onkosullariDenetle(okunanlar, atlananlar.toSet(), tanimliGorevler.keys)
        val moduller = modulTaslaklari.map { taslak -> d.takimyildizOku(taslak, tanimliGorevler) }

        if (d.hataVar || bilgi == null) return d.sonuc(null)
        return d.sonuc(Paket(bilgi, moduller, gorevler, atlananlar))
    }

    private fun jsonHataMesaji(metin: String, e: Exception): String {
        val offset = Regex("offset (\\d+)").find(e.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull()
        if (offset == null || offset > metin.length) {
            return "JSON okunamadı. Metnin tamamını kopyaladığından emin ol; virgül, tırnak ya da parantez eksik olabilir."
        }
        val once = metin.substring(0, offset)
        val satir = once.count { it == '\n' } + 1
        val sutun = offset - (once.lastIndexOf('\n') + 1) + 1
        return "JSON okunamadı (satır $satir, sütun $sutun). Virgül, tırnak ya da parantez eksik olabilir."
    }

    // ---------------------------------------------------------------- bölümler

    private class ModulTaslagi(
        val indeks: Int,
        val id: String,
        val ad: String,
        val renk: String,
        val simge: String?,
        val takimyildiz: JsonObject?,
    )

    private fun Denetim.paketBilgisiOku(kok: JsonObject): PaketBilgisi? {
        val p = nesne(kok, "paket", "", zorunlu = true) ?: return null
        val y = "paket"
        val id = metin(p, "id", y, zorunlu = true)?.also { idDenetle(it, "$y.id") }
        val ad = metin(p, "ad", y, zorunlu = true)
        val aciklama = metin(p, "aciklama", y, zorunlu = true)
        val paketSurumu = tamSayi(p, "paket_surumu", y, zorunlu = true)?.also {
            if (it < 1) hata("$y.paket_surumu", "en az 1 olmalı")
        }
        val olusturulma = metin(p, "olusturulma", y, zorunlu = false)?.takeIf { tarih ->
            val gecerli = runCatching { LocalDate.parse(tarih) }.isSuccess
            if (!gecerli) uyari("$y.olusturulma", "YYYY-AA-GG biçiminde olmalı; yok sayıldı")
            gecerli
        }
        if (id == null || ad == null || aciklama == null || paketSurumu == null) return null
        return PaketBilgisi(
            id = id,
            ad = ad.trim(),
            aciklama = aciklama.trim(),
            paketSurumu = paketSurumu,
            yazar = metin(p, "yazar", y, zorunlu = false)?.trim(),
            olusturulma = olusturulma,
            karsilama = metin(p, "karsilama", y, zorunlu = false),
            haftalikOdak = metin(p, "haftalik_odak", y, zorunlu = false)?.trim(),
        )
    }

    private fun Denetim.modulOku(el: JsonElement, y: String, i: Int, yerler: MutableMap<String, Int>): ModulTaslagi? {
        val o = el as? JsonObject ?: run { hata(y, "nesne olmalı"); return null }
        val id = metin(o, "id", y, zorunlu = true)
        if (id != null) {
            idDenetle(id, "$y.id")
            val onceki = yerler[id]
            if (onceki != null) hata("$y.id", "yinelenen modül id'si \"$id\" (moduller[$onceki] ile aynı)") else yerler[id] = i
        }
        val ad = metin(o, "ad", y, zorunlu = true)
        val renk = metin(o, "renk", y, zorunlu = true)?.trim()?.also {
            if (!RENK_DESENI.matches(it)) hata("$y.renk", "#RRGGBB biçiminde olmalı (ör. #5B8CFF)")
        }
        val simge = metin(o, "simge", y, zorunlu = false)?.trim()?.also {
            if (it !in Simgeler.adlar) uyari("$y.simge", "bilinmeyen simge \"$it\"; varsayılan simge kullanılacak")
        }
        val takimyildiz = nesne(o, "takimyildiz", y, zorunlu = false)
        if (id == null || ad == null || renk == null) return null
        return ModulTaslagi(i, id, ad.trim(), renk.uppercase(), simge, takimyildiz)
    }

    private fun Denetim.gorevOku(
        el: JsonElement,
        y: String,
        i: Int,
        tanimliModuller: Set<String>,
        yerler: MutableMap<String, Int>,
        atlananlar: MutableList<String>,
        tanimlilar: MutableMap<String, String?>,
    ): Gorev? {
        val o = el as? JsonObject ?: run { hata(y, "nesne olmalı"); return null }
        val id = metin(o, "id", y, zorunlu = true)
        if (id != null) {
            idDenetle(id, "$y.id")
            val onceki = yerler[id]
            if (onceki != null) hata("$y.id", "yinelenen görev id'si \"$id\" (gorevler[$onceki] ile aynı)") else yerler[id] = i
        }
        val turMetni = metin(o, "tur", y, zorunlu = true)
        val tur = turMetni?.let { GorevTuru.koddan(it) }
        if (turMetni != null && tur == null) {
            uyari("$y.tur", "desteklenmeyen tür \"$turMetni\"; görev atlandı")
            if (id != null) atlananlar += id
            return null
        }
        val modul = metin(o, "modul", y, zorunlu = true)?.also {
            if (it !in tanimliModuller) hata("$y.modul", "tanımsız modül \"$it\"")
        }
        if (id != null && id !in tanimlilar) tanimlilar[id] = modul
        val baslik = metin(o, "baslik", y, zorunlu = true)
        val enerji = metin(o, "enerji", y, zorunlu = true)?.let {
            Enerji.koddan(it) ?: run { hata("$y.enerji", "\"yorgun\", \"normal\" ya da \"enerjik\" olmalı"); null }
        }
        val sureDk = tamSayi(o, "sure_dk", y, zorunlu = true)?.also {
            if (it !in 1..EN_UZUN_SURE_DK) hata("$y.sure_dk", "1 ile $EN_UZUN_SURE_DK arasında olmalı")
        }
        val cihaz = metinListesi(o, "cihaz", y, zorunlu = false).orEmpty().map { it.trim() }
        cihaz.forEachIndexed { j, c ->
            if (c !in CIHAZLAR) uyari("$y.cihaz[$j]", "bilinmeyen cihaz \"$c\"; yalnızca etiket olarak gösterilecek")
        }
        val onkosul = metinListesi(o, "onkosul", y, zorunlu = false).orEmpty().map { it.trim() }
        val hedef = metin(o, "hedef", y, zorunlu = true)
        val uyariMetni = metin(o, "uyari", y, zorunlu = false)
        val adimlar = metinListesi(o, "adimlar", y, zorunlu = false).orEmpty()
        val ipuclari = metinListesi(o, "ipuclari", y, zorunlu = false).orEmpty()
        val aciklama = metin(o, "aciklama", y, zorunlu = false).orEmpty()
        val kontrolNesnesi = nesne(o, "kontrol", y, zorunlu = true)
        val kontrol = if (kontrolNesnesi != null && tur != null) kontrolOku(tur, kontrolNesnesi, "$y.kontrol") else null
        val kanit = kanitOku(o, y, kontrol)

        if (id == null || modul == null || baslik == null || enerji == null || sureDk == null ||
            tur == null || hedef == null || kontrol == null
        ) return null
        return Gorev(
            id = id,
            modul = modul,
            baslik = baslik.trim(),
            enerji = enerji,
            sureDk = sureDk,
            tur = tur,
            cihaz = cihaz,
            onkosul = onkosul.distinct(),
            hedef = hedef.trim(),
            uyari = uyariMetni,
            adimlar = adimlar,
            ipuclari = ipuclari,
            aciklama = aciklama,
            kontrol = kontrol,
            kanit = kanit,
        )
    }

    private fun Denetim.kanitOku(o: JsonObject, y: String, kontrol: Kontrol?): Kanit {
        val k = nesne(o, "kanit", y, zorunlu = false) ?: return Kanit()
        val ky = "$y.kanit"
        val beceriler = metinListesi(k, "beceriler", ky, zorunlu = false).orEmpty().map { it.trim() }.distinct()
        val cvSatiri = metin(k, "cv_satiri", ky, zorunlu = false)?.trim()
        val hikaye = metin(k, "hikaye", ky, zorunlu = false)
        if (hikaye != null) {
            val alanlar = (kontrol as? GirisKontrol)?.alanlar?.map { it.id }?.toSet().orEmpty()
            DEGISKEN_DESENI.findAll(hikaye).map { it.groupValues[1] }.distinct().forEach { ad ->
                val bilinen = ad == "tarih" || ad == "not" || ad == "puan" ||
                    (ad.startsWith("giris.") && ad.removePrefix("giris.") in alanlar)
                if (!bilinen) uyari("$ky.hikaye", "bilinmeyen değişken {$ad}; olduğu gibi kalacak")
            }
        }
        return Kanit(beceriler, cvSatiri, hikaye)
    }

    // ---------------------------------------------------------------- kontrol nesneleri

    private fun Denetim.kontrolOku(tur: GorevTuru, o: JsonObject, y: String): Kontrol? = when (tur) {
        GorevTuru.UYGULAMA -> {
            val liste = metinListesi(o, "liste", y, zorunlu = true, enAz = 1)
            val notIstemi = metin(o, "not_istemi", y, zorunlu = false)
            val notZorunlu = mantiksal(o, "not_zorunlu", y) ?: false
            if (liste.isNullOrEmpty()) null else UygulamaKontrol(liste, notIstemi, notZorunlu)
        }
        GorevTuru.SORU -> soruOku(o, y)
        GorevTuru.GIRIS -> girisOku(o, y)
        GorevTuru.KESIF -> {
            val notIstemi = metin(o, "not_istemi", y, zorunlu = true)
            val enAz = tamSayi(o, "en_az_karakter", y, zorunlu = false)?.also {
                if (it < 0) hata("$y.en_az_karakter", "negatif olamaz")
            } ?: 1
            notIstemi?.let { KesifKontrol(it, enAz.coerceAtLeast(1)) }
        }
        GorevTuru.SENARYO -> senaryoOku(o, y)
    }

    private fun Denetim.soruOku(o: JsonObject, y: String): SoruKontrol? {
        val soru = metin(o, "soru", y, zorunlu = true)
        val secenekler = metinListesi(o, "secenekler", y, zorunlu = true, enAz = 2)
        val coklu = mantiksal(o, "coklu", y) ?: false
        val dogruDizisi = dizi(o, "dogru", y, zorunlu = true)
        val dogru = mutableListOf<Int>()
        dogruDizisi?.forEachIndexed { j, el ->
            val deger = (el as? JsonPrimitive)?.takeIf { !it.isString }?.tamSayiDegeri()
            when {
                deger == null -> hata("$y.dogru[$j]", "tam sayı olmalı")
                secenekler != null && deger !in secenekler.indices ->
                    hata("$y.dogru[$j]", "indeks $deger aralık dışında (0–${secenekler.size - 1})")
                else -> dogru += deger
            }
        }
        if (dogruDizisi != null && dogruDizisi.isEmpty()) hata("$y.dogru", "en az bir doğru cevap olmalı")
        val tekil = dogru.distinct()
        if (!coklu && tekil.size > 1) hata("$y.dogru", "coklu false iken yalnızca bir doğru cevap olabilir")
        if (soru == null || secenekler == null || secenekler.size < 2 || tekil.isEmpty()) return null
        return SoruKontrol(soru, secenekler, tekil.sorted(), coklu)
    }

    private fun Denetim.girisOku(o: JsonObject, y: String): GirisKontrol? {
        val dizi = dizi(o, "alanlar", y, zorunlu = true) ?: return null
        if (dizi.isEmpty()) hata("$y.alanlar", "en az bir alan olmalı")
        val yerler = mutableMapOf<String, Int>()
        val alanlar = mutableListOf<GirisAlani>()
        dizi.forEachIndexed { j, el ->
            val ay = "$y.alanlar[$j]"
            val a = el as? JsonObject ?: run { hata(ay, "nesne olmalı"); return@forEachIndexed }
            val id = metin(a, "id", ay, zorunlu = true)
            if (id != null) {
                if (!ALT_ID_DESENI.matches(id)) {
                    hata("$ay.id", "geçersiz id \"$id\": yalnızca küçük harf, rakam, tire ve alt çizgi; en fazla 40 karakter")
                }
                val onceki = yerler[id]
                if (onceki != null) hata("$ay.id", "yinelenen alan id'si \"$id\" (alanlar[$onceki] ile aynı)") else yerler[id] = j
            }
            val etiket = metin(a, "etiket", ay, zorunlu = true)
            val desen = metin(a, "desen", ay, zorunlu = false)
            var desenGecerli = desen != null
            if (desen != null) {
                try {
                    Pattern.compile(desen)
                } catch (e: PatternSyntaxException) {
                    desenGecerli = false
                    hata("$ay.desen", "geçersiz regex (${e.description})")
                }
            }
            val ornek = metin(a, "ornek", ay, zorunlu = false)
            if (desen != null && desenGecerli && ornek != null && !Regex(desen).matches(ornek.trim())) {
                uyari("$ay.ornek", "örnek değer desene uymuyor")
            }
            var saklanir = mantiksal(a, "saklanir", ay) ?: true
            if (id != null && etiket != null && saklanir && HassasAlan.mi(GirisAlani(id, etiket))) {
                uyari(ay, "hassas görünen alan (şifre, MAC adresi gibi); değeri saklanmayacak")
                saklanir = false
            }
            if (id != null && etiket != null) alanlar += GirisAlani(id, etiket.trim(), desen, ornek, saklanir)
        }
        val notIstemi = metin(o, "not_istemi", y, zorunlu = false)
        if (alanlar.isEmpty()) return null
        return GirisKontrol(alanlar, notIstemi)
    }

    private fun Denetim.senaryoOku(o: JsonObject, y: String): SenaryoKontrol? {
        val hataSayisiOnce = hataSayisi
        val baslangic = metin(o, "baslangic", y, zorunlu = true)
        val gecmePuani = tamSayi(o, "gecme_puani", y, zorunlu = true)
        val dizi = dizi(o, "dugumler", y, zorunlu = true) ?: return null
        if (dizi.isEmpty()) hata("$y.dugumler", "en az bir düğüm olmalı")

        val yerler = linkedMapOf<String, Int>()
        val dugumler = mutableListOf<SenaryoDugumu>()
        val sonrakiYollari = mutableListOf<Pair<String, String>>() // (yol, hedef id)
        dizi.forEachIndexed { j, el ->
            val dy = "$y.dugumler[$j]"
            val dn = el as? JsonObject ?: run { hata(dy, "nesne olmalı"); return@forEachIndexed }
            val id = metin(dn, "id", dy, zorunlu = true)
            if (id != null) {
                if (!ALT_ID_DESENI.matches(id)) {
                    hata("$dy.id", "geçersiz id \"$id\": yalnızca küçük harf, rakam, tire ve alt çizgi; en fazla 40 karakter")
                }
                val onceki = yerler[id]
                if (onceki != null) hata("$dy.id", "yinelenen düğüm id'si \"$id\" (dugumler[$onceki] ile aynı)") else yerler[id] = j
            }
            val musteri = metin(dn, "musteri", dy, zorunlu = true)
            val secenekDizisi = dizi(dn, "secenekler", dy, zorunlu = true)
            if (secenekDizisi != null && secenekDizisi.isEmpty()) hata("$dy.secenekler", "en az bir seçenek olmalı")
            val secenekler = mutableListOf<SenaryoSecenegi>()
            secenekDizisi?.forEachIndexed { k, sel ->
                val sy = "$dy.secenekler[$k]"
                val s = sel as? JsonObject ?: run { hata(sy, "nesne olmalı"); return@forEachIndexed }
                val secenekMetni = metin(s, "metin", sy, zorunlu = true)
                val puan = tamSayi(s, "puan", sy, zorunlu = false) ?: 0
                val geriBildirim = metin(s, "geri_bildirim", sy, zorunlu = false)
                val sonrakiEl = s["sonraki"]
                val sonraki: String? = when {
                    sonrakiEl.yok() -> null
                    sonrakiEl is JsonPrimitive && sonrakiEl.isString -> sonrakiEl.content.also {
                        sonrakiYollari += "$sy.sonraki" to it
                    }
                    else -> {
                        hata("$sy.sonraki", "düğüm id'si ya da null olmalı")
                        null
                    }
                }
                if (secenekMetni != null) secenekler += SenaryoSecenegi(secenekMetni, puan, geriBildirim, sonraki)
            }
            if (id != null && musteri != null) dugumler += SenaryoDugumu(id, musteri, secenekler)
        }

        if (baslangic != null && baslangic !in yerler) hata("$y.baslangic", "tanımsız düğüm \"$baslangic\"")
        sonrakiYollari.forEach { (yol, hedef) -> if (hedef !in yerler) hata(yol, "tanımsız düğüm \"$hedef\"") }

        if (hataSayisi == hataSayisiOnce && baslangic != null && gecmePuani != null) {
            val harita = dugumler.associateBy { it.id }
            val dongu = donguBul(harita.keys.toList()) { id -> harita[id]?.secenekler?.mapNotNull { it.sonraki }.orEmpty() }
            if (dongu != null) {
                hata("$y.dugumler", "senaryo döngü içeriyor: ${dongu.joinToString(" → ")}")
            } else {
                val ulasilan = mutableSetOf<String>()
                fun gez(id: String) {
                    if (!ulasilan.add(id)) return
                    harita[id]?.secenekler?.forEach { s -> s.sonraki?.let(::gez) }
                }
                gez(baslangic)
                dugumler.forEach { dn ->
                    if (dn.id !in ulasilan) uyari("$y.dugumler[${yerler[dn.id]}]", "bu düğüme hiçbir yoldan ulaşılamıyor")
                }
                val bellek = mutableMapOf<String, Int>()
                fun enYuksek(id: String): Int = bellek.getOrPut(id) {
                    harita.getValue(id).secenekler.maxOfOrNull { s -> s.puan + (s.sonraki?.let(::enYuksek) ?: 0) } ?: 0
                }
                val enIyi = enYuksek(baslangic)
                if (enIyi < gecmePuani) {
                    hata("$y.gecme_puani", "geçme puanı $gecmePuani ama ulaşılabilir en yüksek puan $enIyi")
                }
            }
        }
        if (baslangic == null || gecmePuani == null || dugumler.isEmpty()) return null
        return SenaryoKontrol(baslangic, gecmePuani, dugumler)
    }

    // ---------------------------------------------------------------- paket geneli denetimler

    private fun Denetim.onkosullariDenetle(
        okunanlar: List<Pair<Int, Gorev>>,
        atlananlar: Set<String>,
        tanimlilar: Set<String>,
    ): List<Gorev> {
        val idler = okunanlar.map { it.second.id }.toSet()
        val temiz = okunanlar.map { (i, g) ->
            val kalan = mutableListOf<String>()
            g.onkosul.forEachIndexed { j, ref ->
                val yol = "gorevler[$i].onkosul[$j]"
                when {
                    ref == g.id -> hata(yol, "görev kendisine önkoşul olamaz")
                    ref in idler -> kalan += ref
                    ref in atlananlar -> uyari(yol, "önkoşul \"$ref\" desteklenmeyen bir görev; yok sayıldı")
                    ref in tanimlilar -> Unit // görevin kendi hatası zaten bildirildi
                    else -> hata(yol, "tanımsız görev \"$ref\"")
                }
            }
            i to g.copy(onkosul = kalan)
        }
        val harita = temiz.associate { it.second.id to it.second.onkosul }
        val dongu = donguBul(temiz.map { it.second.id }) { harita[it].orEmpty() }
        if (dongu != null) {
            val ilk = temiz.first { it.second.id == dongu.first() }.first
            hata("gorevler[$ilk].onkosul", "döngüsel önkoşul: ${dongu.joinToString(" → ")}")
        }
        return temiz.map { it.second }
    }

    private fun Denetim.takimyildizOku(t: ModulTaslagi, gorevModulu: Map<String, String?>): Modul {
        val o = t.takimyildiz ?: return Modul(t.id, t.ad, t.renk, t.simge, null)
        val y = "moduller[${t.indeks}].takimyildiz"
        val ad = metin(o, "ad", y, zorunlu = false)?.trim()
        val yildizlar = linkedMapOf<String, Yildiz>()
        dizi(o, "yildizlar", y, zorunlu = false)?.forEachIndexed { j, el ->
            val yy = "$y.yildizlar[$j]"
            val s = el as? JsonObject ?: run { uyari(yy, "nesne olmalı; yok sayıldı"); return@forEachIndexed }
            val gorev = (s["gorev"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val x = (s["x"] as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toDoubleOrNull()
            val yd = (s["y"] as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toDoubleOrNull()
            when {
                gorev == null -> uyari("$yy.gorev", "görev id'si olmalı; yıldız yok sayıldı")
                gorev !in gorevModulu -> uyari("$yy.gorev", "bu pakette \"$gorev\" görevi yok; yıldız yok sayıldı")
                gorevModulu[gorev] != null && gorevModulu[gorev] != t.id ->
                    uyari("$yy.gorev", "\"$gorev\" bu modüle ait değil; yıldız yok sayıldı")
                gorev in yildizlar -> uyari(yy, "\"$gorev\" için ikinci yıldız; yok sayıldı")
                x == null || yd == null -> uyari(yy, "x ve y sayı olmalı; yıldız yok sayıldı")
                else -> {
                    if (x !in 0.0..1.0 || yd !in 0.0..1.0) uyari(yy, "x ve y 0 ile 1 arasında olmalı; sınıra çekildi")
                    yildizlar[gorev] = Yildiz(gorev, x.coerceIn(0.0, 1.0).toFloat(), yd.coerceIn(0.0, 1.0).toFloat())
                }
            }
        }
        val cizgiler = linkedSetOf<Pair<String, String>>()
        dizi(o, "cizgiler", y, zorunlu = false)?.forEachIndexed { j, el ->
            val cy = "$y.cizgiler[$j]"
            val uclar = (el as? JsonArray)?.map { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            when {
                uclar == null || uclar.size != 2 || uclar.any { it == null } ->
                    uyari(cy, "iki görev id'sinden oluşan bir dizi olmalı; yok sayıldı")
                uclar.any { it !in yildizlar } -> uyari(cy, "çizginin iki ucu da bu takımyıldızda yıldız olmalı; yok sayıldı")
                uclar[0] == uclar[1] -> uyari(cy, "çizgi aynı yıldızda başlayıp bitemez; yok sayıldı")
                else -> cizgiler += uclar[0]!! to uclar[1]!!
            }
        }
        return Modul(t.id, t.ad, t.renk, t.simge, Takimyildiz(ad, yildizlar.values.toList(), cizgiler.toList()))
    }

    /** Yönlü grafikte bir döngü arar; bulursa düğümleri başa dönerek döndürür (a → b → a). */
    internal fun donguBul(dugumler: List<String>, komsular: (String) -> List<String>): List<String>? {
        val renk = mutableMapOf<String, Int>() // 0 beyaz, 1 gri, 2 siyah
        val yigin = ArrayDeque<String>()
        fun ara(d: String): List<String>? {
            renk[d] = 1
            yigin.addLast(d)
            for (k in komsular(d)) {
                when (renk[k] ?: 0) {
                    1 -> {
                        val bas = yigin.indexOf(k)
                        return yigin.toList().subList(bas, yigin.size) + k
                    }
                    0 -> ara(k)?.let { return it }
                }
            }
            yigin.removeLast()
            renk[d] = 2
            return null
        }
        for (d in dugumler) if ((renk[d] ?: 0) == 0) ara(d)?.let { return it }
        return null
    }

    // ---------------------------------------------------------------- JSON okuma yardımcıları

    private class Denetim {
        val sorunlar = mutableListOf<Sorun>()
        val hataVar: Boolean get() = sorunlar.any { it.seviye == Seviye.HATA }
        val hataSayisi: Int get() = sorunlar.count { it.seviye == Seviye.HATA }

        fun hata(yol: String, mesaj: String) {
            sorunlar += Sorun(yol, mesaj, Seviye.HATA)
        }

        fun uyari(yol: String, mesaj: String) {
            sorunlar += Sorun(yol, mesaj, Seviye.UYARI)
        }

        fun sonuc(paket: Paket?) = OkumaSonucu(paket, sorunlar.toList())

        fun idDenetle(id: String, yol: String) {
            if (!ID_DESENI.matches(id)) {
                hata(yol, "geçersiz id \"$id\": yalnızca küçük harf, rakam ve tire; 2–40 karakter")
            }
        }

        fun nesne(o: JsonObject, alan: String, ust: String, zorunlu: Boolean): JsonObject? {
            val yol = yol(ust, alan)
            val el = o[alan]
            if (el.yok()) {
                if (zorunlu) hata(yol, "zorunlu alan eksik")
                return null
            }
            if (el !is JsonObject) {
                hata(yol, "nesne olmalı")
                return null
            }
            return el
        }

        fun dizi(o: JsonObject, alan: String, ust: String, zorunlu: Boolean): JsonArray? {
            val yol = yol(ust, alan)
            val el = o[alan]
            if (el.yok()) {
                if (zorunlu) hata(yol, "zorunlu alan eksik")
                return null
            }
            if (el !is JsonArray) {
                hata(yol, "dizi olmalı")
                return null
            }
            return el
        }

        /** Boş metin isteğe bağlı alanlarda "yok" sayılır, zorunlu alanlarda hatadır. */
        fun metin(o: JsonObject, alan: String, ust: String, zorunlu: Boolean): String? {
            val yol = yol(ust, alan)
            val el = o[alan]
            if (el.yok()) {
                if (zorunlu) hata(yol, "zorunlu alan eksik")
                return null
            }
            if (el !is JsonPrimitive || !el.isString) {
                hata(yol, "metin olmalı")
                return null
            }
            if (el.content.isBlank()) {
                if (zorunlu) hata(yol, "boş olamaz")
                return null
            }
            return el.content
        }

        fun tamSayi(o: JsonObject, alan: String, ust: String, zorunlu: Boolean): Int? {
            val yol = yol(ust, alan)
            val el = o[alan]
            if (el.yok()) {
                if (zorunlu) hata(yol, "zorunlu alan eksik")
                return null
            }
            val deger = (el as? JsonPrimitive)?.takeIf { !it.isString }?.tamSayiDegeri()
            if (deger == null) hata(yol, "tam sayı olmalı")
            return deger
        }

        fun mantiksal(o: JsonObject, alan: String, ust: String): Boolean? {
            val el = o[alan]
            if (el.yok()) return null
            val deger = (el as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
            if (deger == null) hata(yol(ust, alan), "true ya da false olmalı")
            return deger
        }

        fun metinListesi(o: JsonObject, alan: String, ust: String, zorunlu: Boolean, enAz: Int = 0): List<String>? {
            val d = dizi(o, alan, ust, zorunlu) ?: return null
            val yol = yol(ust, alan)
            val sonuc = mutableListOf<String>()
            d.forEachIndexed { j, el ->
                if (el !is JsonPrimitive || !el.isString || el.content.isBlank()) {
                    hata("$yol[$j]", "boş olmayan bir metin olmalı")
                } else {
                    sonuc += el.content
                }
            }
            if (d.size < enAz) hata(yol, "en az $enAz öğe olmalı")
            return sonuc
        }

        private fun yol(ust: String, alan: String) = if (ust.isEmpty()) alan else "$ust.$alan"
    }
}

private fun JsonElement?.yok(): Boolean = this == null || this is JsonNull

/** 10 ve 10.0 kabul edilir; 10.5 ya da 1e12 kabul edilmez. */
private fun JsonPrimitive.tamSayiDegeri(): Int? {
    content.toIntOrNull()?.let { return it }
    val d = content.toDoubleOrNull() ?: return null
    return if (d == floor(d) && d in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) d.toInt() else null
}
