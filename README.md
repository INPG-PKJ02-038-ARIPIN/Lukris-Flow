# Lukris Flow
 
## Unduh Lukris Flow 8.2

- [APK universal · Android 10+](https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/main/releases/Lukris-Flow-8.2.apk)
- [EXE · Windows 10/11 x64](https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/main/releases/Lukris-Flow-8.2-Windows-x64.exe)
- [Verifikasi SHA-256](SHA256SUMS)

Di Windows, klik penggaris atau klip untuk memindahkan playhead. Seret garis putih ke waktu yang diinginkan. Tekan **+** di samping nama timeline untuk membuat timeline lain. EXE memerlukan Microsoft Edge WebView2 Runtime. Auto Caption juga memerlukan Microsoft Visual C++ Redistributable x64.

Buka **Efek suara** di Android atau **SFX** di Windows. Pilih ▶ untuk mendengarkan dan + untuk memasukkan efek ke posisi playhead. Volume awal 65%. Proyek menyimpan audio yang ditambahkan. Delapan efek tersedia tanpa internet, 92 lainnya diambil saat dipilih. Data katalog menggunakan GitHub API tanpa kunci pribadi. [Interface Sounds oleh Kenney](https://kenney.nl/assets/interface-sounds) berlisensi CC0, [konversi WAV oleh Calinou](https://github.com/Calinou/kenney-interface-sounds).

Versi uji. Editor diuji melalui Chromium. EXE belum ditandatangani atau diuji di Windows. Uji perangkat Android dan penyelesaian SIGTRAP belum terkonfirmasi.

## Arsip Android 8.0

- [APK universal · 74 MB](https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/main/releases/Lukris-Flow-8.0.apk) untuk ARM64, ARMv7 dan x86-64. Pilih ini jika ragu.
- [APK ARM64 · 42 MB](https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/main/releases/Lukris-Flow-8.0-ARM64.apk) untuk perangkat ARM 64-bit.

Pilih satu APK. Kedua file menggunakan tanda tangan yang sama dengan 7.9. [Verifikasi SHA-256](SHA256SUMS)

Build 28 menambahkan kontrol satu frame dan impor SRT/VTT serta memperbarui pratinjau filter. Pengujian SIGTRAP pada emulator belum tuntas.

Editor video Android 10+ berbasis WebView, Java, C++ dan OpenCV. Versi 6.7 menambahkan Auto Caption offline dan koreksi titik kontak untuk teks 3D pada sisi jalan.

## Android 7.9 · Framekit · Build 27

Pilih klip lalu buka **Framekit**. Panel berisi 290 filter, 1.568 animasi, 405 transisi, 433 efek, 454 template dan 38 preset audio. Pilihan animasi mengikuti jenis item dan fase Masuk, Loop atau Keluar. Untuk transisi, ketuk sambungan dua klip.

- **Filter** tersedia offline. Geser penggaris waktu di panel untuk membandingkan hasil setiap filter pada posisi playhead. Ketuk kartu untuk menerapkannya pada klip, rentang atau proyek.
- **Mata** memutar satu pratinjau Canvas pada kartu. Ketuk lagi untuk berhenti. Pratinjau tidak mengubah timeline.
- **Panah unduh** mengambil paket perintah kecil dari GitHub. Aplikasi memeriksa SHA-256 dan menyimpan perintah item terpilih di cache. Ketuk kartunya untuk memakai animasi atau transisi.
- **Bersihkan cache** menghapus unduhan animasi dan transisi. Proyek tetap menyimpan pilihan. Jika perlu, pilih **Unduh ulang aset proyek** sebelum ekspor. Filter bawaan tetap tersedia.

Uji katalog di Chromium dengan `python tests/framekit79.py video.mp4 releases/Lukris-Flow-7.9.apk`. Gunakan video lebih dari tujuh detik. Opsi `LIVE=1` menguji unduhan GitHub. Uji ekspor dengan `python tests/export79.py pertama.mp4 kedua.mp4 musik.wav hasil.mp4`. Pengujian ini menjalankan editor web. Pengujian WebView dan MediaCodec secara penuh di Android masih diperlukan.

Untuk membangun ulang setelah mengedit modul di folder `framekit`, jalankan `python framekit/assemble.py` sebelum `bash build.sh`. Katalog sumber dan kunci tidak diperlukan untuk merakit ulang editor dari data yang telah dikemas.

## Android 7.8.1 · Versi uji

[Audit 31 area dan hasil pengujian](AUDIT-7.8.1.md). Build 26 mengurangi elemen timeline untuk proyek panjang, menjaga posisi sumber setelah pangkas kiri audio dan overlay, serta memindahkan tombol tambah ke bilah zoom. Baca batas pengujian WebView sebelum memasang.

## Android 7.8 · Versi uji

Cadangkan proyek penting sebelum memasang. Pengujian editor lengkap pada emulator Android 12 x86_64 dengan WebView 91 belum lulus. WebView bisa berhenti dan aplikasi masuk ke Pemulihan.

- Beranda mendukung salin proyek, urutkan, sampah, dan pulihkan.
- Editor memakai dua kolom pada layar mendatar pendek. Pilih klip untuk Belah, Volume, Animasi, dan Hapus. Ketuk Lainnya untuk alat tambahan.
- Timeline mendukung kunci item, pemotongan kurva kecepatan dan transisi per sambungan. Ekspor mendukung target ukuran dan pilihan 30, 60, 90, 120 fps jika encoder mendukung.
- Panel Lanjutan membaca shader statis dari kode JavaScript. Kode JavaScript tambahan tidak dieksekusi.

## Android 7.5

Pilih klip, buka **Kamera 3D → Lacak → Track camera**. Garis hijau menunjukkan petak jalan yang dihitung dari pergeseran titik di beberapa frame. Ketuk petak untuk menempatkan objek. Sudut teks rebahan mengikuti tinggi lokal jika tersedia. **Scene** menampilkan petak dan titik dari sudut lain. Di area minim paralaks atau tekstur, editor masih memakai bidang datar. Ukuran dunia bersifat relatif terhadap asumsi tinggi kamera. Permukaan ini belum memetakan piksel per piksel ataupun memisahkan jalan dari trotoar secara semantik.

Sebelum menambah objek 3D, **Optimalkan 3D** menjalankan lima iterasi penyesuaian kamera dan titik secara bergantian dalam worker, dengan batas 2.500 titik sampel. Kamera pertama tetap. Panjang fokus disesuaikan dalam rentang ±10% dari perkiraan awal. Koreksi distorsi lensa belum tersedia. Pencocokan kunjungan ulang memerlukan posisi kamera berdekatan dan minimal delapan pasangan titik yang sesuai secara geometri serta warna. Ini terbatas untuk lintasan dengan simpangan kecil. Hasil pose dan fokus tersimpan bersama data pelacakan.

Uji geometri dengan `node tests/road75.cjs`. Uji mencakup bidang miring sintetis, data kosong, kurang paralaks, kunjungan ulang, penolakan warna yang tidak sesuai, dan penurunan galat proyeksi. Mode pemulihan Android memakai perender sederhana terpisah dan tidak menerapkan mesh editor.

## Android 7.4

Pilih klip di timeline, buka **Kamera 3D → Lacak**, atur titik hilang dan tekan **Track camera**. Proyek yang sudah dilacak tetap bisa dibuka. Lakukan pelacakan ulang bila ingin mendapatkan warna titik lingkungan dari video.

- **Camera** menampilkan hasil proyeksi. Ketuk titik atau permukaan untuk menambahkan objek. Seret sumbu pada objek atau penggaris di kiri, kanan dan bawah player. Tombol **XYZ** beralih antara posisi dan rotasi.
- **Chain · Layer** menampilkan layer visual yang aktif pada posisi playhead. Pilih satu atau lebih, tekan **Tempel**, lalu ketuk permukaan di video. Pilih kembali lewat panel yang sama dan tekan **Lepas** untuk membatalkan ikatan. Posisi asli di timeline tetap tersimpan. Video lain di Media bisa dipilih sebagai overlay visual tanpa suara. Untuk memindah sumber partikel, aktifkan efek partikel sebelum membuka Chain.
- **Scene** menampilkan titik jalan berwarna toska dan titik lingkungan dengan warna sampel video. Garis jingga menandai bidang hasil estimasi. Bidang bisa miring. Titik dengan paralaks kecil atau galat proyeksi besar disaring.
- **Rec manual** menggunakan geometri tracking untuk menempatkan objek di depan bidang video. Tekan **Titik** untuk menyembunyikan panduan. Rekam gerakan kamera untuk membuat keyframe. Titik panduan dan penggaris tidak ikut diekspor.
- **Oklusi** aktif untuk objek baru. Kedalaman bidang dan beberapa titik bertetangga dipakai untuk memperkirakan bagian yang tertutup. Matikan oklusi pada atribut teks jika muncul potongan yang salah. Hasilnya belum setara dengan segmentasi orang atau kendaraan per piksel.

Data kamera masih memakai bidang jalan sebagai acuan skala. Penyempurnaan arah kamera dan kedalaman dilakukan dengan batas koreksi kecil. Belum ada loop closure global, kalibrasi lensa otomatis, atau rekonstruksi bagian yang tersembunyi. Objek 3D yang diikat pada mode komposisi 2D dirender ke tekstur transparan. Rec manual mempertahankan geometri model.

### Uji 7.4 di Linux

Jalankan dari akar repo dengan video potret dan frame luma 360 × 640. Program benchmark memakai titik hilang untuk klip uji Langkah (478 frame) dan Pagi (2.402 frame).

```sh
g++ -O3 -std=c++17 tests/bench73.cpp -o /tmp/bench74
/tmp/bench74 478 < /tmp/langkah.gray > /tmp/langkah.bin
python tests/scene74.py /tmp/langkah.mp4 /tmp/langkah.bin
```

Uji UI memakai Chromium, Playwright, dan paket tracker C++ melalui simulasi penghubung Android. Pengukuran waktu pada perangkat Android perlu dilakukan terpisah.

## Android 7.3

1. Pilih video di timeline dan buka **Kamera 3D → Lacak**. Geser titik hilang ke arah ujung jalan, lalu pilih **Track camera**. Untuk mendapat titik lingkungan pada proyek versi lama, lakukan pelacakan ulang.
2. **Camera** menampilkan pandangan video. Ketuk jalan, titik jingga, atau bidang tegak yang terdeteksi. Tambah teks, solid atau null. Pilih **Tempel** untuk mengganti titik acuan atau **Lepas** untuk memindahkan objek di kedalaman tetap. Seret satu jari untuk posisi, cubit untuk skala, dan putar dua jari untuk rotasi. Atribut menyediakan posisi dan rotasi XYZ.
3. **Scene** menampilkan jalur kamera dan bidang video bersama titik jalan toska dan hasil triangulasi jingga. Seret untuk orbit, geser dua jari untuk pan, cubit untuk zoom, atau ketuk ganda pada titik untuk fokus. Perubahan sudut pengamat tidak masuk ke ekspor.
4. **Rec manual** membuka kamera komposisi. Tekan Rekam untuk merekam gerakan sebagai keyframe. Kamera manual bekerja pada komposit video dan layer. Area di belakang objek yang tidak terlihat pada rekaman asli tidak direkonstruksi.
5. **Oklusi** bersifat opsional untuk objek tracking. Bidang tegak yang lebih dekat dapat menutupi bagian objek. Uji dulu sebelum ekspor karena bidang ini merupakan perkiraan geometris. Tidak ada segmentasi otomatis orang atau kendaraan.

Tracker C++ memakai operasi SIMD dan pemodelan jalan datar. Pengamatan tambahan dari bagian atas dan samping frame memakai ID negatif. Editor menghitung kedalaman dengan triangulasi beberapa frame dan menyaring hasil dengan galat proyeksi. Data observasi disimpan bersama proyek. Saat dibuka ulang, peta dibentuk dari observasi tersebut tanpa memindai video kembali. Hasil paling baik pada video yang bergerak maju dengan tekstur jelas. Pan murni, gerak objek, dan parallax yang kecil membatasi akurasi. Ini belum merupakan rekonstruksi padat atau bundle adjustment global.

Versi ini juga membawa fitur 7.2 untuk mengelola proyek, menyimpan hasil stabilizer, membatalkan antrean, mengatur nilai dengan penggaris serta mengedit keyframe dan gaya teks.

## Android 7.1

Panel Media menyimpan video, gambar, musik, dan model GLB atau OBJ per proyek. Rec Cam merekam gerakan kamera sebagai keyframe.

Untuk pindah perangkat, pilih **Proyek → Simpan ZIP lengkap** untuk menyertakan media, atau **Simpan ZIP ringan** untuk membawa susunan edit dan data tracking. Setelah mengimpor ZIP ringan, buka **Media → Cari lokasi file** dan pilih file asli. Klip yang sebelumnya memakai stabilizer masuk antrean stabilisasi ulang.

## Android 6.9

Pilihan **Asli** mempertahankan ukuran klip kecil saat ekspor, termasuk 360 × 640. Batas sisi terpanjang 1920 piksel dan pembulatan ke ukuran genap tetap berlaku. Ekspor MediaCodec memperbaiki kompensasi jeda encoder AAC Android dan menjaga bagian akhir audio.

Pada emulator Android 12 x86_64 yang diuji, WebView 128 dan 113 masih crash saat membuka editor. Pengujian memakai editor lengkap di Chromium eksternal dengan pelacakan C++ dan ekspor MediaCodec di APK, tanpa mode pemulihan. Pengujian ini belum membuktikan bahwa editor bisa berjalan sepenuhnya di WebView emulator.

Untuk memeriksa waktu frame dan sinkronisasi musik yang dimulai dari awal klip, jalankan `python tests/android/check_music.py sumber.mp4 ekspor.mp4 musik.wav` dengan FFmpeg, ffprobe, NumPy dan SciPy di komputer penguji.

## Android 6.8

Bilah status tersembunyi saat editor aktif. Usap dari atas untuk melihat jam dan baterai sementara. Area konten memperhitungkan lubang kamera, navigasi sistem dan keyboard.

Jika proses renderer WebView mati, aplikasi melepaskan WebView dan membuka layar pemulihan. Setelah crash, versi WebView yang sama akan membuka pemulihan sampai pengguna menekan **Buka lagi editor lengkap** atau memperbarui WebView. Proyek lama tidak dihapus.

Mode pemulihan memproses satu klip baru dalam satu lintasan dengan decoder Android, pelacakan kamera C++ dan encoder AVC MediaCodec. Masukkan judul dipisahkan koma. Masing-masing ditempatkan pada bidang jalan selama bagian waktunya. Mode ini menghasilkan MP4 tanpa audio dengan sisi terpanjang 320 piksel, mempertahankan waktu frame sumber dan tidak memuat timeline, efek, atau checkpoint editor. Biarkan layar terbuka sampai file tersimpan di Download/Lukris.

## Auto Caption

Pilih video atau audio di timeline, tekan Auto Caption dan tentukan sumber serta bahasa. Pilih Buat caption. Teks dapat dipilih, dipindah, diubah atau dihapus. Membuat ulang caption untuk sumber yang sama menggantikan kelompok caption sebelumnya. Ulangi setelah mengubah trim atau speed ramp. Klip tanpa trek suara memerlukan sumber audio lain.

Whisper Tiny multibahasa Q5_1 dikemas dalam assets/speech.bin. Audio didekode pada perangkat dalam interval 25 detik dan diubah menjadi mono 16 kHz. Periksa ejaan nama, batas kalimat dan segmen dengan musik latar. Lisensi Whisper, whisper.cpp, OpenCV, Font Awesome dan Three.js tersedia di assets/licenses.

## Pelacakan 6.7

Teks kiri, kanan dan dinding yang berjangkar di bidang jalan memakai pelacakan lokal pada 80% jarak ke ujung jauh garis dasar. Ketika batas deformasi tercapai, sisa koreksi menggeser posisi seluruh teks. Proses ini berjalan setelah penempatan atau perubahan teks, dengan pembacaan tambahan hingga 201 frame dari titik acuan pada timeline 30 fps. Hasil disimpan di proyek. Jika belum selesai saat menekan ekspor, aplikasi menunggu hasilnya. Jika tidak ada cukup fitur valid, aplikasi kembali memakai estimasi pelacakan utama.

## Build dari source

Siapkan JDK 21, ECJ, Android SDK 35, Build Tools 35, NDK r27c, CMake, Ninja, Python 3 dan kompiler C++ pada Linux. Sesuaikan jalur lokal di skrip. Sediakan keystore dan sandi Anda sendiri melalui KEYSTORE dan PASS. Untuk OpenCV, ikuti langkah di bagian 6.5. Unduh source whisper.cpp dengan perintah berikut.

```sh
export WORK=/tmp/lukris-whisper
mkdir -p "$WORK"
curl -fsSL https://codeload.github.com/ggml-org/whisper.cpp/tar.gz/refs/tags/v1.7.6 | tar -xz -C "$WORK"
bash compile
bash compile-mesh
bash compile-speech
bash link-speech
bash build.sh
```

Model asal tersedia di https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-tiny-q5_1.bin. Tes Python memakai Chromium dan Playwright. tests/captions.py menguji antarmuka dengan jembatan Android simulasi. tests/world.py memeriksa seleksi dan rotasi.

## Panduan proyek

Android 10 ke atas. Aplikasi menampilkan daftar proyek lokal dan meneruskan tugas aktif yang terputus secara otomatis. Untuk berpindah perangkat, pilih Proyek → Simpan proyek atau tekan Jeda → Simpan proyek saat memproses video. Pindahkan berkas dan pilih Proyek → Buka proyek. Jangan ekstrak ZIP. File berisi media asli dan tidak dienkripsi. Impor hanya berkas tepercaya.

## Catatan implementasi

- Satu tugas tertunda dan satu draf aktif. Penyalinan lokal dapat dilanjutkan jika penyedia dokumen memberi izin baca persisten. Tunggu hingga penyalinan awal selesai sebelum menutup aplikasi.
- Jurnal C++ memuat data setiap sampel beserta status solver dan CRC. Decoder dapat membaca ulang beberapa frame dari keyframe terdekat untuk membentuk piramida gambar terakhir. Rekaman terakhir yang tidak utuh dibuang.
- Ekspor menyimpan JPEG dan PCM tiap frame sebelum encoding. Cache dapat lebih besar dari video asli. Tiap bagian video memuat hingga 96 frame. Saat penggabungan, aplikasi membaca 1.600 sampel stereo dari setiap frame dan mengodekan audio AAC 48 kHz dalam satu sesi untuk seluruh proyek. Encoding bagian yang belum selesai, atau bagian dengan konfigurasi perangkat berbeda, dapat diulang dari cache. Penggabungan MP4 final dapat diulang. Transisi dan gerak dihitung dari waktu timeline. Frame pertama setelah lanjut memakai riwayat blur dari JPEG.
- Saat decode audio terputus, kanal yang belum selesai dapat didekode ulang. Transfer ZIP yang terputus perlu diulang. Pemulihan melindungi dari penutupan proses dan tidak menjamin pemulihan setelah kehilangan daya atau kerusakan penyimpanan.
- Data lokal hilang jika penyimpanan aplikasi dihapus. Salin paket ke lokasi aman untuk pemulihan lintas perangkat.

Tracker memakai radius awal 63 piksel pada gambar analisis. Jika gerak kurang seragam dan titik lokal mencukupi, radius dipersempit ke 48 piksel. Pencarian meluas pada area minim tekstur. Model affine dihitung sekali per jangkar dan disimpan untuk menggambar frame berikutnya.

## Kompres video

Pilih klip video lalu Kompres. Pilih Hemat (1,2 Mbps), Seimbang (2,2 Mbps), Detail (6 Mbps) atau geser pengatur manual (0,5 hingga 12 Mbps). Ekspor video memproses seluruh timeline termasuk musik dan teks. Estimasi ukuran memakai bitrate dan durasi. Ukuran akhir bergantung pada encoder. Aplikasi Android memakai MediaCodec H.264 dan AAC. Kompresi ini mengatur berkas hasil, cache sementara tetap membutuhkan ruang terpisah.

Browser Chromium yang mendukung WebCodecs H.264 dan Opus memakai mp4-muxer 5.2.2 dengan lisensi disertakan di HTML. Hasil browser disusun di RAM. Browser lain dapat memakai MediaRecorder dan menghasilkan WebM. Gunakan APK untuk proyek besar.

## Build

Perbarui jalur lokal di compile dan build.sh sesuai lokasi NDK r27c, Android SDK API 35, Build Tools 35 dan ECJ. Jalankan bash compile, bash compile-mesh lalu bash build.sh dengan JDK 21 dan Python 3. Tentukan lokasi keystore sendiri dan sandi melalui variabel lingkungan. Kunci penandatanganan tidak disertakan.

## Uji

- tests/track.cpp membandingkan dua instance C++ dengan input grayscale mentah 360×640 pada stdin dan jumlah frame sebagai argumen.
- tests/Crash.java menguji pemotongan jurnal. tests/Portable.java menerima jalur MP4 untuk pengujian ZIP.
- tests/resume.py membutuhkan Chromium, Playwright, serta Contoh-Checkpoint-102.zip di folder induk. Jalankan dari root kode. Bridge Android disimulasikan.

### Uji proses terpisah

tests/kill.cpp menggunakan mesin tracking yang sama dengan APK, dengan input mentah grayscale 360×640. Argumen berturut-turut adalah jumlah frame, indeks sampel tempat proses uji dihentikan dengan SIGKILL (atau -1), awalan jalur keluaran, dan jalur video mentah. Jalankan lagi dengan -1 serta jalur yang sama untuk membaca status dan melanjutkan. Bandingkan file .bin dengan hasil proses tanpa interupsi di jalur berbeda. tests/Restart.java menguji pembacaan jurnal dengan paket yang sama. Program uji Java berhenti dengan kode 77 pada sampel yang ditentukan, lalu memuat ulang jurnal saat dijalankan kembali.

## Koreksi 6.4

Untuk teks kiri, kanan, dan dinding yang menempel pada tanah, proyeksikan kembali titik tengah dan titik kedua di garis dasar ke bidang jalan. Gunakan titik yang masih terlihat saat bagian terdekat melewati tepi layar. Transformasi disimpan dalam memori dan dipakai bersama oleh garis bantu, pratinjau, dan ekspor. Rotasi manual X atau Z tetap memakai satu titik. Perubahan ini tidak menambah pembacaan video. Kode tampilan juga menghindari operator penugasan logis yang tidak dikenali WebView 83.

Uji browser dengan kedua klip memakai data scan dari C++ pada komputer. Perkiraan simpangan mengukur selisih proyeksi terhadap optical flow OpenCV (Lucas–Kanade dan affine RANSAC) pada gambar 360 × 640, dikalikan dua untuk keluaran 720 × 1280. Ini perkiraan lokal, terutama pada sambungan permukaan dan dekat batas frame. Laporan CSV mengukur koordinat Y pada 80% jarak titik tengah ke ujung terjauh, dari sesudah frame acuan hingga pelacakan pembanding tidak lagi andal. Kolom akhir mengukur 20 frame terakhir dari interval tersebut. Angka di titik tengah diukur terpisah pada rentang hingga dua detik ke dua arah dari acuan.

## Lukris Flow 6.5

Pilih Proyek baru lalu tambah media. Ketuk judul editor untuk mengganti nama. Tombol kembali menyimpan draf ke daftar proyek. Di timeline, ketuk video lalu Stabilizer. Ketuk persentase di kanan atas untuk melihat antrean. Geser daftar jika ada lebih dari tiga pekerjaan. Matikan stabilizer pada klip untuk kembali ke gambar asli. Stok → Tambah API key Pixabay membuka kolom kunci. Kunci disimpan dalam localStorage perangkat tanpa enkripsi khusus. Seret teks yang terlihat pada pemutar untuk memindahkannya.

Decoder.java diadaptasi dari https://github.com/INPG-PKJ02-038-ARIPIN/stabil-videos pada revisi 7299470790113e6a93e52ca8f27d82887c8feb6f. mesh.cpp menerapkan algoritme dari upstream/stabil.py ke C++ dengan OpenCV. Lisensi GPL versi 3 dan lisensi OpenCV tersedia dalam assets/licenses. Dua lintasan per klip, satu klip aktif pada satu waktu. Koreksi disimpan bersama proyek dan diterapkan melalui WebGL saat pratinjau dan ekspor dengan pembesaran 1,18×. Jika terputus, pekerjaan stabilisasi yang belum menghasilkan berkas koreksi akan mengulang klip tersebut saat proyek dibuka kembali. Tunggu antrean selesai sebelum berpindah proyek atau mengekspor.

Sebelum menjalankan bash compile-mesh, siapkan OpenCV Android dari Maven Central.

```sh
mkdir -p /tmp/oc65
curl -fL https://repo.maven.apache.org/maven2/org/opencv/opencv/4.12.0/opencv-4.12.0.aar -o /tmp/oc65/cv.aar
unzip -qo /tmp/oc65/cv.aar 'prefab/*' 'jni/*' -d /tmp/oc65
```

Jalankan python tests/touch.py video.mp4 dengan Playwright dan Chromium untuk menguji sentuhan, panel API key dan pemulihan proyek di browser. Stabilizer dalam aplikasi memerlukan Android.

## Player 6.6

- Sentuh video, gambar, stiker, bentuk atau teks di pemutar untuk memilih baris timeline yang sesuai. Seret di 2D untuk memindahkan. Dalam jarak 7 piksel layar dari sumbu tengah, garis magenta muncul. Lepas untuk mengunci atau lanjut tarik melewati 12 piksel untuk melepaskannya.
- Ketuk 3D untuk membuka dunia dari arah Rec Cam. Garis toska menandai bidang rekaman. Ketuk Bebas untuk melihat kamera dan cakupannya dari luar. Pandangan kedua mode disimpan terpisah selama sesi. Kisi, garis bantu, dan navigasi pengamat tidak mengubah hasil ekspor.
- Di kedua mode, geser satu jari untuk orbit. Geser dua jari untuk pan atau cubit untuk zoom di titik sentuh. Reset di Orbit mengembalikan sudut pandang awal. Ketuk Orbit untuk beralih ke Objek, lalu geser pada objek untuk memutarnya dan menyimpan rotasi di proyek. Reset di Objek mengatur ulang transformasi objek.
- Dunia editor memakai bidang bertekstur, dengan jarak antar-layer diperbesar di tampilan Bebas untuk memudahkan navigasi. Klip dan hasil tracking-nya ditampilkan sebagai satu komposit. Ini tidak merekonstruksi geometri jalan dari video. Tombol Kamera 3D membuka panel pelacakan.
- Pustaka Three.js r128 dan font Font Awesome Free 6.7.2 disertakan secara lokal di dalam HTML. Lihat assets/licenses untuk lisensi. Emoji stiker merupakan konten pengguna. Versi Android tetap memerlukan WebGL untuk mode ruang dan stabilizer.
- Tes UI dengan python tests/world.py video.mp4 memakai video potret 389491_tiny.mp4, Chromium dan Playwright.
