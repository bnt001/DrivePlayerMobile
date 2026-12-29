# Google Drive · Kullanıcı yardımı / User help

## Türkçe

**Kişisel Google Cloud projesi, API anahtarı veya JSON gerekmez.** Uygulamanın Google kaydı yayıncıya aittir. Android istemcisi kaydedildi. Google OAuth hâlâ test aşamasında. Test aşamasında yalnızca yayıncının izin verdiği hesaplar kullanılabilir.

1. Telefonda **＋ → Google Drive → Hesap seç** yolunu izle. Bağlıysan klasörler doğrudan açılabilir.
2. Google’ın gösterdiği erişimi incele. Salt okunur izin tüm Drive dosyalarını görüntüleme ve indirmeyi kapsar. Onay verirsen **Drive’ım** içinde müzik klasörünü aç. Parçaya dokun veya **Tümünü ekle** seç.
3. Hesap değişikliği için **Ayarlar → Hesabı ayır** seç. Gerekirse [Google bağlantılarından](https://myaccount.google.com/connections) erişimi kaldır.
4. Google 10 veya API kapalı uyarısı alırsan uygulama sürümünü ve hata kodunu yayıncıya bildir. Parola, erişim belirteci veya özel dosya bağlantısı paylaşma. Kendi Cloud hesabında işlem yapman gerekmez.

**Daha sınırlı erişim** için **＋ → Yerel dosyalar** ile yalnızca seçtiğin sesleri ekle. Android seçicide Drive sağlayıcısı görünüyorsa buradan dosya seçebilirsin. Sağlayıcı görünmüyorsa veya kalıcı okuma izni vermiyorsa erişim hakkın olan dosyaların telefondaki kopyalarını aç.

## English

**No personal Google Cloud project, API key or JSON is needed.** The publisher handles registration. The Android client is registered. Public access is pending. During testing, only publisher-approved accounts are eligible.

1. Tap **＋ → Google Drive → Choose account**. Returning users may go straight to folders.
2. Review Google's permission to view and download all Drive files. If you agree, open your folder under **My Drive** and tap a track or **Add all**.
3. To switch accounts, use **Settings → Disconnect**. You can also [revoke access in Google](https://myaccount.google.com/connections).
4. For Google error 10 or a disabled API, report the version and error code to the publisher. Never share passwords, tokens or private links.

**For narrower access**, use **＋ → Local files**. Select individual audio files through Android, including Drive if its provider is available. If the provider is absent or does not support persistent read access, open authorized local copies.

### Google 8 · INTERNAL_ERROR

Google yetkilendirme işlemi bir iç hata döndürdü. Tekrar dene, bağlantıyı ve Play Hizmetleri güncellemelerini kontrol et. Kod 8 tek başına nedeni göstermez. Sürerse sürüm ve kodu yayıncıya ilet. Hata mesajındaki adımı da ilet (AUTH, CONSENT, BROWSE veya FOLDERS). Yayıncının paket, imza SHA-1, test kullanıcıları ve API ayarlarını kontrol etmesi gerekir.

Google authorization returned an internal error. Retry, check connectivity and Play services updates, then report the version and code if it persists. Code 8 alone cannot establish the cause. Include the displayed step (AUTH, CONSENT, BROWSE or FOLDERS). The publisher must check package, SHA-1, test users and API configuration.

[Google CommonStatusCodes](https://developers.google.com/android/reference/com/google/android/gms/common/api/CommonStatusCodes) · [AuthorizationClient](https://developers.google.com/android/reference/com/google/android/gms/auth/api/identity/AuthorizationClient)
