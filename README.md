# Kenalan Android

Aplikasi sosial kampus & NFC keychain berbasis **Kotlin** dan **Jetpack Compose (Material Design 3)** untuk proyek akhir mata kuliah **Mobile Technology Solution**.

## Fitur Utama
- **Autentikasi & Aktivasi NFC Keychain:** Welcome, Login, Forgot Password, dan aktivasi token keychain NFC dengan pendaftaran profil kampus.
- **Map & Location Stamps (24 Jam):**
  - Peta interaktif **OpenStreetMap (`osmdroid`)** dengan pin berwarna sesuai *Color Code*, tombol lokasi GPS (*Lokasiku*), dan mode layar penuh.
  - Integrasi REST API publik non-Supabase via **Retrofit**: **Open-Meteo Weather API** (info cuaca real-time area sekitar) dan **OpenStreetMap Nominatim Reverse Geocoding API** (menampilkan nama area lokasi dari koordinat GPS pada peta).
  - Buat, lihat, balas (*thread*), dan hapus Location Stamp lengkap dengan kompresi & upload foto WebP ke Supabase Storage, pilihan audiens (*Publik* / *Mutual aja*), dan perhitungan jarak Haversine + arah kompas.
- **Stamp Thread & History 30 Hari:** Forum balasan pada tiap stamp (otomatis ditutup setelah 24 jam) serta riwayat stamp 30 hari dengan kontrol privasi publik/privat.
- **Explore & Mutualan:** Rekomendasi mahasiswa yang terbuka untuk kenalan dengan filter *Color Code* & fakultas, sistem kirim/terima/tolak PING (dengan kuota maks. 5 pending PING), dan daftar mutualan.
- **Profil, Privasi & Moderasi:** Edit profil lengkap (foto/avatar DiceBear, bio, minat, status *Color Code*, sosial media dengan visibilitas *Publik / Mutual aja / Off*), serta fitur laporkan, putuskan mutual, dan blokir/buka blokir pengguna.
- **Tema & Pengaturan Persisten:** Mendukung tema **Sistem / Terang / Gelap**, preferensi default audiens Stamp (tersimpan di **Jetpack DataStore**), ganti password, dan manajemen pengguna diblokir.

## Arsitektur & Tech Stack
- **Bahasa & UI:** 100% Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Arsitektur:** MVVM (`ViewModel` + `StateFlow`) + Repository Pattern (`data/`, `domain/`, `ui/`, `util/`)
- **Database, Auth & Storage:** Supabase Kotlin SDK (Auth, PostgREST, RPC, Storage)
- **External REST API:** Retrofit + OkHttp + Kotlinx Serialization (Open-Meteo & Nominatim)
- **Location & Maps:** Google Play Services Location (`FusedLocationProviderClient`) & OSMdroid
- **Local Persistence:** Jetpack DataStore Preferences

## Cara Menjalankan
1. Buka folder `kenalan-android` di **Android Studio** (Android Gradle Plugin 8.7+, JDK 17/21).
2. Salin `local.properties.example` menjadi `local.properties` (file ini di-ignore oleh Git sehingga tidak ada kredensial di source code):
   ```properties
   SUPABASE_URL=https://your-project-id.supabase.co
   SUPABASE_ANON_KEY=your-supabase-anon-key
   APP_URL=https://your-app-domain.com
   ```
3. Jalankan Gradle Sync lalu Run pada emulator atau perangkat Android (minSdk 26 / Android 8.0+).

## Build APK & Unit Test
```bash
./gradlew testDebugUnitTest assembleDebug
```
Hasil APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`.
