# SehatKeluarga — Android Studio

Aplikasi pemantauan tumbuh kembang anak dan imunisasi berbasis Android.
Dibuat dengan Kotlin + Jetpack Compose.

## Cara menjalankan
1. Ekstrak ZIP ini.
2. Buka Android Studio → Open → pilih folder `SehatKeluargaAndroid`.
3. Tunggu Gradle Sync selesai (internet diperlukan untuk mengunduh dependensi).
4. Jalankan pada emulator Android atau HP dengan USB debugging aktif.

## Akun demo
- Email/HP: bebas diisi
- Kata sandi: bebas diisi

Ini adalah prototipe fungsional dengan penyimpanan lokal di perangkat (SharedPreferences).
Belum terhubung ke server, database cloud, akun sungguhan, atau data resmi WHO/Kemenkes.
Data awal dan status imunisasi merupakan data contoh dan perlu diverifikasi tenaga kesehatan.

## Fitur
Login/register demo, dashboard, tambah pemeriksaan, riwayat pengukuran, jadwal imunisasi, profil anak, dan logout.

### Fitur inti (versi 3)
- **Multi-anak dengan profil lengkap**: nama, tanggal lahir, jenis kelamin, berat/panjang lahir. Pemeriksaan,
  imunisasi, dan kunjungan Posyandu tersimpan per anak; ganti anak lewat chip di Beranda atau halaman Profil.
- **Status gizi standar WHO**: z-score BB/U, PB-TB/U, dan BB/PB-TB dari tabel LMS resmi WHO 2006 (0–60 bulan),
  diklasifikasi mengikuti Permenkes No. 2 Tahun 2020. Grafik pertumbuhan menampilkan kurva median, ±2 SD, dan ±3 SD.
- **Jadwal imunisasi otomatis** dari tanggal lahir; status Belum/Sudah/Terlewat dihitung otomatis.
- **Pengingat sungguhan** (AlarmManager + notifikasi): imunisasi H-3/H-1/hari-H, kegiatan Posyandu, dan bulan vitamin A.
  Pusat notifikasi (ikon lonceng) memuat peringatan, daftar pengingat terjadwal, dan tombol uji notifikasi.

### Modul layanan (baru)
Tab **Layanan** berisi hub modul. Modul yang sudah ada:

- **Posyandu**: info posyandu & kader, jadwal kegiatan dengan penanda pengingat, pencatatan
  kunjungan (berat, tinggi, vitamin A, PMT) yang bisa disinkronkan ke grafik pertumbuhan,
  dan alur layanan 5 meja.
- **MBG (Makan Bergizi Gratis)**: menu mingguan (bisa ditambah), peringatan alergi, catatan makan
  harian (habis/sebagian/tidak, rating, keluhan keamanan pangan), dan perbandingan gizi menu
  terhadap kebutuhan per kelompok sasaran (balita, anak SD, ibu hamil, ibu menyusui).
- Slot **Ibu Hamil (KIA)** dan **Dashboard Kader** disiapkan sebagai "Segera hadir".

## Tampilan (versi 2 — desain modern)
- Tema baru `SehatTheme` (palet hijau zamrud, tipografi lebih tegas, sudut membulat besar).
- Header bergradien di setiap layar, tampil penuh hingga status bar (edge-to-edge).
- Kartu putih berbayang lembut, ikon dalam lencana berwarna, tag status berbentuk pil.
- Grafik pertumbuhan halus dengan area gradien yang kini memakai data pengukuran asli
  (berat/tinggi, filter 3 bulan / 6 bulan / 1 tahun).
- Cincin progres kelengkapan imunisasi, linimasa 5 meja Posyandu, kartu target gizi MBG.
- Navigasi bawah baru dengan indikator pil beranimasi, transisi antar halaman (fade).
- Dialog formulir seragam (`FormDialog`), kolom isian dengan ikon, tampilkan/sembunyikan sandi.

## Struktur kode
| File | Isi |
|---|---|
| `MainActivity.kt` | Aktivitas, status aplikasi, navigasi, layar login |
| `Screens.kt` | Beranda, pertumbuhan, imunisasi, profil, dialog pemeriksaan/anak |
| `Who.kt` | Perhitungan z-score WHO (LMS), klasifikasi status gizi, kurva |
| `Immunization.kt` | Jadwal imunisasi dasar dan status otomatis |
| `Reminders.kt` | Perencana pengingat, AlarmManager, notifikasi, receiver boot |
| `Notifications.kt` / `Alerts.kt` | Pusat notifikasi dan peringatan dini |
| `Repo.kt` / `Dates.kt` | Penyimpanan anak/pemeriksaan/imunisasi dan utilitas tanggal |
| `GrowthUi.kt` | Grafik kurva WHO, pemilih tanggal, baris indikator |
| `Services.kt` | Registri modul (`serviceModules`), hub layanan, komponen bersama |
| `Posyandu.kt` / `Mbg.kt` | Layar tiap modul |
| `Models.kt` | Data class modul |
| `Storage.kt` | `ServiceStore` (SharedPreferences). Ganti dengan Room/Retrofit saat ada server |
| `Theme.kt` | Warna, gradien, tipografi, `SehatTheme` |
| `Components.kt` | Komponen UI bersama: `GradientHeader`, `AppCard`, `IconBadge`, `SegmentedTabs`, `PillChip`, `GradientButton`, `GrowthChart`, `ProgressRing`, `FormDialog`, `Field`, dll. |

## Menambah modul baru
1. Tambah satu baris `ServiceModule(...)` di `serviceModules` (`Services.kt`).
2. Buat layar Compose dan data class/penyimpanannya.
3. Daftarkan id modul di `when (servicePage)` pada `MainActivity.kt`.

## Data standar WHO
`app/src/main/assets/who/*.csv` berisi tabel LMS resmi WHO Child Growth Standards (weight-for-age,
length/height-for-age, weight-for-length, weight-for-height; laki-laki `_b`, perempuan `_g`).
Sumber: https://www.who.int/tools/child-growth-standards/standards

## Menjalankan tes
`./gradlew :app:testDebugUnitTest` (z-score dicocokkan dengan nilai SD pada tabel WHO).

## Catatan data
Angka kebutuhan gizi dan porsi MBG (`ServiceStore.giziTargets`, `MBG_SHARE`), jadwal Posyandu,
dan menu adalah CONTOH. Verifikasi dengan AKG Kemenkes, pedoman Badan Gizi Nasional, dan
tenaga kesehatan sebelum dipakai sungguhan.

---

## 👥 Tim Pengembang & Kontributor
- **Jati Pamungkas** ([@jatipamungkas279-a11y](https://github.com/jatipamungkas279-a11y) — `jatipamungkas279@gmail.com`)
- **Fikri Saleh** ([@f1kr1s4l3h](https://github.com/f1kr1s4l3h))
- **Raihan Farabi** ([@24523246-design](https://github.com/24523246-design))
- **dikdappa** ([@dikdappa](https://github.com/dikdappa))

