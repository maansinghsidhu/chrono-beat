# Kebijakan Privasi — ChronoBeat

**Tanggal Efektif:** 27 Desember 2026  
**Pengembang:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Alamat:** 89 Queens Head Road, Birmingham, United Kingdom

## 1. Pemrosesan Akustik Berbasis Lokal
ChronoBeat (`com.northfield.chronobeat`) memproses audio mikrofon secara eksklusif di dalam memori menggunakan pipa DSP 48 kHz pada perangkat (filter bandpass 2–14 kHz, gerbang kebisingan adaptif, autokorelasi BPH, penyimpangan laju, galat detak, dan perhitungan amplitudo sudut angkat). Buffer audio mentah **tidak pernah direkam ke disk, disimpan, atau dikirimkan** ke server mana pun.

## 2. Penyimpanan Lokal
Entri Brankas Jam Tangan, sesi penanggalan COSC 6-posisi, prasetel kaliber, ambang batas gerbang kebisingan, dan preferensi Anda disimpan secara lokal di perangkat Anda menggunakan Android Room dan DataStore. Anda dapat mengekspor atau mengimpor cadangan JSON serta laporan CSV/PDF kapan saja menggunakan pemilih file sistem Android.

## 3. Masuk Google & Sinkronisasi Cloud Opsional
Masuk Google (Android Credential Manager + tenant Firebase Auth `chrono-beat-q1slc`) dan sinkronisasi meja Firestore (database bernama `chrono-beat`) bersifat opsional. Ketika Anda memilih untuk masuk dan menyinkronkan, hanya profil Brankas Jam Tangan terstruktur dan ringkasan sesi penanggalan Anda yang disimpan di bawah catatan pengguna terisolasi tenant Anda.

## 4. Pencarian Kaliber AI Opsional (Gemini 2.5 Flash)
Ketika Anda secara eksplisit memanggil **Analisis Kaliber** (Analyze Caliber), kueri referensi yang Anda ketik dan foto pelat/casing belakang apa pun yang Anda pilih melalui Android Photo Picker akan dikirim ke Firebase AI Logic (`gemini-2.5-flash`) semata-mata untuk mengidentifikasi kemungkinan spesifikasi kaliber dan triage regulasi. Tidak ada pengambilan latar belakang berkelanjutan yang terjadi.

## 5. Penagihan Google Play
Langganan dalam aplikasi dan peningkatan seumur hidup (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) diproses secara aman melalui Penagihan Google Play. Northfield Software LTD tidak pernah mengumpulkan atau menyimpan nomor kartu pembayaran.

## 6. Penghapusan Data & Kontak
Anda dapat menghapus jam tangan atau sesi penanggalan langsung di dalam ChronoBeat, menghapus data aplikasi lokal di Pengaturan Android, atau meminta penghapusan catatan cloud opsional dengan mengirim email ke **maanindersinghsidhu@gmail.com**.
