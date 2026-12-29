# Katkı ve yayın / Contributing and releasing

1. Her kullanıcı değişikliğiyle [CHANGELOG.md](CHANGELOG.md) içindeki **Sıradaki sürüm** bölümüne kısa Türkçe ve İngilizce not ekle. Include user-visible changes, fixes and limitations under **Unreleased** in both languages.
2. [Güvenlik adımlarını](SECURITY.md) uygula. Gerçek kullanıcı verisi, OAuth dosyası, günlük veya imza anahtarı ekleme. Use synthetic fixtures and screenshots only. Never attach credentials or personal media.
3. [Kurulum](docs/SETUP.md) adımlarından sonra `gradle testDebugUnitTest assembleRelease` çalıştır. Test the affected entry points on a clean install and as an upgrade. Record simulated and device results separately.
4. Sürümde notları tarihli sürüm başlığına taşı. Güncel ekran görüntüleri ve sınırlamaları ekle. Match versionName to the tag without the v, increase versionCode and verify the package and signing certificate.
5. Kaynak, geçmiş, belgeler ve açılmış APK taramalarını tamamla. Publish the signed APK at the [expected tag path](docs/SETUP.md) and include a separate line in the GitHub release body with `APK SHA-256`, a space and the 64-character hexadecimal digest. Verify the downloaded bytes, certificate and update discovery.
6. Geçmiş etiketleri ve imzalanmış dosyaları değiştirme. Preserve historical tags and signed artifacts. Never force-push release history.
