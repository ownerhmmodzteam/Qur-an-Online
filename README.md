# Qoriah Online

Aplikasi Android Qoriah Online untuk pemutar murottal Al-Qur'an berbasis antarmuka Tilawah dari folder `hmmodz#2`, dibungkus dalam Android WebView lokal agar UI, pemutar, dan aset tetap menjadi satu aplikasi.

Aset WebView disimpan sebagai file normal di `app/src/main/assets` dan dimuat langsung melalui `file:///android_asset/index.html`. Build tidak mengenkripsi aset atau membuat source Java berisi payload aset; source HTML, CSS, dan JavaScript memang dapat dibaca dari APK.

## Fitur
- Onboarding awal dan identitas pendengar berbasis username.
- Tidak ada login Google, email, atau kata sandi.
- Beranda, daftar qari, detail qari, daftar surah, pencarian, playlist, favorit, dan riwayat.
- Pemutar audio, antrean, kecepatan, teks ayat, video latar, dan kontrol media.
- Statistik waktu mendengarkan, rentetan harian, profil, serta pengaturan tampilan.
- Penyimpanan lokal; sinkronisasi Firebase opsional menggunakan Firebase Anonymous Authentication di belakang layar.

## Firebase username-only
1. Buat atau pilih project Firebase.
2. Aktifkan **Authentication → Sign-in method → Anonymous**. Jangan aktifkan Google provider untuk aplikasi ini.
3. Buat Firestore Database.
4. Salin isi `firestore.rules` ke Firestore Rules lalu publish.
5. Isi `window.QURAN_FIREBASE_CONFIG` di `hmmodz#2/firebase-config.js` dan salin konfigurasi yang sama ke `app/src/main/assets/firebase-config.js`.
6. Build ulang APK. Tanpa konfigurasi Firebase, username dan preferensi tetap berfungsi secara lokal di perangkat.

Firebase Anonymous Auth dipakai sebagai identitas teknis yang tidak terlihat oleh pengguna. Username menjadi satu-satunya identitas profil yang diminta aplikasi. Ini diperlukan agar Firestore Rules dapat mengikat data ke pemiliknya; username saja tanpa identitas autentikasi tidak cukup aman untuk mengamankan database.

## Build APK
Jalankan workflow **Build APK** pada GitHub Actions atau jalankan:

```bash
gradle assembleDebug
```

Artifact: `app/build/outputs/apk/debug/app-debug.apk`.

## Sumber data
Daftar qari dan audio menggunakan MP3Quran API. Ayat dan terjemahan menggunakan equran.id. Informasi dan foto qari menggunakan Wikipedia/MAWAQIT sesuai sumber yang tersedia.
