# Win11 Launcher (Android)

Launcher Android bergaya Windows 11: taskbar di bawah dengan tombol Start di tengah, Start menu (Pinned + All apps + pencarian), jam & tanggal, wallpaper sistem.

## Fitur
- Taskbar tengah: Start, Search, 4 app pinned, jam & tanggal di kanan
- Start menu: Pinned (grid), All apps (list), pencarian (Enter = buka hasil pertama)
- Tahan lama ikon: Pin/Unpin, App info, Uninstall
- Tahan lama area kosong: ganti wallpaper
- Tombol Back / Home menutup Start menu

## Build APK lewat GitHub
1. Buat repo baru di GitHub, lalu upload / push seluruh isi folder ini.
2. Buka tab **Actions** -> workflow **Build APK** jalan otomatis (atau klik *Run workflow*).
3. Setelah selesai, buka run tersebut -> bagian **Artifacts** -> unduh `Win11Launcher-apk` (isinya `Win11Launcher.apk`).

### Release otomatis
```bash
git tag v1.0
git push origin v1.0
```
APK akan terlampir di halaman **Releases**.

## Build lokal
```bash
gradle assembleDebug     # butuh JDK 17 + Android SDK
```
Hasil: `app/build/outputs/apk/debug/app-debug.apk`

## Pasang & jadikan launcher default
1. Install APK (izinkan "install dari sumber tidak dikenal").
2. Tekan tombol Home -> pilih **Win11 Launcher** -> **Always**.
   Atau: Pengaturan -> Aplikasi default -> Aplikasi layar utama.

## Struktur
```
.github/workflows/build.yml   # CI build APK
app/src/main/java/...         # MainActivity, AppAdapter, AppItem
app/src/main/res/             # layout, drawable, tema
```

APK hasil CI ditandatangani dengan debug key. Untuk rilis Play Store, tambahkan signing config sendiri.
