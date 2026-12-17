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
Login/register demo, dashboard, tambah pemeriksaan, riwayat pengukuran, grafik sederhana,
jadwal imunisasi dengan filter status, profil anak, tambah anak, dan logout.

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
| `MainActivity.kt` | Navigasi utama, beranda, pertumbuhan, imunisasi, profil |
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

## Catatan data
Angka kebutuhan gizi dan porsi MBG (`ServiceStore.giziTargets`, `MBG_SHARE`), jadwal Posyandu,
dan menu adalah CONTOH. Verifikasi dengan AKG Kemenkes, pedoman Badan Gizi Nasional, dan
tenaga kesehatan sebelum dipakai sungguhan.
