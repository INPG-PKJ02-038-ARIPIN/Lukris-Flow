# Pengujian pemulihan Android

Gunakan emulator pengujian. Salin 389491_tiny.mp4 dan 15633295_360_640_30fps.mp4 ke direktori assets di samping Check.java. Jalankan bash build di direktori ini dengan perangkat build dan kunci yang sama dengan APK. Pasang APK utama dan test.apk. Jangan bagikan kunci, media atau APK instrumentasi.

    adb shell am instrument -w -e clip main studio.lukris.check/.Check
    adb logcat -s FlowNative FlowTest Lukris

Pilihan main membuka aktivitas utama lalu menunggu pemulihan jika renderer mati. Pilihan both langsung membuka pemulihan. Gunakan 1 atau 2 untuk menguji satu video saja. Harness menyerahkan berkas ke startMovie yang juga digunakan oleh pemilih file. Harness tidak menekan tombol atau menguji editor WebView lengkap. Tunggu log Saved untuk setiap video, ambil MP4 dari Download/Lukris, lalu jalankan python3 verify.py video-asli.mp4 hasil.mp4 dengan ffprobe terpasang. Selesainya instrumentation saja tidak membuktikan ekspor sukses.

### Audit 7.7

After building the app, run `bash tests/android/build-audit first.mp4 second.mp4 /tmp/audit-output` from the repository root with a new output directory. Install the app and the resulting test.apk with the same signing certificate on a test emulator. Run `adb shell am instrument -w studio.lukris.check/studio.lukris.camera.Audit`.

The test uses an isolated cache directory for Vault and 18 frames per clip for separate stabilization and scan tests. Check each mesh status (100), scan status (done), packet count, and mux result individually. MediaCodec writes short test patterns with silent PCM to Download/Lukris. The test does not operate the WebView or measure audiovisual sync.
