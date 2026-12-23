# Finora 3.0 (Compose Multiplatform)

Tulis ulang dari Finora 2.0 (Java). Data mulai dari nol.

## Build APK lewat GitHub (tanpa Android Studio)
1. Bikin repo baru (private boleh), upload semua isi folder ini, termasuk `.github/`.
2. Buka tab **Actions** > **Build Finora** > tunggu job `android` hijau.
3. Unduh artifact **Finora-apk**, ekstrak, install di HP.
4. Uninstall Finora 2.0 dulu (tanda tangan APK-nya beda).

## Build lokal
Buka folder di Android Studio, atau `./gradlew :composeApp:assembleRelease`.

## Tanda tangan
Tanpa keystore, APK ditandatangani debug key. Di GitHub Actions key itu berubah tiap build,
jadi update berikutnya harus uninstall dulu (data hilang). Sebelum dipakai serius, set
`FINORA_KEYSTORE`, `FINORA_STORE_PASSWORD`, `FINORA_KEY_ALIAS`, `FINORA_KEY_PASSWORD`
(simpan sebagai secrets, jangan di-commit).

## Struktur
- `commonMain`: UI, animasi, data, perhitungan
- `androidMain` / `iosMain`: file, waktu, mata uang, share, reduced motion
- `ui/Motion.kt`: semua durasi, easing, dan modifier animasi

iOS: kode Kotlin sudah disiapkan, proyek Xcode belum dibuat.
Belum ada: login/register dan cloud sync (butuh backend).
