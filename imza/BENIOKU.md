# İmza anahtarı

`cirak.jks`, Çırak'ın hem debug hem release derlemelerini imzalar.

**Neden depoda?** Android, bir uygulamanın yeni sürümünü ancak aynı anahtarla imzalanmışsa
eskisinin üzerine *güncelleme* olarak kurar. Anahtar değişirse eski uygulamayı silmek gerekir ve
telefondaki defter (ilerleme, kanıt kayıtları) da silinir. Bu anahtar depoda durduğu için hangi
bilgisayarda ya da bulut oturumunda derlenirse derlensin APK'lar birbirinin üzerine kurulur.

**Risk:** Depo herkese açık; anahtarı herkes görebilir ve onunla APK imzalayabilir. Bu yüzden
Çırak'ı yalnızca kendi derlediğin ya da Claude'un sana doğrudan verdiği APK'lardan kur.
Play Store'da yayınlamak istersen bu anahtarı kullanma; yeni ve gizli bir anahtar oluştur.

- Dosya: `imza/cirak.jks` (PKCS12), takma ad: `cirak`, parola: `cirak-imza`
- Sertifika: `CN=Cirak, O=Eren, C=TR`, 50 yıl geçerli
