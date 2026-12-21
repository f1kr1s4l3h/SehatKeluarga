package com.sehatkeluarga.app

import androidx.compose.ui.graphics.Color
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

// ==================================================================
// Peran pengguna & sesi
// ==================================================================

/**
 * Peran akun yang dapat dipilih saat masuk.
 * - [PARENT]   : orang tua/wali, hanya melihat anaknya sendiri.
 * - [POSYANDU] : kader/petugas Posyandu, mencatat hasil pemeriksaan semua sasaran.
 * - [BGN]      : Badan Gizi Nasional, mengelola MBG dan menyusun rencana gizi anak.
 */
enum class UserRole(val id: String, val label: String, val short: String, val desc: String) {
    PARENT("ortu", "Orang Tua", "Orang Tua", "Pantau tumbuh kembang & imunisasi anak"),
    POSYANDU("posyandu", "Pihak Posyandu", "Posyandu", "Catat hasil pemeriksaan anak saat posyandu"),
    BGN("bgn", "Badan Gizi Nasional", "BGN", "Kelola MBG & sesuaikan gizi tiap anak");

    companion object {
        fun from(id: String?): UserRole = values().firstOrNull { it.id == id } ?: PARENT
    }
}

/** Sesi login yang sedang aktif. */
data class Session(val loggedIn: Boolean, val role: UserRole, val name: String)

// ==================================================================
// Data anak
// ==================================================================

/** Satu anak (sasaran). Satu akun orang tua bisa punya lebih dari satu anak. */
data class Child(
    val id: String,
    val name: String,
    val birthDate: String,      // contoh: "12 Mei 2023"
    val gender: String,         // "Perempuan" / "Laki-laki"
    val parent: String,         // nama orang tua / wali
    val posyandu: String = "",  // posyandu tempat anak terdaftar
    val note: String = ""
)

/** Hasil pengukuran/pemeriksaan anak. [source] menandai siapa yang mencatat. */
data class Measure(
    val date: String,
    val weight: String,
    val height: String,
    val head: String,
    val note: String,
    val source: String = SRC_PARENT
) {
    companion object {
        const val SRC_PARENT = "Orang tua"
        const val SRC_POSYANDU = "Posyandu"
        const val SRC_BGN = "Badan Gizi Nasional"
    }
}

/** Jadwal & status imunisasi. */
data class Vaccine(val name: String, val dose: String, val date: String, val status: String)

/**
 * Rencana gizi yang disusun Badan Gizi Nasional untuk seorang anak.
 * Dipakai orang tua sebagai panduan pola makan & pola hidup di rumah.
 */
data class NutritionPlan(
    val date: String,
    val officer: String,
    val status: String,      // lihat [giziStatusOptions]
    val kcal: Int,
    val protein: Int,
    val mealPattern: String, // pola makan yang disiapkan orang tua
    val lifePattern: String, // pola hidup (aktivitas, tidur, kebersihan)
    val avoid: String,       // pantangan / pembatasan
    val note: String
)

/** Pilihan status gizi yang dipakai petugas (CONTOH, mengacu istilah umum Posyandu). */
val giziStatusOptions = listOf("Gizi baik", "Gizi kurang", "Berisiko stunting", "Gizi lebih")

// ==================================================================
// Data modul layanan
// ==================================================================

/** Kunjungan ke Posyandu (penimbangan bulanan, vitamin A, PMT). */
data class PosyanduVisit(
    val date: String, val weight: String, val height: String, val head: String,
    val vitA: Boolean, val pmt: Boolean, val note: String
)

/** Kegiatan terjadwal Posyandu. */
data class PosyanduEvent(
    val title: String, val date: String, val time: String, val place: String, val remind: Boolean
)

/** Menu harian program Makan Bergizi Gratis (MBG). */
data class MbgMenu(val day: String, val items: String, val kcal: Int, val protein: Int)

/** Catatan penerima manfaat setelah makan MBG. */
data class MbgLog(
    val date: String, val menu: String, val eaten: String, val rating: Int, val complaint: String
)

/** Kebutuhan gizi harian per kelompok sasaran (CONTOH, verifikasi dengan AKG/ahli gizi). */
data class GiziTarget(val label: String, val kcal: Int, val protein: Int)

/** Info Posyandu (CONTOH; nantinya diambil dari server Puskesmas). */
data class PosyanduInfo(val name: String, val area: String, val kader: String, val phone: String)

// ==================================================================
// Utilitas tanggal (format Indonesia: "12 Mei 2023")
// ==================================================================

internal val ID_MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
private val EN_MONTHS = arrayOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

internal fun calToId(c: Calendar): String = String.format(
    Locale.US, "%02d %s %d",
    c.get(Calendar.DAY_OF_MONTH), ID_MONTHS[c.get(Calendar.MONTH)], c.get(Calendar.YEAR)
)

/** Tanggal hari ini dalam format aplikasi. */
internal fun todayId(): String = calToId(Calendar.getInstance())

private fun monthIndex(token: String): Int? {
    token.toIntOrNull()?.let { return if (it in 1..12) it - 1 else null }
    val k = token.lowercase(Locale.ROOT).take(3)
    val i = ID_MONTHS.indexOfFirst { it.lowercase(Locale.ROOT) == k }
    if (i >= 0) return i
    val j = EN_MONTHS.indexOf(k)
    return if (j >= 0) j else null
}

/** Menerima "12 Mei 2023", "12/05/2023", atau "2023-05-12". */
internal fun parseIdDate(s: String): Calendar? {
    val parts = s.trim().replace(".", "").split(Regex("[\\s/\\-]+")).filter { it.isNotBlank() }
    if (parts.size < 3) return null
    return try {
        val cal = Calendar.getInstance()
        cal.clear()
        val first = parts[0].toIntOrNull()
        if (first != null && first > 1900) {
            val m = monthIndex(parts[1]) ?: return null
            cal.set(first, m, parts[2].toIntOrNull() ?: return null)
        } else {
            val day = first ?: return null
            val m = monthIndex(parts[1]) ?: return null
            val year = parts[2].toIntOrNull() ?: return null
            cal.set(if (year < 100) 2000 + year else year, m, day)
        }
        cal
    } catch (_: Exception) {
        null
    }
}

/** Rapikan apa pun yang diketik pengguna menjadi format aplikasi. */
internal fun normalizeIdDate(s: String): String = parseIdDate(s)?.let { calToId(it) } ?: s.trim()

/** Untuk DatePicker Material3 (memakai tengah malam UTC). */
internal fun idDateToMillis(s: String): Long? {
    val c = parseIdDate(s) ?: return null
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    u.clear()
    u.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
    return u.timeInMillis
}

internal fun millisToIdDate(ms: Long): String {
    val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    c.timeInMillis = ms
    return calToId(c)
}

/** Usia dalam bulan penuh, atau null bila tanggal lahir tidak terbaca. */
internal fun ageMonths(birth: String): Int? {
    val b = parseIdDate(birth) ?: return null
    val now = Calendar.getInstance()
    var m = (now.get(Calendar.YEAR) - b.get(Calendar.YEAR)) * 12 + (now.get(Calendar.MONTH) - b.get(Calendar.MONTH))
    if (now.get(Calendar.DAY_OF_MONTH) < b.get(Calendar.DAY_OF_MONTH)) m--
    return m.coerceAtLeast(0)
}

/** Usia panjang, mis. "2 tahun 1 bulan". */
internal fun ageText(birth: String): String {
    val m = ageMonths(birth) ?: return "-"
    val y = m / 12
    val mm = m % 12
    return when {
        y == 0 -> "$mm bulan"
        mm == 0 -> "$y tahun"
        else -> "$y tahun $mm bulan"
    }
}

/** Usia ringkas untuk kartu statistik, mis. "25 bln". */
internal fun ageShort(birth: String): String = ageMonths(birth)?.let { "$it bln" } ?: "-"

/** Kelompok sasaran MBG yang paling cocok dengan usia anak (indeks [ServiceStore.giziTargets]). */
internal fun targetIndexForAge(birth: String): Int {
    val m = ageMonths(birth) ?: return 0
    return when {
        m < 48 -> 0      // balita 1–3 tahun
        m < 84 -> 1      // balita 4–6 tahun
        m < 120 -> 2     // SD kelas 1–3
        else -> 3        // SD kelas 4–6
    }
}

// ==================================================================
// Evaluasi tumbuh kembang (TB & BB ideal WHO / Kemenkes RI)
// ==================================================================

internal data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

enum class MetricStatus { IDEAL, TOO_LOW, TOO_HIGH }

data class GrowthEvaluation(
    val weightStatus: MetricStatus,
    val heightStatus: MetricStatus,
    val minWeight: Float,
    val maxWeight: Float,
    val minHeight: Float,
    val maxHeight: Float,
    val isIdeal: Boolean,
    val statusTag: String,
    val tagColor: Color,
    val sliderPosition: Float, // 0.15f (Kurang), 0.50f (Baik), 0.85f (Lebih)
    val warningTitle: String?,
    val warningMessage: String?
)

/**
 * Menghitung rentang ideal & evaluasi berat badan (BB) & tinggi badan (TB)
 * anak sesuai panduan WHO / Standar Antropometri Kemenkes RI berdasarkan usia.
 */
fun evaluateGrowth(birthDate: String, weightKg: Float?, heightCm: Float?): GrowthEvaluation {
    val months = ageMonths(birthDate) ?: 24

    val (minW, maxW, minH, maxH) = when {
        months <= 3 -> Quadruple(3.2f, 7.5f, 50f, 65f)
        months <= 6 -> Quadruple(5.5f, 9.2f, 60f, 71f)
        months <= 9 -> Quadruple(6.7f, 10.8f, 65f, 76f)
        months <= 12 -> Quadruple(7.4f, 11.8f, 69f, 80f)
        months <= 18 -> Quadruple(8.2f, 13.0f, 74f, 86f)
        months <= 24 -> Quadruple(9.0f, 14.5f, 80f, 92f)
        months <= 36 -> Quadruple(10.5f, 16.5f, 85f, 99f)
        months <= 48 -> Quadruple(12.0f, 18.5f, 91f, 106f)
        months <= 60 -> Quadruple(13.5f, 21.0f, 97f, 114f)
        months <= 72 -> Quadruple(15.0f, 24.0f, 103f, 121f)
        else -> Quadruple(17.0f, 32.0f, 110f, 140f)
    }

    val wStatus = when {
        weightKg == null -> MetricStatus.IDEAL
        weightKg < minW -> MetricStatus.TOO_LOW
        weightKg > maxW -> MetricStatus.TOO_HIGH
        else -> MetricStatus.IDEAL
    }

    val hStatus = when {
        heightCm == null -> MetricStatus.IDEAL
        heightCm < minH -> MetricStatus.TOO_LOW
        heightCm > maxH -> MetricStatus.TOO_HIGH
        else -> MetricStatus.IDEAL
    }

    val isIdeal = wStatus == MetricStatus.IDEAL && hStatus == MetricStatus.IDEAL
    val ageLabel = ageText(birthDate)

    val statusTag: String
    val tagColor: Color
    val sliderPos: Float
    val warningTitle: String?
    val warningMsg: String?

    if (isIdeal) {
        statusTag = "Sesuai usia"
        tagColor = Green
        sliderPos = 0.5f
        warningTitle = null
        warningMsg = null
    } else {
        val warnings = mutableListOf<String>()

        fun fmt(num: Float): String = String.format(Locale.US, "%.1f", num).replace('.', ',')

        if (wStatus == MetricStatus.TOO_HIGH) {
            val valStr = weightKg?.let { fmt(it) } ?: "-"
            warnings.add("Berat badan ($valStr kg) di atas rentang ideal (${fmt(minW)} - ${fmt(maxW)} kg) untuk usia $ageLabel.")
        } else if (wStatus == MetricStatus.TOO_LOW) {
            val valStr = weightKg?.let { fmt(it) } ?: "-"
            warnings.add("Berat badan ($valStr kg) di bawah rentang ideal (${fmt(minW)} - ${fmt(maxW)} kg) untuk usia $ageLabel.")
        }

        if (hStatus == MetricStatus.TOO_LOW) {
            val valStr = heightCm?.let { fmt(it) } ?: "-"
            warnings.add("Tinggi badan ($valStr cm) di bawah rentang ideal (${fmt(minH)} - ${fmt(maxH)} cm) untuk usia $ageLabel (risiko stunting).")
        } else if (hStatus == MetricStatus.TOO_HIGH) {
            val valStr = heightCm?.let { fmt(it) } ?: "-"
            warnings.add("Tinggi badan ($valStr cm) di atas rata-rata (${fmt(minH)} - ${fmt(maxH)} cm) untuk usia $ageLabel.")
        }

        when {
            wStatus == MetricStatus.TOO_HIGH -> {
                statusTag = "Risiko Gizi Lebih"
                tagColor = Coral
                sliderPos = 0.85f
            }
            wStatus == MetricStatus.TOO_LOW -> {
                statusTag = "Risiko Gizi Kurang"
                tagColor = Orange
                sliderPos = 0.15f
            }
            hStatus == MetricStatus.TOO_LOW -> {
                statusTag = "Berisiko Stunting"
                tagColor = Orange
                sliderPos = 0.15f
            }
            else -> {
                statusTag = "Tinggi Di Atas Rata-rata"
                tagColor = Sky
                sliderPos = 0.85f
            }
        }

        warningTitle = "Peringatan Tumbuh Kembang"
        warningMsg = warnings.joinToString(" ") + " Disarankan untuk berkonsultasi dengan kader Posyandu atau dokter spesialis anak."
    }

    return GrowthEvaluation(
        weightStatus = wStatus,
        heightStatus = hStatus,
        minWeight = minW,
        maxWeight = maxW,
        minHeight = minH,
        maxHeight = maxH,
        isIdeal = isIdeal,
        statusTag = statusTag,
        tagColor = tagColor,
        sliderPosition = sliderPos,
        warningTitle = warningTitle,
        warningMessage = warningMsg
    )
}
