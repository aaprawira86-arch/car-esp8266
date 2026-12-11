# WiFi Car Controller

- `app/` + `.github/workflows/build.yml` : aplikasi Android (APK dibangun otomatis oleh GitHub Actions)
- `esp8266_wificar/` : sketch Arduino untuk ESP8266

## Cara build APK
1. Upload semua isi folder ini ke repo GitHub (branch `main`).
2. Buka tab **Actions** -> workflow **Build APK** (jalan otomatis saat push).
3. Setelah hijau, buka run-nya -> **Artifacts** -> download `WifiCar-debug-apk`.
4. Ekstrak zip, install `app-debug.apk` di HP.

## Cara pakai
1. Upload sketch ke ESP8266.
2. Sambungkan HP ke WiFi `WifiCar` (password `12345678`).
3. Buka aplikasi, IP default `192.168.4.1`.
