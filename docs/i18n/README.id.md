# ChronoBeat (`com.northfield.chronobeat`)

Timegrapher akustik horologi profesional dan penganalisis laju jam tangan mekanis untuk Android, dibangun dengan Kotlin, Jetpack Compose, Material 3, dan mesin audio DSP 48 kHz performa tinggi.

## Ikhtisar
ChronoBeat menjembatani kesenjangan antara timegrapher elektronik meja mahal dan kenyamanan seluler. Dengan memproses ketukan escapement akustik langsung melalui filter bandpass yang dapat disesuaikan 2-14 kHz dan gerbang kebisingan adaptif, ChronoBeat menghitung penyimpangan laju instan (detik/hari), galat detak (milidetik), dan amplitudo kompensasi sudut angkat di 6 posisi jam tangan yang berbeda.

## Arsitektur Utama & Keunggulan
- **Konsol Kuningan & Safir Horologi**: Osiloskop langsung layar terpisah dan kanvas jejak kertas termal dot-matrix bergulir.
- **Pipa Audio DSP 48 kHz**: Penangkapan buffer dering dengan inspeksi FFT latensi nol dan deteksi otomatis BPH autokorelasi (18000–36000 BPH).
- **Keunggulan Asli Android**:
  - Ubin Pengaturan Cepat Alur Kerja COSC 6-Posisi.
  - Widget Glance untuk ringkasan akurasi jam tangan mekanis aktif.
  - Peralihan profil penguatan piezo / USB-C.
- **Monetisasi Dua Tingkat**:
  - *Tingkat Gratis*: Jejak timegrapher akustik tanpa batas offline 100%, prasetel kaliber umum, dan ekspor CSV sesi tunggal.
  - *Tingkat Pro*: Pencarian foto kaliber Firebase AI Logic (`gemini-2.5-flash`), sinkronisasi cloud via Firebase Auth & Firestore, dan sertifikat penanggalan PDF 6-posisi bermerek.

## Perintah Build & Verifikasi
```powershell
# Build varian debug FOSS
.\gradlew :app:assembleFossDebug

# Jalankan verifikasi QA penuh
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Lisensi
Lisensi Apache 2.0 - Hak Cipta 2026 Northfield Software LTD.
