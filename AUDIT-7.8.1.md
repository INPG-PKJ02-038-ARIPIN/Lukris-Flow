# Audit Lukris Flow 7.8.1

Build 26 untuk Android 10 ke atas. Ruang lingkup mencakup perubahan 7.8 dan 7.8.1. Status **Diuji** menunjukkan alur yang dijalankan di Chromium kecuali jika tertulis Android. **Diubah** menunjukkan hasil pemeriksaan kode yang masih perlu dicoba di perangkat. **Sebagian** menandai batas fungsi atau cakupan pengujian. Hasil satu skenario tidak menjamin seluruh fitur bebas bug.

| No. | Area | Status | Perubahan dan batas pengujian |
|---|---|---|---|
| 1 | Editor lengkap | Terhambat | WebView yang gagal dilepas dan dibuat ulang sekali dengan rendering software. Pengguna bisa mencoba lagi dari pemulihan. Lihat hasil Android di bawah. |
| 2 | Pencarian proyek | Diuji | Pencarian dibersihkan saat proyek dibuat agar proyek baru muncul di beranda. |
| 3 | Cari dan tampilan | Diubah | Kontrol pencarian dan pilihan tampilan dipisahkan dari aksi kartu proyek. |
| 4 | Daftar dan kisi | Diubah | Tombol menu dan buka proyek menjadi elemen terpisah. Ada pengurutan proyek. |
| 5 | Kelola proyek | Diuji | Buat, buka, ubah nama, salin, pindah ke sampah dan pulihkan. Penghapusan permanen terpisah. |
| 6 | Pintasan | Diubah | Aksi beranda dikelompokkan dan area sentuh diperbesar. |
| 7 | Proyek kosong | Diubah | Editor mengarahkan pengguna ke impor dan mencegah ekspor tanpa bahan. |
| 8 | Urutan alat | Diubah | Alat mengikuti pilihan klip atau lapisan. Menu Lainnya memuat perintah tambahan. |
| 9 | Sentuhan dan rasio | Sebagian | Sejumlah tombol utama berukuran 48 piksel CSS. Perlu cek perangkat dengan ukuran font besar dan layar berponi. |
| 10 | Mendatar | Diuji | Tata letak dua kolom pada layar pendek. Tinggi player diuji di 740 × 360. |
| 11 | Kembali dan simpan | Sebagian | Prioritas kembali untuk panel dan proyek. Pemulihan dengan bridge simulasi belum membuktikan pemulihan setelah proses Android mati. |
| 12 | Trim, zoom, playhead | Diuji | Tahan tepi sebelum trim, zoom dua jari dan batas akhir mengikuti item terpanjang. Tombol tambah dipindah agar tidak menutupi ujung klip. |
| 13 | Belah dan keyframe | Diuji | Pemisahan menjaga posisi sumber saat speed ramp dan membagi keyframe. |
| 14 | Timeline panjang | Diuji | Di atas 80 klip, jalur utama hanya membuat elemen di sekitar area layar dan klip terpilih. Uji 500 klip memeriksa penanda saat lompat posisi. Riwayat dibatasi 50 entri dan anggaran memori. Pencarian posisi masih linear. |
| 15 | Track dan sampul | Sebagian | Kunci item, volume, solo dan pemilih sampul. Reset posisi menghormati kunci. Belum semua kombinasi gestur diuji. |
| 16 | Media | Sebagian | Pratinjau, status media hilang dan pencarian ulang file. Belum diuji pindah antarponsel. |
| 17 | Stok dan Pixabay | Sebagian | Kunci disamarkan dan dapat dihapus. Ada penanganan offline dan batas permintaan. Belum diuji dengan akun aktif. |
| 18 | Stiker dan bentuk | Diubah | Favorit dan riwayat pemakaian ditambahkan. |
| 19 | Teks | Diubah | Gaya teks bisa dibuka dari alat lapisan. |
| 20 | Animasi | Diubah | Pengaturan masuk, berulang dan keluar disesuaikan dengan durasi item. |
| 21 | Musik | Diuji | Pangkas kiri audio dan video overlay menyimpan posisi sumber. Mixer PCM, gelombang suara dan sumber caption mengikuti potongan. Uji PCM memakai sinyal hening lalu suara. Sinkronisasi panjang di APK belum terbukti. |
| 22 | Auto Caption | Sebagian | Tinjau sumber sebelum pengenalan suara. Akurasi transkrip perangkat belum diukur. |
| 23 | Filter | Diubah | Pratinjau frame, cakupan filter dan tahan untuk membandingkan. |
| 24 | Transisi | Diuji | Durasi tiap sambungan tersimpan terpisah dan tersedia pilihan terapkan ke semua. |
| 25 | Kode | Diubah | Panel lanjutan mengambil shader statis tanpa menjalankan JavaScript tambahan. |
| 26 | Tracking jalan | Sebagian | Penyaringan titik berulang dan pemeriksaan proyeksi. Peta jalan masih perkiraan. Uji menggunakan data tracking C++ tersimpan. |
| 27 | Free dan Rec Cam | Diuji | Orbit, perpindahan XYZ, penempatan permukaan, penutupan objek dan keyframe kamera diperiksa di browser. |
| 28 | Stabilizer | Sebagian | Pemrosesan mesh diuji terpisah dari editor. Performa antrean panjang di perangkat belum diukur. |
| 29 | Kompres dan ekspor | Diuji | Target ukuran mengatur bitrate. Ukuran akhir bergantung pada encoder dan isi video. |
| 30 | FPS | Sebagian | Ada pemeriksaan kemampuan encoder. Hasil file dengan FPS tertentu tidak menjamin pemutaran waktu nyata di semua perangkat. |
| 31 | Jendela pendek | Sebagian | Panel dan bilah alat dapat digulir. Uji mendatar terbatas, belum mencakup semua keyboard. |

## Dua video di Chromium

Ekspor memakai editor HTML dari build ini dan hasil scan C++ yang disimpan sebelumnya. Kedua MP4 tanpa musik. Angka drift merupakan jarak posisi proyeksi terhadap titik acuan pada sampel, bukan pengukuran semua piksel hasil enkode. Sampel kata diambil dalam jendela hingga 160 frame dari referensi masing-masing.

| Klip | Resolusi | Frame pada 30 fps | Rata-rata semua titik | Persentil 95 | Maksimum |
|---|---|---|---|---|---|
| 389491 | 720 × 1280 | 478 | 0,88 px | 2,99 px | 3,67 px |
| 15633295 | 360 × 640 | 2.402 | 0,49 px | 1,19 px | 2,60 px |

LAGI rata-rata 0,73 px, maksimum 1,20 px pada 60 sampel. HARI rata-rata 0,57 px, maksimum 1,53 px pada 43 sampel. DI SINI rata-rata 0,23 px, maksimum 0,39 px pada 60 sampel. Nilai ini tidak membuktikan drift nol atau peningkatan kecepatan scan.

Pemeriksaan timestamp dengan ffprobe menemukan interval 1/30 detik dengan selisih pembulatan kurang dari 1 mikrodetik. Hasil dekode skala abu-abu 90 × 160 tidak menunjukkan frame hitam atau dua frame identik berturut-turut. Pemeriksaan ini tidak mengukur seluruh gerakan yang tampak oleh mata.

Uji musik terpisah selama dua detik di Chromium menghasilkan 60, 120, 180 dan 240 frame pada 30, 60, 90 dan 120 fps. Durasi audio Opus 2,020 detik. Selisih durasi ini tidak mengukur keselarasan bunyi terhadap gerakan pada detik 57,6.

## Pengujian regresi

- Beranda, trim, penggaris, volume, ramp, transisi, filter dan kompresi diuji dengan `tests/editor72.py`, `tests/editor76.py`, `tests/timeline77.py` dan `tests/ux78.py`.
- `tests/regression781.py` memeriksa penanda 500 klip dan pergeseran audio PCM setelah potong. `tests/export76.py` memeriksa jumlah frame serta durasi audio.
- `tests/road75.cjs` dan `tests/scene74.py` memeriksa geometri, dua klip, Rec Cam dan penempatan objek. `tests/resume.py` memakai simulasi penyimpanan.
- `tests/android/WebViewProbe.java` memuat HTML lokal tanpa editor. `tests/android/Audit.java` menjalankan komponen Android terpisah.

## Hasil Android 7.8.1 build 26

Instalasi pembaruan dan verifikasi tanda tangan APK berhasil. Pengujian menggunakan emulator Android 12 API 31 x86_64 dengan emulasi CPU tanpa KVM, WebView 91.0.4472.114. Hasil tidak dapat digeneralisasi ke semua ponsel.

**Gagal di editor lengkap.** Masing-masing proyek uji mencapai `Media ready`. Renderer berhenti pada `libwebviewchromium.so` di PC `0x16cec23` dengan SIGTRAP. Retry otomatis sekali juga berhenti. Kedua pengujian mengembalikan `status null` sebelum scan terkonfirmasi. Tidak ada MP4 hasil ekspor editor Android lengkap dari kedua pengujian.

**Uji pembanding.** Activity terpisah dengan HTML lokal tanpa media, bridge atau kode editor memicu SIGTRAP di lokasi identik saat JavaScript aktif maupun nonaktif. Ini membuktikan crash dapat muncul tanpa editor pada konfigurasi ini. Penyebab internal Chromium belum diketahui. Perlu pengujian ulang pada perangkat ARM64 atau emulator berakselerasi dengan WebView terkini. Belum ada bukti masalah ini hilang pada ponsel pengguna.

**Lulus terpisah di Android.** Instrumentasi penyimpanan memakai direktori uji. Buat, baca, ganti nama, salin, pindah ke sampah, pulihkan dan hapus berhasil. Cuplikan 18 frame 180 × 320 dari masing-masing berkas mencapai stabilisasi 100% dengan mesh 19.528 byte, lalu scan selesai pada posisi 18. MediaCodec mengenkode dan menggabungkan 12 frame warna sintetis serta audio senyap pada setiap pilihan 30, 60, 90 dan 120 fps. Ini belum memvalidasi kecepatan pada resolusi asli, musik panjang, perpindahan antarperangkat, atau sinkronisasi di detik 57,6.

[Log uji terpilih](tests/android/results-781.txt) · [APK 7.8.1](https://raw.githubusercontent.com/INPG-PKJ02-038-ARIPIN/Lukris-Flow/ffca4fd6148955d20d14412a6a0b8dfc278ba3f4/releases/Lukris-Flow-7.8.1.apk)
