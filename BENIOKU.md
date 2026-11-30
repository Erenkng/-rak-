# Çırak

Eren için yazılmış, **tamamen çevrimdışı** bir Android uygulaması. Mesai sonrası kısa ve uygulamalı
görevlerle, IT bilgisi sıfırdan **Help Desk / IT Destek** seviyesine.

Uygulama işi senin yerine yapmaz, sana yaptırır. Telefonun (Galaxy A55), Windows bilgisayarın ve
evdeki modem senin laboratuvarın.

## Nasıl çalışır

Çırak bir **oynatıcıdır**. Görevler, modüller, renkler, yıldız haritası ve CV satırları `.cirak`
paketlerinden gelir. Paketleri Claude üretir:

```
┌────────────┐   .defter (ilerleme raporu)   ┌─────────────┐
│   ÇIRAK    │ ────────────────────────────▶ │ Claude chat │
│ (Android)  │ ◀──────────────────────────── │             │
└────────────┘     .cirak (yeni görev paketi) └─────────────┘
```

- Paket formatı (Claude için sözleşme): [`app/src/main/assets/cirak_format_v1.md`](app/src/main/assets/cirak_format_v1.md)
- İlk paket: [`app/src/main/assets/ilk-paket.cirak`](app/src/main/assets/ilk-paket.cirak) — 15 görev, 3 modül
- Paket ekleme: **Dosyadan**, Claude'dan **Paylaş → Çırak** ya da **Panodan paket ekle**

Uygulamanın internet izni yoktur. Analitik, reklam ya da hesap yoktur. Tüm veriler telefonda kalır.

Kâğıtla çalışmayı sevenler için: **Defter → yazıcı simgesi** her hafta bir A4 sayfa üretir (haftanın
odağı, 5 görev onay kutularıyla, enerji kutuları ve not satırları); yazdırılabilir ya da PDF kaydedilir.

## Telefona kurulum

1. `cirak-x.y.z.apk` dosyasını telefonda aç ve istenirse "bilinmeyen uygulamaları yükleme" iznini ver.
2. Yeni sürümler eskisinin üzerine kurulur; defterin silinmez (bkz. [`imza/BENIOKU.md`](imza/BENIOKU.md)).
3. Bildirimler geç gelirse: *Ayarlar → Pil → Arka plan kullanım sınırları → Uyutulmayan uygulamalar → Çırak*.

## Geliştirme

Gereken: JDK 17+ ve Android SDK (compileSdk 37.2; AGP eksik parçaları kendisi indirir).

| Komut | Ne yapar |
|---|---|
| `./gradlew assembleRelease` | R8 ile küçültülmüş, imzalı APK: `app/build/outputs/apk/release/` |
| `./gradlew testDebugUnitTest` | Birim, Room ve Robolectric uçtan uca testleri |
| `./gradlew updateDebugScreenshotTest` | Ekran görüntülerini yeniden üretir (`app/src/screenshotTestDebug/reference/`) |
| `./gradlew validateDebugScreenshotTest` | Ekranları kayıtlı görüntülerle karşılaştırır |
| `./gradlew connectedDebugAndroidTest` | Cihaz/emülatör testleri (haftalık sayfanın PDF çıktısı) |

Kod yapısı (`app/src/main/java/com/eren/cirak/`):

| Paket | İçerik |
|---|---|
| `format/` | `.cirak` v1 modeli, okuyucu ve yol belirten doğrulayıcı |
| `alan/` | Saf kurallar: görev seçimi, tekrar kuyruğu, ipucu kilidi, hikâye şablonu, bildirim zamanı |
| `veri/` | Room (şema: `app/schemas/`), DataStore, depolar, içe aktarma planı |
| `bildirim/` | Akşam alarmı ve bildirim |
| `ui/` | Compose ekranları (Material 3 Expressive) |

Sürüm geçmişi: [`CHANGELOG.md`](CHANGELOG.md)
