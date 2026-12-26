# HalaqohKu (MyCircle)

Aplikasi Android (Jetpack Compose + Material 3 Expressive) untuk mencatat kehadiran dan setoran harian halaqoh secara offline-first.

## Fitur Saat Ini (v2.1.0 — Input Workflow)
- **Setoran**: log multi-entri per hari (satu santri bisa setor lebih dari sekali per hari, tanpa auto-hadir).
- **Absen**: 2 sesi terpisah (`Sesi 1` / `Sesi 2`, nama sesi dapat diubah), mulai kosong tiap sesi, status `H / S / I / A` yang bisa dikosongkan kembali.
- **Editor Setoran full-screen**:
  - Header 2 baris sticky (`BARU` / `EDIT` + tanggal) dengan tombol `Hapus` (konfirmasi) & `Simpan`.
  - Selector **Santri** tanpa card wrapper.
  - 4 card collapsible (default tertutup) dengan tombol `Bersihkan` di bawah card: **Ziyadah** (rentang `Hal. Mulai`–`Hal. Sampai` + smart default lanjutan halaman/juz), **Murojaah** (stepper halaman & ulang + preset `1x–10x`), **Wirid** (grid juz `1–30`, ringkasan maks 3 juz + `+ N Juz`), dan **Catatan**.
- **Pengaturan**: kelola/arsipkan anggota halaqoh, ubah nama sesi, ekspor 2 file CSV terpisah (`absensi_*.csv` & `setoran_*.csv`), salin log WA Ziyadah, pilih mode warna (`Sistem` / `Terang` / `Gelap`), dan bersihkan riwayat.
- **Tema**: Deep Forest Green (`#1B4332`) dengan tonal hierarchy Material 3 Expressive (Light & Dark).

## Tech Stack
- Kotlin `2.2.21`, Jetpack Compose `1.8.2`, Material 3 Expressive (`1.5.0-alpha15`)
- Architecture: MVVM + Room `2.8.5` (schema export aktif di `app/schemas/`)
- `minSdk 26`, `compileSdk 36`, `targetSdk 36`, Java `17`, Gradle `8.13`

## Build Variants
| Variant | Application ID | Version Name | Minify & Shrink |
| --- | --- | --- | --- |
| `debug` | `id.halaqohku.app.debug` | `<versionName>-debug` | Nonaktif |
| `release` | `id.halaqohku.app` | `<versionName>` | Aktif (R8) |

Build lokal:
```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

## GitHub Actions (CI)
Workflow [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml) otomatis membangun APK **debug** dan **release** pada setiap push (mengabaikan `**.md`), PR ke `main`, dan trigger manual (`workflow_dispatch`).

Untuk menghasilkan **release APK yang sudah ditandatangani (siap install)** di GitHub Actions, tambahkan 4 repository secrets berikut di **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64`: isi file `.jks`/`.keystore` yang di-encode Base64 (`base64 -w0 release.jks`)
- `RELEASE_KEYSTORE_PASSWORD`: password keystore
- `RELEASE_KEY_ALIAS`: alias key
- `RELEASE_KEY_PASSWORD`: password key

Jika keempat secret tersebut belum diisi, CI tetap menjalankan build R8 release dan mengunggah file `*-release-unsigned.apk` sebagai artifact.
