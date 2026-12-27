# Drive Player Mobile • Kurulum / Setup

## Türkçe

Google Drive bağlantısının çalışması için aşağıdaki işlemler uygulamayı yayımlayan kişi tarafından bir kez yapılır. Yerel dosyalar için Google gerekmez.

1. [Google Cloud](https://console.cloud.google.com/) projesinde Google Drive API’yi etkinleştir. Google Auth Platform altında Branding bölümüne uygulama adı, destek ve geliştirici iletişim bilgilerini gir.
2. Audience bölümünde kişisel hesaplar için External ve Testing seç. Test users listesine izin vereceğin Google hesaplarını ekle. Test erişimi süreli olabilir.
3. Data Access altında yalnızca `https://www.googleapis.com/auth/drive.readonly` ekle. Bu kısıtlı kapsam bütün Drive’ı okuma ve indirme yetkisi verir. Uygulama mevcut klasörlerin içeriğini kendi ekranında listeleyip ses dosyalarını okuyabilmek için bunu kullanır. Daha dar `drive.file` kapsamı önceden yetkilendirilmemiş mevcut klasörleri taramaz. Yazma yetkisi istenmez. Genel dağıtım için Google’ın gerekli doğrulamalarını tamamla.
4. Clients → Create client → Android seç. Aşağıdaki paket ve SHA-1 değerlerini kullan. Kendi anahtarınla derlediysen kendi sertifika özetini kullan. Masaüstü OAuth istemcisi, istemci sırrı veya JSON dosyası ekleme.
5. Play Hizmetleri bulunan telefonda **＋ → Google Drive → Hesap seç** yolunu izle. Google’ın iznini onayla. Klasörü aç, bir parçaya dokun veya **Tümünü ekle**. Erişim sona ererse Drive’ı yeniden aç. Hesap değiştirmek için **Ayarlar → Hesabı ayır** seçeneğini kullan. Yetki iptali çevrimdışı kalırsa [Google bağlantılarını](https://myaccount.google.com/connections) kontrol et.

## English

The publisher enables the Google Drive API in Google Cloud, completes Branding in Google Auth Platform and selects External → Testing for personal accounts. Add authorized accounts under Test users. Under Data Access add only `https://www.googleapis.com/auth/drive.readonly`. This restricted scope can view and download all Drive files. It supports browsing existing folders and playing their audio without write access. Complete any required Google verification before public rollout.

Create an Android OAuth client using the package and signing certificate below. For custom builds register your own signing fingerprint. No desktop client, secret or JSON belongs in the app. With Google Play services installed, tap **＋ → Google Drive → Choose account** and grant access. Open a folder and tap a track or **Add all**. Reopen Drive to renew permission. Use **Settings → Disconnect** before switching accounts. If revocation failed, check [Google connections](https://myaccount.google.com/connections).

| Android OAuth | Preview builds |
|---|---|
| Package | `io.github.bnt001.driveplayermobile` |
| SHA-1 | `E2:BC:17:F7:9A:72:F3:86:F8:66:26:86:49:F0:7B:A1:0D:4A:49:9E` |

[Android AuthorizationClient](https://developer.android.com/identity/authorization) • [Drive scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth) • [Drive downloads](https://developers.google.com/workspace/drive/api/guides/manage-downloads)

## Derleme / Build

Linux, JDK 21, Gradle 8.11.1, Android SDK Platform 35 ve Build Tools 35.0.0. ANDROID_HOME SDK dizinini göstermeli. İmza anahtarını proje dışında sakla. İlk adım yeni imza oluşturur. Güncellemelerde aynı anahtarı kullan.

Set ANDROID_HOME to your SDK. Generate a private key outside the project only once. Reuse it for updates. A custom key cannot update the official preview in place.

```bash
export KEYSTORE="$HOME/drive-player-mobile.p12"
keytool -genkeypair -alias mobile -keystore "$KEYSTORE" -keyalg RSA -validity 10000
read -rsp 'Keystore password ' KS_PASS
export KS_PASS
./build.sh
unset KS_PASS
```

Testler / Tests — `gradle testDebugUnitTest`. Çıktı / output — `build/DrivePlayerMobile.apk`.

## Güncelleme biçimi / Release format

GitHub sürüm etiketi `vX.Y.Z`, APK yolu `release/DrivePlayerMobile.apk`, sürüm açıklamasında ayrı satırda `APK SHA-256` ve 64 haneli özet gerekir. Her sürümde versionCode artmalıdır.

Publish a tag vX.Y.Z with a matching versionName, increasing versionCode and an APK at the path above. Include APK SHA-256 followed by the 64-digit digest on its own line in the release notes. The app checks the latest 30 release entries and downloads only from this repository at the selected tag. Android verifies the package during installation.
