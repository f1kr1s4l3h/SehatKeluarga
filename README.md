# SehatKeluarga — Android Studio

Aplikasi pemantauan tumbuh kembang anak, imunisasi, dan gizi berbasis Android.
Dibuat dengan Kotlin + Jetpack Compose.

## Cara menjalankan
1. Ekstrak ZIP ini.
2. Buka Android Studio → Open → pilih folder `SehatKeluargaAndroid`.
3. Tunggu Gradle Sync selesai (internet diperlukan untuk mengunduh dependensi).
4. Jalankan pada emulator Android atau HP dengan USB debugging aktif.

## Akun demo (versi 3)
Pada halaman masuk, pilih dulu **peran** lalu isi kolom apa saja:

| Peran | Nama bawaan | Kebutuhan tambahan |
|---|---|---|
| Orang Tua | Ibu Anisa | — |
| Pihak Posyandu | Bu Sri (Kader Posyandu) | kode petugas (bebas diisi) |
| Badan Gizi Nasional | Petugas Badan Gizi Nasional | kode petugas (bebas diisi) |

Biarkan kolom nama kosong untuk memakai nama bawaan. Akun orang tua bawaan
("Ibu Anisa") sudah memiliki satu anak contoh, sedangkan akun petugas melihat
seluruh anak yang terdaftar.

> Prototipe fungsional dengan penyimpanan lokal (SharedPreferences). Belum terhubung
> ke server, database cloud, akun sungguhan, atau data resmi WHO/Kemenkes/BGN.
> Seluruh data contoh perlu diverifikasi tenaga kesehatan dan ahli gizi.

---

## Yang baru di versi 3

### 1. Login tiga peran
Satu aplikasi, tiga tampilan berbeda. Peran dipilih di halaman masuk dan tersimpan
di sesi. Peran petugas meminta "kode petugas" sebagai simulasi akun dinas, dan
pendaftaran akun baru hanya tersedia untuk orang tua.

### 2. Tambah Anak yang lengkap
Formulir tambah anak kini mengisi **nama, tanggal lahir (kalender), jenis kelamin,
berat badan, tinggi badan, dan lingkar kepala**. Pengukuran awal otomatis tersimpan
sebagai catatan pemeriksaan pertama, dan usia anak dihitung otomatis dari tanggal
lahir (tidak lagi teks statis). Satu akun orang tua bisa memiliki banyak anak dan
berpindah anak lewat pemilih di Beranda/Profil.

### 3. Posyandu sebagai admin
Dashboard sendiri dengan navigasi Beranda / Sasaran / Kegiatan / Profil:
- rekap sasaran, jumlah pemeriksaan bulan ini, dan daftar anak yang perlu perhatian;
- daftar anak dengan pencarian dan filter, serta pendaftaran sasaran baru;
- rincian anak: profil, catat hasil pemeriksaan (berat, tinggi, lingkar kepala,
  vitamin A, PMT, catatan), ubah status imunisasi, dan grafik pertumbuhan;
- pengelolaan jadwal kegiatan yang langsung tampil di halaman Posyandu orang tua.

Setiap catatan menyimpan sumbernya (Orang tua / Posyandu / Badan Gizi Nasional),
sehingga orang tua tahu data mana yang berasal dari petugas.

### 4. Badan Gizi Nasional sebagai admin
Memiliki seluruh kemampuan Posyandu (mendata anak & mencatat pemeriksaan), **plus
kewenangan khusus menyesuaikan gizi tiap anak**:
- tab **Gizi** pada rincian anak menampilkan estimasi kebutuhan energi & protein
  harian dari berat badan dan usia terakhir (alat bantu isian, bukan ketetapan medis);
- formulir **Rencana Gizi**: status gizi, target energi/protein per hari,
  **pola makan yang disiapkan orang tua**, **pola hidup**, pantangan, dan catatan;
- pengelolaan menu MBG mingguan dan sebaran status gizi seluruh penerima.

Rencana gizi langsung muncul di akun orang tua: pada kartu status gizi Beranda,
baris "Rencana gizi" di Profil, dan tab **Rencana** di layar MBG — lengkap dengan
perhitungan porsi yang perlu disiapkan di rumah (MBG menanggung ±30% kebutuhan harian).

---

## Fitur per peran

**Orang tua** — beranda ringkasan, grafik pertumbuhan (berat/tinggi, filter 3/6/12
bulan), jadwal imunisasi dengan filter status, profil anak + ganti anak, tambah anak,
tambah pemeriksaan, layanan Posyandu (jadwal, catat kunjungan, alur 5 meja) dan MBG
(rencana gizi, menu + peringatan alergi, catatan makan harian, pemenuhan gizi).

**Posyandu** — rekap sasaran, pencarian & filter anak, pendaftaran anak, pencatatan
pemeriksaan, pembaruan imunisasi, jadwal kegiatan.

**Badan Gizi Nasional** — semua di atas untuk penerima MBG, penyusunan rencana gizi
per anak, pengelolaan menu MBG, sebaran status gizi.

## Tampilan
- Tema `SehatTheme` (palet hijau zamrud, sudut membulat besar, tipografi tegas).
- Header bergradien edge-to-edge, kartu putih berbayang lembut, tag status pil.
- Grafik pertumbuhan halus dengan area gradien dari data pengukuran asli.
- Cincin progres imunisasi, linimasa 5 meja, kartu rencana gizi.
- Navigasi bawah beranimasi (berbeda isi untuk tiap peran), transisi antar halaman.
- Dialog formulir seragam (`FormDialog`) yang kini dapat digulir, kolom tanggal
  dengan kalender Material 3 (`DateField`), dan pesan validasi di dalam dialog.

## Struktur kode
| File | Isi |
|---|---|
| `MainActivity.kt` | Pemilihan tampilan per peran + seluruh layar orang tua |
| `Auth.kt` | Layar masuk/daftar dengan pemilihan peran |
| `Admin.kt` | Bagian bersama petugas: daftar anak, rincian anak, dialog anak/pemeriksaan/rencana gizi, profil petugas |
| `AdminPosyandu.kt` | Dashboard & kegiatan Posyandu |
| `AdminBgn.kt` | Dashboard Badan Gizi Nasional & pengelolaan menu MBG |
| `Services.kt` | Registri modul (`serviceModules`), hub layanan, header modul |
| `Posyandu.kt` / `Mbg.kt` | Layar modul untuk orang tua |
| `Models.kt` | `UserRole`, `Session`, `Child`, `Measure`, `Vaccine`, `NutritionPlan`, dll. + utilitas tanggal & usia |
| `Storage.kt` | `ServiceStore` (SharedPreferences). Ganti dengan Room/Retrofit saat ada server |
| `Theme.kt` | Warna, gradien, tipografi, `SehatTheme` |
| `Components.kt` | Komponen bersama: `GradientHeader`, `AppCard`, `IconBadge`, `SegmentedTabs`, `PillChip`, `GradientButton`, `GrowthChart`, `ProgressRing`, `FormDialog`, `Field`, `DateField`, `ChildAvatar`, `EmptyState`, `KeyValue`, `HighlightBox`, `AppBottomBar` |

### Penyimpanan
Data per anak disimpan dengan kunci berakhiran id anak:
`children`, `measures_<id>`, `vaccines_<id>`, `plan_<id>`, `pos_visits_<id>`,
`mbg_logs_<id>`; sedangkan `pos_events`, `mbg_menus`, dan `mbg_allergy` bersifat global.

## Menambah modul layanan baru
1. Tambah satu baris `ServiceModule(...)` di `serviceModules` (`Services.kt`).
2. Buat layar Compose dan penyimpanannya di `ServiceStore`.
3. Daftarkan id modul di `when (servicePage)` pada `MainActivity.kt`.

## Catatan data & etika
- Angka kebutuhan gizi, estimasi energi/protein per kilogram berat badan, porsi MBG
  (`MBG_SHARE`), jadwal Posyandu, dan menu adalah **CONTOH**. Verifikasi dengan AKG
  Kemenkes, pedoman Badan Gizi Nasional, dan tenaga kesehatan sebelum dipakai nyata.
- Status gizi ditetapkan manual oleh petugas; aplikasi tidak melakukan diagnosis.
- Pada implementasi nyata diperlukan server, autentikasi resmi, audit log, serta
  persetujuan orang tua sebelum petugas mencatat atau melihat data anak.

---

## 👥 Tim Pengembang & Kontributor

| Nama | GitHub | Email |
|---|---|---|
| **Jati Pamungkas** | [@jatipamungkas279-a11y](https://github.com/jatipamungkas279-a11y) | `jatipamungkas279@gmail.com` |
| **Fikri Saleh** | [@f1kr1s4l3h](https://github.com/f1kr1s4l3h) | — |
| **Raihan Farabi** | [@24523246-design](https://github.com/24523246-design) | — |
| **dikdappa** | [@dikdappa](https://github.com/dikdappa) | — |





