# Değişiklik günlüğü

## [0.3.0] – 2026-11-30 — Faz 3: Kâğıt köprüsü

### Yapılanlar
- **Haftalık A4 sayfa (PDF ve yazdır):** Başlıkta paketin `haftalik_odak` alanı ve haftanın tarih
  aralığı; onay kutulu "Bu haftanın 5 görevi" (modül, enerji, süre, cihaz ve hedef cümlesiyle);
  pazartesiden pazara "Bu haftanın enerjisi" kutuları (girilen enerjiler dolu, boşları kâğıtta
  doldurmak için); sayfa sonuna kadar çizgili not satırları. Yazıcı dostu siyah-gri tasarım.
  - Yazdır: Android `PrintManager` (yazdırma ekranında "PDF olarak kaydet" de vardır).
  - PDF kaydet: `PdfDocument` ile tek sayfalık A4, istenen yere kaydedilir.
  - Uygulamadaki önizleme PDF'le aynı çizim kodundan üretilir; gördüğün, basılanın aynısıdır.
  - Erişim: Defter ekranının sağ üstündeki yazıcı simgesi ve Ayarlar → Defter ve Claude.
- **Haftanın 5 görevi (`HaftalikPlan`):** Akşam seçim algoritmasının önceliklerini (bu hafta tekrar
  zamanı gelenler, yarım kalan görev ve modül, paket sırası) enerjiden bağımsız uygular ve önerdiği
  görevleri yapılmış sayarak devam eder; böylece kilidi açılacak görevler de (ör. `ag-02`'den sonra
  `ag-03`) aynı haftaya girer.
- **Paket güncelleme ve birleştirme (3.7):** Kuralların tamamı Faz 1'de gelmişti; bu fazda eksik kalan
  durum da testle güvenceye alındı: bir sürümde çıkarılıp arşivlenen görev sonraki sürümde geri gelirse
  arşivden çıkar ve ilerlemesi korunur; daha düşük sürüm "zaten yüklü" diye reddedilir.

### Testler
- 110 JVM/Robolectric testi (haftalık plan ve sayfa çizimi, arşivden geri dönüş eklendi). Sayfa çizimi
  Robolectric'in yerel grafik modunda gerçekten piksele dökülerek sınanır.
- 22 ekran görüntüsü testi (haftalık sayfa ekranı ve A4 sayfanın kendisi eklendi).
- `app/src/androidTest`: PDF'in tek sayfalık A4 olarak üretilip `PdfRenderer` ile geri okunduğunu
  doğrulayan cihaz testi. Robolectric `PdfDocument`'i desteklemediği için bu test bir cihazda ya da
  emülatörde çalışır (`./gradlew connectedDebugAndroidTest`); bu ortamda yalnızca derlendiği doğrulandı.

## [0.2.0] – 2026-11-30 — Faz 2: Görünürlük

### Yapılanlar
- **Yıldız haritası (4.5):** Koyu gece gökyüzü tuvali; her modül bir takımyıldız ve takımyıldızlar
  kaydırılabilir yatay sayfalar halinde. Biten görevin yıldızı modül renginde parlar (hale, parıltı ve
  hafif nefes animasyonu), bitmemişler soluk kalır. İki ucu da bitmiş çizgiler belirginleşir, diğerleri
  kesiklidir. Tekrar bekleyen (turuncu halka), yarım (halka) ve kilitli (kesikli halka) yıldızlar ayrı
  çizilir. Yıldıza dokunmak görevi açar; her yıldız 48dp dokunma hedefi ve TalkBack etiketi taşır.
  Yıldızı tanımlanmamış görevler (ör. başka paketten gelenler) R2 dizisiyle çakışmadan otomatik yerleşir.
- **CV'm (4.4):** Bitmiş görevlerin `cv_satiri` değerleri tekilleştirilir ve ilk beceri etiketine göre
  gruplanır; beceriler sıklığa (eşitlikte Türk alfabesine) göre çip olarak gösterilir; "Hepsini kopyala".
  Brief'teki gibi ASCII etiketler (`ag-temelleri`) okunaklı Türkçeye çevrilir ("Ağ temelleri").
- **Hikâyelerim (4.4):** Mülakat hikâyeleri modüllere göre; her biri tek dokunuşla kopyalanır.
- **`.defter` dışa aktarma (5):** Ayarlar → *Defteri dışa aktar* ile istenen yere kaydedilir. Biçim
  brief'teki gibidir; ek olarak her görevde `baslik`, `modul`, `tur`, `enerji` ve `tekrar_sayisi` yazılır
  (Claude yeni bir sohbette yalnızca görev kimliğinden konuyu çıkaramaz). Saklanmayan giriş değerleri
  (şifre, MAC…) veritabanında olmadığı için defterde de yer almaz.
- **"Claude'dan yeni paket iste" (5.1):** Brief'teki istem, `{SPEC}` yerine `assets/cirak_format_v1.md` ve
  `{DEFTER}` yerine defter JSON'u konarak panoya kopyalanır; `.defter` dosyası paylaşım sayfasıyla
  paylaşılır (FileProvider). Ayarlar'da, Paketler'de ve "Tüm görevler bitti" ekranında.
- **Tekrar kuyruğu (4.2) ve hafta sonu modu:** Faz 1'de çekirdekle gelmişti; bu fazda testlerle doğrulandı.

### Testler
- 104 test: Faz 1'in 94 testine ek olarak CV oluşturma, `.defter` biçimi (brief 5 ile alan alan),
  harita hesabı, "Claude'dan yeni paket iste" uçtan uca (pano içeriği, paylaşım sayfası, FileProvider'dan
  okunan dosya) ve hafta sonu oturumu (3 görevde kapanır, hafta içi yok, kapatılabilir).
- 20 ekran görüntüsü testi (harita, CV'm ve Hikâyelerim eklendi).
- Testlerin yakaladığı ve düzeltilen hatalar: otomatik yerleşimin dolu haritada çakışan yıldız üretmesi;
  beceri sıralamasında eşitliğin Türk alfabesine göre yapılmaması.

### Ertelenenler (Faz 3)
- Haftalık A4 sayfa (PDF ve yazdır).

## [0.1.0] – 2026-11-30 — Faz 1: Çekirdek

### Yapılanlar
- **İskelet:** Kotlin 2.4, AGP 9.5, Compose BOM 2026.11.01, Room 2.8, DataStore, kotlinx.serialization;
  manuel DI (Hilt yok); `minSdk 31`, `targetSdk 37`. Arayüz yalnızca Türkçe, metinler `strings.xml`'de.
- **Material 3 Expressive:** `MaterialExpressiveTheme`, `MotionScheme.expressive()`, `ShortNavigationBar` ve
  basınca şekil değiştiren düğmeler (`ButtonDefaults.shapes()`) material3 1.5.0'da stabil olduğu için kullanıldı.
  `LoadingIndicator` ve `MaterialShapes` hâlâ deneysel; yerlerine standart bileşenler kondu (kodda not var).
- **Tema:** Gece gökyüzü (koyu, varsayılan) ve gündüz teması. Paketten gelen `#RRGGBB` modül rengi
  CIELAB tonuyla tonal palete çevrilir (`RenkBilimi`): koyu temada ton 80, açıkta ton 40.
- **`.cirak` v1 okuyucu ve doğrulayıcı:** Hatalar yol belirtilerek Türkçe listelenir
  (ör. `gorevler[3].kontrol.alanlar[0].desen: geçersiz regex`). Zorunlu alanlar, id deseni, benzersizlik,
  tanımsız modül/önkoşul, döngüsel önkoşul, regex, senaryo referansları, döngüsü ve geçilemeyen geçme
  puanı, `soru.dogru` aralığı ve renk biçimi denetlenir. Desteklenmeyen tür, bilinmeyen simge ve hassas
  alan (şifre, MAC, PIN…) yalnızca uyarıdır; hassas alanlar her zaman `saklanir: false` sayılır.
  Sondaki virgül ve yorum satırları tolere edilir. `surum > 1` reddedilir.
- **`assets/cirak_format_v1.md`:** Bölüm 3'ün Claude'a verilecek sade kopyası.
- **İlk paket (`ag-temelleri-1`, "Ev Ağını Tanı"):** Galaxy A55, Windows PC ve ev modemi için 15 görev,
  3 modül (Ev Ağı, Windows Bilgisayarın, Help Desk Masası), beş görev türünün hepsi, takımyıldızlar.
- **Veri:** Bölüm 7'deki Room şeması (sürüm 1, şema `app/schemas/` altında). `fallbackToDestructiveMigration`
  yok. İlk açılışta ilk paket otomatik yüklenir.
- **İçe aktarma:** Dosya (`ACTION_OPEN_DOCUMENT`, içerik doğrulanır), paylaşım hedefi (`text/plain`,
  `application/json`, `application/octet-stream`), `.cirak` için `ACTION_VIEW` (isteğe bağlı) ve pano
  (kod çitleri ve çevre metin temizlenir). Önizleme: yeni/güncellenen/arşivlenecek görev sayıları, yeni
  modüller renk noktalarıyla, uyarılar; "Ekle" denmeden hiçbir şey yazılmaz. Hatalı pakette hatalar
  Claude'a gönderilmek üzere kopyalanabilir.
- **Paket güncelleme ve birleştirme (3.7):** Önizleme sayıları için gerektiğinden ilk fazda geldi:
  yüksek sürüm günceller ve ilerlemeyi korur, çıkarılan görevler arşivlenir, aynı/düşük sürüm
  "zaten yüklü", aynı modül id'si ad/renk/simgeyi günceller ve yıldızları birleştirir.
- **Bugün ekranı ve seçim algoritması (4.1):** Saate göre selamlama, süre aralıklı üç enerji düğmesi,
  tek görev kartı, günde bir kez "Başka bir tane ver", "Panodan paket ekle", karşılama mesajı (bir kez).
- **Görev oynatıcı:** Beş tür (uygulama, soru, giriş, keşif, senaryo); "önce sen dene" ipucu kilidi
  (deneme ya da 3 dk, sonra 1'er dk, geri sayımlı); gönderimden sonra "Neden böyle?" ve "Defterine eklendi".
  Giriş alanları yalnızca biçimi doğrular ve bunu dürüstçe söyler.
- **Kanıt Defteri – Kayıtlar:** Tarih, başlık, modül rengi ve `kanit.hikaye` şablonundan üretilen metin.
- **Akşam bildirimi:** `AlarmManager.setWindow` ile 18:30–18:40 (tam zamanlı alarm izni yok), hafta sonu
  11:00; Yorgun · Normal · Enerjik düğmeleri doğrudan tek görev açar. O gün enerji zaten seçildiyse
  bildirim gelmez. `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`'te yeniden
  zamanlanır. İlk açılışta kısa açıklamalı `POST_NOTIFICATIONS` izni; Ayarlar'da saatler, deneme bildirimi
  ve One UI pil rehberi.
- **Çekirdek mantıkla erken gelenler:** Tekrar kuyruğu (4.2: 3, sonra 7 gün) ve hafta sonu
  "Haftalık 1 saat" akışı (en fazla 3 görev, ~60 dk).

### Testler
- 94 test (JVM + Robolectric): ilk paketin hatasız/uyarısız okunması, bozuk paket varyantlarının doğru
  hatayı vermesi, pano temizleme, hassas alan tespiti, seçim algoritması, tekrar kuyruğu, ipucu kilidi,
  hikâye şablonu, bildirim zamanı, renk bilimi, gerçek Room şemasıyla depo testleri (güncelleme, arşiv,
  birleştirme), alarm ve bildirim testleri ve iki uçtan uca akış: ilk açılıştan görevi bitirip deftere
  kadar; bildirimdeki "Normal" düğmesinden doğrudan göreve.
- 17 ekran görüntüsü testi (`app/src/screenshotTestDebug/reference/`).
- Testlerin yakaladığı ve düzeltilen hatalar: bildirim düğmesinin görevi açmadan kendi işini iptal etmesi;
  hatalı bir görevin zincirleme sahte uyarılar üretmesi; adı verilmeyen takımyıldızın birleştirmede eski
  adı ezmesi; "Başka bir tane ver" sonrasında yanlışlıkla "hepsi bitti" denmesi.

### Ertelenenler (Faz 2)
- Yıldız haritası (sekme şimdilik boş), CV'm ve Hikâyelerim sekmeleri, `.defter` dışa aktarma ve
  "Claude'dan yeni paket iste".

### Notlar
- Doğrulama mesajları `strings.xml` yerine okuyucunun içinde: JVM'de test edilebilsinler ve Claude'a
  aynen gönderilebilsinler diye.
- Release APK R8 ile küçültülür (~3,4 MB) ve `imza/cirak.jks` ile imzalanır.
