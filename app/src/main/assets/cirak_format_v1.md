# .cirak paket formatı — sürüm 1

## Genel kurallar
- Dosya UTF-8 JSON'dur, uzantısı `.cirak`.
- Kökte `"format": "cirak"` ve `"surum": 1` zorunludur. `surum` 1'den büyükse paket reddedilir.
- Bilinmeyen alanlar yok sayılır. Bilinmeyen `tur` değerine sahip görevler atlanır.
- `paket.id`, modül id'leri ve görev id'leri `^[a-z0-9-]{2,40}$` desenine uyar. Modül id'leri ve görev id'leri kendi listelerinde benzersizdir.
- Giriş alanı ve senaryo düğümü id'leri `^[a-z0-9_-]{1,40}$` desenine uyar ve kendi görevleri içinde benzersizdir.
- Metin alanlarında yalnızca sade metin, `**kalın**`, `` `kod` `` ve satır sonu `\n` kullanılır. HTML yoktur.

## Kök yapı
```json
{
  "format": "cirak",
  "surum": 1,
  "paket": {
    "id": "ag-temelleri-2",
    "ad": "Ev Ağını Tanı 2",
    "aciklama": "Kısa açıklama",
    "paket_surumu": 1,
    "yazar": "Claude",
    "olusturulma": "2026-12-14",
    "karsilama": "İçe aktarmadan sonra bir kez gösterilen mesaj",
    "haftalik_odak": "Haftalık sayfanın başlığı"
  },
  "moduller": [],
  "gorevler": []
}
```
- Zorunlu: `paket.id`, `paket.ad`, `paket.aciklama`, `paket.paket_surumu` (tam sayı, en az 1).
- İsteğe bağlı: `yazar`, `olusturulma` (YYYY-AA-GG), `karsilama`, `haftalik_odak`.
- Yeni içerik için yeni bir `paket.id` kullan. Aynı `paket.id` daha yüksek `paket_surumu` ile gelirse paket güncellenir: ilerleme korunur, yeni sürümde olmayan görevler arşivlenir. Aynı veya daha düşük sürüm "zaten yüklü" diye reddedilir.

## Modül
```json
{
  "id": "ag",
  "ad": "Ev Ağı",
  "renk": "#5B8CFF",
  "simge": "router",
  "takimyildiz": {
    "ad": "Ağ Kuşağı",
    "yildizlar": [ { "gorev": "ag-01", "x": 0.12, "y": 0.40 } ],
    "cizgiler": [ ["ag-01", "ag-02"] ]
  }
}
```
- Zorunlu: `id`, `ad`, `renk` (`#RRGGBB`).
- `simge`: Material Symbols adı. Desteklenenler: `router`, `wifi`, `lan`, `dns`, `public`, `language`, `cable`, `hub`, `device_hub`, `network_check`, `settings_ethernet`, `computer`, `desktop_windows`, `laptop`, `phone_android`, `smartphone`, `devices`, `keyboard`, `mouse`, `monitor`, `print`, `memory`, `storage`, `save`, `folder`, `cloud`, `backup`, `terminal`, `code`, `security`, `shield`, `lock`, `key`, `vpn_key`, `password`, `admin_panel_settings`, `person`, `group`, `badge`, `support_agent`, `headset_mic`, `chat`, `mail`, `call`, `build`, `construction`, `handyman`, `bug_report`, `settings`, `tune`, `update`, `download`, `apps`, `battery_full`, `power_settings_new`, `restart_alt`, `speed`, `search`, `description`, `checklist`, `school`, `lightbulb`, `psychology`, `quiz`, `explore`, `home`, `work`, `fingerprint`, `bluetooth`, `usb`, `history`, `schedule`, `confirmation_number`, `task_alt`, `verified_user`, `info`, `auto_awesome`. Bilinmeyen simgede varsayılan simge kullanılır.
- `takimyildiz` isteğe bağlıdır. `yildizlar[].gorev` bu paketteki bir görev id'sidir; `x` ve `y` 0 ile 1 arasındadır (0,0 sol üst köşe). `cizgiler` iki ucu da yıldız olan görev id çiftleridir. Yıldızı olmayan görevler haritaya otomatik yerleştirilir.
- Modül id'leri paketler arası ortaktır. Daha önce yüklenmiş bir modülü (ör. `ag`) yeniden tanımlarsan ad, renk ve simge güncellenir; yıldızlar ve çizgiler birleştirilir. Görevler daha önce yüklenmiş modüllere bağlanabilir; o modülü tekrar tanımlamak gerekmez.

## Görev (ortak alanlar)
```json
{
  "id": "ag-01",
  "modul": "ag",
  "baslik": "Telefonunun IP adresini bul",
  "enerji": "yorgun",
  "sure_dk": 10,
  "tur": "giris",
  "cihaz": ["telefon"],
  "onkosul": [],
  "hedef": "Bu görevin sonunda telefonunun ağdaki adresini bileceksin.",
  "uyari": "Hiçbir ayarı değiştirme.",
  "adimlar": ["Birinci adım", "İkinci adım"],
  "ipuclari": ["1. seviye ipucu", "2. seviye ipucu"],
  "aciklama": "Gönderimden sonra açılan Neden böyle? metni",
  "kontrol": {},
  "kanit": {
    "beceriler": ["ag-temelleri", "android"],
    "cv_satiri": "Android cihazlarda ağ ayarlarını inceleme",
    "hikaye": "{tarih} tarihinde telefonumun IP adresini ({giris.ip}) buldum. {not}"
  }
}
```
- Zorunlu: `id`, `modul`, `baslik`, `enerji`, `sure_dk`, `tur`, `hedef`, `kontrol`.
- `modul`: bu pakette ya da daha önce yüklenmiş bir pakette tanımlı modül id'si.
- `enerji`: `"yorgun"` | `"normal"` | `"enerjik"`.
- `sure_dk`: 1 ile 240 arasında tam sayı.
- `tur`: `"uygulama"` | `"soru"` | `"giris"` | `"kesif"` | `"senaryo"`.
- `cihaz`: `"telefon"` | `"pc"` | `"modem"` | `"kagit"` listesi; yalnızca etiket olarak gösterilir. Varsayılan `[]`.
- `onkosul`: bu paketteki görev id'leri. Hepsi bitmeden görev kilitli kalır. Döngü olamaz. Varsayılan `[]`.
- `uyari`: isteğe bağlı turuncu uyarı kutusu.
- `adimlar`: numaralı adımlar. Varsayılan `[]`.
- `ipuclari`: sırayla açılan ipuçları. İlki kullanıcı bir deneme yaptıktan ya da görev açıldıktan 3 dakika sonra, sonrakiler bir öncekinden 1 dakika sonra açılabilir. Varsayılan `[]`.
- `aciklama`: görev gönderildikten sonra açılan "Neden böyle?" bölümü. Varsayılan boş.
- `kanit` isteğe bağlıdır: `beceriler` (etiket listesi), `cv_satiri` (CV'ye girecek kısa satır), `hikaye` (şablon).
- Görev sırası, `gorevler` listesindeki sıradır.

### Hikâye şablonu değişkenleri
- `{tarih}`: bitiş tarihi (gg.aa.yyyy)
- `{not}`: kullanıcının notu; boşsa ifade kaldırılır
- `{giris.<alan_id>}`: giriş alanının değeri; saklanmayan alanlarda `(gizli)` yazılır
- `{puan}`: soru veya senaryo puanı
- Bilinmeyen değişken olduğu gibi bırakılır.

## Türe özel `kontrol` nesneleri

### uygulama
```json
{ "liste": ["Komut İstemi'ni açtım", "ipconfig yazdım"], "not_istemi": "Ne gördün?", "not_zorunlu": false }
```
- `liste` zorunlu, en az 1 madde. Tüm kutular işaretlenince "Bitirdim" açılır.
- `not_istemi` isteğe bağlı. `not_zorunlu` varsayılan `false`.

### soru
```json
{ "soru": "Soru metni", "secenekler": ["A", "B", "C", "D"], "dogru": [0], "coklu": false }
```
- `soru`, `secenekler` (en az 2) ve `dogru` (0 tabanlı indeksler, en az 1) zorunlu. `coklu` varsayılan `false`; `false` iken `dogru` tek elemanlı olmalı.
- İlk yanlışta doğru cevap gösterilmez; 1. ipucu açılır ve tekrar denenir. İkinci yanlışta doğru cevap ve `aciklama` gösterilir; görev 3 gün sonra, yine yanlışsa 7 gün sonra tekrar sorulur.
- Puan: ilk denemede doğru 2, ikinci denemede doğru 1, yanlış 0.

### giris
```json
{
  "alanlar": [
    { "id": "ip", "etiket": "IP adresi", "desen": "^\\d{1,3}(\\.\\d{1,3}){3}$", "ornek": "192.168.1.35", "saklanir": true }
  ],
  "not_istemi": "Ne fark ettin?"
}
```
- `alanlar` zorunlu, en az 1. Her alanda `id` ve `etiket` zorunlu.
- `desen`: Java regex; değerin tamamına uymalıdır ve yalnızca biçimi doğrular. Yoksa boş olmayan her değer kabul edilir.
- `ornek`: kutuda gösterilen örnek değer.
- `saklanir` varsayılan `true`. `false` olan alanlar doğrulanır ama kaydedilmez ve dışa aktarılmaz.
- Şifre, parola, PIN, Wi-Fi anahtarı, MAC adresi ve seri numarası gibi değerleri isteme. Uygulama bu tür alanları adlarından tanır ve her zaman saklamaz.
- `not_istemi` isteğe bağlı.

### kesif
```json
{ "not_istemi": "Ne gözlemledin?", "en_az_karakter": 40 }
```
- `not_istemi` zorunlu. `en_az_karakter` varsayılan 1.

### senaryo
```json
{
  "baslangic": "d1",
  "gecme_puani": 4,
  "dugumler": [
    {
      "id": "d1",
      "musteri": "İnternetim çalışmıyor!",
      "secenekler": [
        { "metin": "Hemen bakalım. Sadece sizde mi, evdeki diğer cihazlarda da mı?", "puan": 2, "geri_bildirim": "Sorunun kapsamını anlamak ilk adımdır.", "sonraki": "d2" },
        { "metin": "Modemi kapatıp açın.", "puan": 0, "geri_bildirim": "Soru sormadan çözüm dayatmak müşteriyi kızdırır.", "sonraki": null }
      ]
    }
  ]
}
```
- `baslangic`, `gecme_puani` (tam sayı) ve `dugumler` (en az 1) zorunlu.
- Her düğümde `id`, `musteri` ve en az 1 seçenek zorunlu. Her seçenekte `metin` zorunlu; `puan` varsayılan 0; `geri_bildirim` isteğe bağlı; `sonraki` başka bir düğümün id'si ya da `null` (diyalog biter).
- Diyalog döngü içeremez. Ulaşılabilir en yüksek toplam puan `gecme_puani`'na yetmelidir.
- Toplam puan `gecme_puani`'nın altındaysa görev 3 gün sonra, yine geçilemezse 7 gün sonra tekrar önerilir.

## Doğrulama
Şu hatalardan biri varsa paket hiç eklenmez (hatalar yol belirtilerek listelenir, ör. `gorevler[3].kontrol.alanlar[0].desen: geçersiz regex`):
- JSON hatası, `format`/`surum`, eksik zorunlu alan, yanlış tür, id deseni, yinelenen id
- tanımsız `modul` veya `onkosul`, döngüsel önkoşul
- derlenemeyen regex
- senaryoda tanımsız `baslangic`/`sonraki`, döngü, geçilemeyecek `gecme_puani`
- aralık dışı `soru.dogru`
- `#RRGGBB` olmayan renk, geçersiz `enerji` veya `sure_dk`

Şunlar yalnızca uyarıdır, paket yine eklenir: desteklenmeyen `tur` (görev atlanır), bilinmeyen `simge`, geçersiz yıldız veya çizgi (yok sayılır), hassas görünen giriş alanı (saklanmaz), ulaşılamayan senaryo düğümü.
