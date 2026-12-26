# Qoriah Online

**Qoriah Online** adalah aplikasi Android untuk mendengarkan murottal Al-Qur'an dari berbagai qari. Aplikasi ini menggabungkan katalog qari dan surah, pemutar audio, teks ayat, playlist, statistik mendengarkan, serta antarmuka bergaya *liquid glass* dalam satu aplikasi.

> **Qoriah Online — Temukan ketenangan melalui lantunan ayat suci Al-Qur'an.**

---

## Informasi aplikasi

| Informasi | Detail |
|---|---|
| Nama aplikasi | Qoriah Online |
| Package ID | `app.qoriah.hmmodz` |
| Versi proyek | 1.0.0 |
| Version code | 1 |
| Platform | Android |
| Minimum Android | Android 7.0 (API 24) |
| Target Android | Android 14 (API 34) |
| Bahasa native | Java |
| Antarmuka | HTML, CSS, dan JavaScript |
| Runtime tampilan | Android WebView lokal |
| Build system | Gradle |
| Java | JDK 17 |
| Android Gradle Plugin | 8.5.2 |
| Compile SDK | 34 |
| Pengembang | Muhammad Raihan Musalah |

## Fitur aplikasi

### Beranda dan katalog
- Beranda dengan rekomendasi dan pintasan untuk melanjutkan audio.
- Katalog qari yang datanya diambil dari MP3Quran API.
- Daftar surah Al-Qur'an beserta informasi nama dan nomor surah.
- Halaman detail qari dan daftar surah yang tersedia dari qari tersebut.
- Pencarian untuk membantu menemukan qari atau surah.
- Foto dan informasi qari dengan sumber gambar yang tersedia.

### Pemutar murottal
- Pemutar audio dengan kontrol putar, jeda, sebelumnya, dan berikutnya.
- Antrean pemutaran, mode acak, dan pengulangan.
- Pengaturan volume dan kecepatan pemutaran.
- Tampilan progres serta durasi audio.
- Teks Arab ayat yang dapat ditampilkan saat audio diputar.
- Sinkronisasi penanda ayat dengan audio apabila data timing tersedia.
- Kontrol media Android melalui notifikasi dan media session.
- Dukungan pemutaran audio di latar belakang melalui foreground service Android.

### Personalisasi dan aktivitas
- Onboarding awal dan pembuatan username.
- Profil dengan username dan bio.
- Favorit surah dan favorit qari.
- Playlist bawaan dan daftar putar.
- Riwayat atau daftar terakhir diputar.
- Statistik waktu mendengarkan dan rentetan aktivitas harian.
- Bacaan atau ayat pilihan pada beranda.
- Pengaturan tema, warna, tampilan, ukuran teks Arab, font, latar, dan elemen beranda.

### Fitur tambahan pemutar
- Video sebagai latar pemutar dengan pilihan video yang tersedia dari konfigurasi.
- Timer tidur dengan pilihan durasi atau berhenti setelah surah selesai.
- Pengulangan ayat dengan rentang ayat yang dipilih.
- Panel tambahan untuk tindakan dan pengaturan pemutar.
- Pengaturan tampilan Dynamic Island eksperimental pada perangkat yang kompatibel dan memiliki bridge/plugin pendukung.

### Antarmuka
- Desain gelap modern dengan elemen *liquid glass*.
- Tata letak responsif untuk ukuran layar Android.
- Mode pemutar layar penuh.
- Penyembunyian scrollbar WebView.
- Navigasi dan interaksi melalui antarmuka web lokal.

## Sumber data dan layanan eksternal

Aplikasi menggunakan layanan eksternal berikut untuk mengambil konten:

| Kegunaan | Sumber |
|---|---|
| Katalog qari dan surah | [MP3Quran API v3](https://www.mp3quran.net/api/v3/) |
| Audio murottal | Server audio yang disediakan data MP3Quran |
| Teks Arab dan data surah | [AlQuran Cloud](https://alquran.cloud/) |
| Teks ayat dan terjemahan Indonesia | [equran.id API](https://equran.id/) |
| Foto dan informasi qari | Wikipedia/Wikimedia dan CDN MAWAQIT |
| Video latar | URL video pada konfigurasi proyek |

### Konfigurasi video latar

Daftar video berada di:

`hmmodz#2/video/config.json`

Konfigurasi yang tersedia saat dokumentasi ini diperbarui:

- `hujan.mp4` — https://files.catbox.moe/4llwwo.mp4
- `hmmodz.mp4` — https://files.catbox.moe/u98p51.mp4

Daftar video dapat diperbarui melalui konfigurasi yang dibaca oleh `app/src/main/assets/video.js`. Pastikan URL video dapat diakses publik dan menggunakan format yang didukung browser Android.

## Penyimpanan dan privasi

- Username, bio, favorit, riwayat, statistik, playlist, dan preferensi antarmuka disimpan menggunakan penyimpanan lokal perangkat seperti `localStorage`.
- Aplikasi tidak meminta login Google, email, atau kata sandi.
- Pada konfigurasi repository saat ini, Firebase tidak diaktifkan: `app/src/main/assets/firebase-config.js` berisi nilai `null`, dan sinkronisasi cloud tidak berjalan.
- Koneksi internet digunakan untuk mengambil katalog qari, audio, teks ayat, terjemahan, foto, dan video dari layanan sumber.
- Aset HTML, CSS, dan JavaScript disimpan sebagai file biasa di APK. Aset tersebut **tidak dienkripsi** dan dapat dibaca atau diperiksa.
- Tidak ada klaim bahwa aplikasi sepenuhnya offline; konten yang diambil dari layanan eksternal memerlukan koneksi internet.

## Struktur proyek

```text
.
├── app/
│   ├── src/main/
│   │   ├── java/app/qoriah/hmmodz/
│   │   │   ├── MainActivity.java
│   │   │   └── MediaPlaybackService.java
│   │   ├── assets/
│   │   │   ├── index.html
│   │   │   ├── video.js
│   │   │   ├── account.js
│   │   │   ├── kaca.css
│   │   │   └── firebase-config.js
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── hmmodz#2/
│   └── video/
│       └── config.json
├── firestore.rules
├── build.gradle
├── settings.gradle
└── .github/workflows/
    └── apk.yml
```

### Komponen utama

- **MainActivity.java** — Activity Android yang menyiapkan WebView, JavaScript bridge, mode immersive, navigasi tautan, dan pengunduhan melalui Android DownloadManager.
- **MediaPlaybackService.java** — foreground service untuk notifikasi media, MediaSession, metadata, status pemutaran, dan kontrol media.
- **index.html** — antarmuka utama, katalog, halaman qari, daftar surah, pemutar, dan logika aplikasi.
- **account.js** — onboarding, username, profil, dan penyimpanan data profil lokal.
- **video.js** — pemilihan serta pemutaran video latar.
- **kaca.css** — gaya tambahan untuk panel *liquid glass* dan komponen pemutar.
- **firebase-config.js** — konfigurasi Firebase; saat ini dinonaktifkan.
- **firestore.rules** — aturan Firestore yang disiapkan untuk penggunaan Firebase jika integrasi cloud diaktifkan dan diuji kembali.

## Build APK

### Persyaratan
- JDK 17.
- Gradle 8.9.
- Android SDK Platform 34.
- Android Build Tools yang sesuai dengan SDK.

### Build melalui terminal

Dari direktori utama repository:

```bash
gradle assembleDebug
```

APK debug akan dihasilkan di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Build melalui GitHub Actions

Repository menyediakan workflow **Build APK** pada:

`.github/workflows/apk.yml`

Workflow berjalan ketika ada push atau saat dijalankan manual melalui GitHub Actions. Hasil APK diunggah sebagai artifact bernama `quran-apk`.

## Pengembangan

1. Clone repository.
2. Buka proyek menggunakan Android Studio atau lingkungan yang mendukung Gradle.
3. Pastikan JDK 17 dan Android SDK 34 tersedia.
4. Lakukan perubahan pada source Java atau aset web sesuai kebutuhan.
5. Jalankan build debug dan uji APK pada perangkat Android.
6. Periksa logcat ketika menemukan crash atau masalah pemutaran.

Contoh clone:

```bash
git clone https://github.com/ownerhmmodzteam/Qur-an-Online.git
cd Qur-an-Online
gradle assembleDebug
```

## Catatan

- Ketersediaan audio, foto, teks, terjemahan, dan video bergantung pada layanan eksternal masing-masing.
- Perubahan API atau server pihak ketiga dapat memengaruhi konten aplikasi tanpa perubahan pada source aplikasi.
- Fitur yang memerlukan bridge/plugin perangkat tertentu hanya tersedia jika komponen pendukung tersebut tersedia pada build yang digunakan.
- Sebelum merilis APK untuk publik, lakukan pengujian pada beberapa versi Android, terutama pemutaran latar belakang, notifikasi media, izin notifikasi, dan pemulihan setelah aplikasi ditutup.

## Kredit

**Qoriah Online**  
Dikembangkan oleh **Muhammad Raihan Musalah**.

Terima kasih kepada penyedia API, layanan data Al-Qur'an, dan kontributor sumber terbuka yang mendukung pengembangan aplikasi ini.
