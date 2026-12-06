# Banana Booster 🍌

Pengganti Game Turbo buatan sendiri untuk Advan X1: **modul KernelSU** (tuning CPU/GPU, root) + **aplikasi** (sidebar overlay + menu).

```
module/   modul KernelSU  -> zip & pasang lewat KernelSU Manager
app/      aplikasi Android (Kotlin murni, tanpa AndroidX/Compose, ringan untuk build di Termux)
design/   prototipe desain (Tab-1..5, App, Game, Landscape) + icon-source.jpg
```

## Cara kerja
- `app` tidak menyentuh /sys langsung. Semua aksi root lewat satu shell `su` persisten (`core/Root.kt`) yang memanggil `bbctl` milik modul.
- `module/bin/bbctl`: `profile`, `cool`, `clearram`, `stats`, `status`, `set/get <toggle>`, `game start|stop`, `float <pkg/kelas> [l t r b]`.
- Angka profil ada di `/data/adb/banana_booster/profiles.conf` (persen dari frekuensi maks; LITTLE/BIG dipisah). Edit tanpa build ulang.
- `OverlayService` memantau app di depan (`dumpsys window`); game dari daftar masuk -> `bbctl game start <mode>`, keluar -> `game stop` (kembali ke mode dasar).
- Tombol **Action** di KernelSU Manager (modul) mengganti mode Hemat -> Seimbang -> Turbo.

## Fitur sidebar
| Tab | Isi |
|---|---|
| BOOST | FPS, CPU, GPU, ping, suhu; tombol mode, pendinginan, bersihkan RAM |
| MUSIK | judul, artis, progres, prev/play/next (MediaSession). Butuh akses notifikasi: tombol BERI AKSES mencoba lewat root dulu, lalu membuka Settings |
| ADV | Thermal+, Pill FPS & Suhu, Jangan Ganggu, Prioritas Jaringan, Bersihkan RAM otomatis, Kunci Gestur; berlaku langsung walau sedang main |
| APP | Catatan + Kalkulator (jendela overlay buatan sendiri, bisa diseret), Browser/Pesan/Musik/Perekam + app pilihan (dibuka freeform lewat root) |
| ⚙ | posisi, tinggi, transparansi, ukuran, sudut, batas suhu, warna aksen, ciutkan otomatis, selalu tampil |

Catatan perilaku toggle Advanced:
- **Thermal+** tidak menaikkan batas kernel. Ia membuat Thermal API melapor "tidak panas" (`cmd thermalservice override-status 0`) agar game tidak menurunkan kualitas sendiri. Hook tambahan ada di `profiles.conf` (`THERMAL_ON_CMD` / `THERMAL_OFF_CMD`). Sebagai pengaman, app memicu pendinginan 2 menit kalau suhu >= **Batas suhu** (default 75°C, atur di tab ⚙).
- **Prioritas Jaringan** = mode Wi-Fi latensi rendah/performa tinggi (`cmd wifi force-*`); tidak berpengaruh di data seluler.
- **Kunci Gestur** = screen pinning task game (`am task lock`). Eksperimental.
- **Pill FPS & Suhu** = overlay kecil di atas layar game, sentuhan tembus ke game.
- **Jendela mengambang eksternal** butuh freeform. `bbctl float` mengaktifkan `enable_freeform_support` dan `force_resizable_activities` sekali (mungkin perlu reboot), lalu `am start --windowingMode 5` dan `am task resize`. Kalau ROM menolak, app terbuka layar penuh biasa; lihat `bb.log`.

## Build di GitHub (tanpa Termux)
1. Buat repo baru, upload isi folder ini (termasuk `.github/`), commit ke branch `main`.
2. Buka tab **Actions** -> workflow "Build Banana Booster" jalan otomatis (atau Run workflow).
3. Selesai: unduh artifact **BananaBooster-apk** (`app-debug.apk`) dan **BananaBooster-module** (zip modul).
Kalau gagal, salin log langkah yang merah.

## Build manual
Modul:
```
cd module && zip -r ../BananaBooster-module.zip . -x '*.DS_Store'
```
Aplikasi (Termux, JDK 17 + gradle + aapt2 terpasang):
```
gradle wrapper --gradle-version 8.9     # sekali saja, membuat gradlew
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
Kalau aapt2 Gradle gagal di Termux, buka komentar `android.aapt2FromMavenOverride` di `gradle.properties`.

## Uji pertama
1. Pasang modul -> reboot. Cek: `su -c "/data/adb/modules/banana_booster/bin/bbctl status"`
2. Pasang APK, buka, **Beri izin overlay**, **Daftar Game**, **Mulai sidebar**.
3. Cek log: `cat /data/adb/banana_booster/bb.log`

## Status verifikasi
- Seluruh kode Kotlin sudah dikompilasi dengan Kotlin 2.0.21 terhadap android.jar API 34 (tanpa error/peringatan). Evaluator kalkulator dan logika `pick()`/`adv_on()` di bbctl sudah diuji jalan.
- **Belum diuji:** build Gradle/aapt2 (termasuk `res/font/fredoka.xml` dengan variation settings), dan semua perilaku di HP.
- Versi AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9 / compileSdk 35: sesuaikan dengan yang terpasang di Termux-mu.
- Path sysfs Helio G100 (`policy*`, devfreq `*mali*`, `/sys/kernel/ged/hal/gpu_utilization`) perlu dicek dengan `bbctl status`; kalau GPU tidak berubah, kontrol MTK GED/gpufreq belum ditulis.
- SELinux di ROM EvoX bisa memblokir sebagian tulis; lihat `bb.log` ("gagal tulis").
- FPS = estimasi dari SurfaceFlinger; nama layer tiap game bisa beda.
- Font Fredoka (SIL OFL 1.1) dari github.com/google/fonts, dibundel sebagai `res/font/fredoka_vf.ttf`.

## Roadmap
Kontrol GPU/GED MTK, WebUI KernelSU, pill bisa digeser, tambah/atur urutan app dari dalam sidebar, jendela Browser (WebView) buatan sendiri.
