# Qur'an Online

Aplikasi Android native untuk mendengarkan murottal Al-Qur'an. Antarmuka dibangun menggunakan Kotlin dan Jetpack Compose; tidak menggunakan WebView, HTML, CSS, JavaScript, atau Firebase.

## Fitur native
- Onboarding tiga tahap dan profil pendengar berbasis username.
- Beranda, jelajah qari, daftar surah, profil, favorit, dan riwayat.
- Navigasi dan komponen UI native Jetpack Compose.
- Username dan status onboarding disimpan dengan DataStore.
- Favorit dan riwayat disimpan dalam database Room lokal.
- Tidak ada login Google, email, kata sandi, Firebase, atau sinkronisasi cloud.

## Privasi dan penyimpanan
Seluruh data profil, favorit, dan riwayat tersimpan di penyimpanan privat aplikasi pada perangkat. Data tidak dikirim ke layanan cloud. Menghapus data aplikasi akan menghapus data lokal.

## Build
Jalankan workflow **Build APK** pada GitHub Actions atau:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.
