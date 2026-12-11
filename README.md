# Kenalan Android

Aplikasi mobile sosial kampus berbasis Kotlin & Jetpack Compose untuk proyek akhir mata kuliah **Mobile Technology Solution**.

## Teknologi Utama
- **Kotlin** & **Jetpack Compose (Material Design 3)**
- **Arsitektur:** MVVM + Repository Pattern (`data/`, `domain/`, `ui/`)
- **Database & Auth:** Supabase (PostgreSQL, Auth, Storage, RPC)
- **External REST API:** OpenStreetMap Nominatim (Reverse Geocoding) & Open-Meteo (Weather)
- **Maps & Location:** OSMdroid + Google Play Services Location
- **Local Persistence:** Jetpack DataStore (Light/Dark Theme & Settings)

## Cara Menjalankan
1. Buka folder `kenalan-android` di **Android Studio**.
2. Salin `local.properties.example` menjadi `local.properties` (file ini masuk `.gitignore` agar kredensial tidak pernah ter-commit ke repository).
3. Isi nilai `SUPABASE_URL` dan `SUPABASE_ANON_KEY` di `local.properties`:
   ```properties
   SUPABASE_URL=https://your-project-id.supabase.co
   SUPABASE_ANON_KEY=your-supabase-anon-key
   APP_URL=https://your-app-domain.com
   ```
4. Sync Gradle lalu jalankan aplikasi di emulator atau perangkat Android (minSdk 26 / Android 8.0+).
