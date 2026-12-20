package com.sehatkeluarga.app

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/**
 * Standar pertumbuhan anak WHO 2006 (usia 0–60 bulan), sama dengan acuan Permenkes No. 2 Tahun 2020.
 * Tabel LMS resmi WHO dibundel di folder `assets/who` (berkas .csv):
 *  - wfa  = berat menurut umur (BB/U), kunci = hari
 *  - lhfa = panjang/tinggi menurut umur (PB/U atau TB/U), kunci = hari
 *  - wfl  = berat menurut panjang (BB/PB), 45–110 cm, usia 0–23 bulan
 *  - wfh  = berat menurut tinggi (BB/TB), 65–120 cm, usia 24–60 bulan
 * Akhiran _b = laki-laki, _g = perempuan.
 */
data class Lms(val l: Double, val m: Double, val s: Double) {
    /** Nilai pengukuran pada simpangan baku [z] (mis. z = -2 untuk batas -2 SD). */
    fun valueAt(z: Double): Double =
        if (abs(l) < 1e-9) m * exp(s * z) else m * (1 + l * s * z).pow(1 / l)

    /** Z-score dari nilai [y]. [adjust] = koreksi WHO untuk |z| > 3 (berat badan). */
    fun zOf(y: Double, adjust: Boolean): Double {
        val z = if (abs(l) < 1e-9) ln(y / m) / s else ((y / m).pow(l) - 1) / (l * s)
        if (!adjust || abs(z) <= 3.0) return z
        return if (z > 3.0) {
            val sd3 = valueAt(3.0); val sd2 = valueAt(2.0)
            3.0 + (y - sd3) / (sd3 - sd2)
        } else {
            val sd3 = valueAt(-3.0); val sd2 = valueAt(-2.0)
            -3.0 + (y - sd3) / (sd2 - sd3)
        }
    }
}

class LmsTable(private val keys: DoubleArray, private val l: DoubleArray, private val m: DoubleArray, private val s: DoubleArray) {
    val min: Double get() = keys.first()
    val max: Double get() = keys.last()

    /** LMS pada [key] (interpolasi linear). Null bila di luar rentang tabel. */
    fun at(key: Double): Lms? {
        if (key < min - 1e-9 || key > max + 1e-9) return null
        var lo = 0; var hi = keys.lastIndex
        while (hi - lo > 1) { val mid = (lo + hi) / 2; if (keys[mid] <= key) lo = mid else hi = mid }
        if (keys.size == 1) return Lms(l[0], m[0], s[0])
        val span = keys[hi] - keys[lo]
        val t = if (span <= 0) 0.0 else ((key - keys[lo]) / span).coerceIn(0.0, 1.0)
        fun mix(a: DoubleArray) = a[lo] + (a[hi] - a[lo]) * t
        return Lms(mix(l), mix(m), mix(s))
    }

    companion object {
        fun parse(csv: String): LmsTable {
            val rows = csv.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.map { line -> line.split(',').map { it.toDouble() } }.toList()
            return LmsTable(
                DoubleArray(rows.size) { rows[it][0] }, DoubleArray(rows.size) { rows[it][1] },
                DoubleArray(rows.size) { rows[it][2] }, DoubleArray(rows.size) { rows[it][3] }
            )
        }
    }
}

object Who {
    /** Pembaca berkas tabel (nama berkas -> isi). Dipasang di MainActivity; di unit test membaca dari folder assets. */
    @Volatile var reader: (String) -> String = { error("Who.reader belum dipasang") }
    private val cache = HashMap<String, LmsTable>()

    @Synchronized
    fun table(indicator: String, sex: String): LmsTable {
        val name = "${indicator}_${if (sex == "L") "b" else "g"}"
        return cache.getOrPut(name) { LmsTable.parse(reader("$name.csv")) }
    }
}

enum class Level { GOOD, WARN, BAD, NA }

/** Hasil satu indikator (BB/U, TB/U, BB/TB). */
data class IndicatorResult(val code: String, val title: String, val z: Double?, val category: String, val level: Level)

data class GrowthStatus(
    val measure: Measure,
    val ageDays: Int,
    val bbu: IndicatorResult,
    val tbu: IndicatorResult,
    val bbtb: IndicatorResult
) {
    /** Indikator utama status gizi (Permenkes memakai BB/TB; bila tak tersedia gunakan BB/U). */
    val primary: IndicatorResult get() = if (bbtb.level != Level.NA) bbtb else bbu
    val all get() = listOf(bbu, tbu, bbtb)
    val worst: Level get() = when {
        all.any { it.level == Level.BAD } -> Level.BAD
        all.any { it.level == Level.WARN } -> Level.WARN
        all.any { it.level == Level.GOOD } -> Level.GOOD
        else -> Level.NA
    }
}

object Growth {
    const val MAX_DAYS = 1856           // 60 bulan, batas tabel WHO 0–5 tahun
    const val DAYS_PER_MONTH = 30.4375

    fun classifyBbu(z: Double): Pair<String, Level> = when {
        z < -3 -> "Berat badan sangat kurang" to Level.BAD
        z < -2 -> "Berat badan kurang" to Level.WARN
        z <= 1 -> "Berat badan normal" to Level.GOOD
        else -> "Risiko berat badan lebih" to Level.WARN
    }

    fun classifyTbu(z: Double): Pair<String, Level> = when {
        z < -3 -> "Sangat pendek (stunting berat)" to Level.BAD
        z < -2 -> "Pendek (stunting)" to Level.WARN
        z <= 3 -> "Tinggi badan normal" to Level.GOOD
        else -> "Tinggi di atas normal" to Level.GOOD
    }

    fun classifyBbtb(z: Double): Pair<String, Level> = when {
        z < -3 -> "Gizi buruk" to Level.BAD
        z < -2 -> "Gizi kurang" to Level.WARN
        z <= 1 -> "Gizi baik" to Level.GOOD
        z <= 2 -> "Berisiko gizi lebih" to Level.WARN
        z <= 3 -> "Gizi lebih" to Level.WARN
        else -> "Obesitas" to Level.BAD
    }

    private fun na(code: String, title: String, why: String) = IndicatorResult(code, title, null, why, Level.NA)

    private fun build(code: String, title: String, z: Double, classify: (Double) -> Pair<String, Level>, plausible: ClosedFloatingPointRange<Double>): IndicatorResult {
        if (z !in plausible) return IndicatorResult(code, title, z, "Nilai tidak wajar, periksa kembali input", Level.NA)
        val (cat, lvl) = classify(z)
        return IndicatorResult(code, title, z, cat, lvl)
    }

    fun zWfa(sex: String, ageDays: Int, kg: Double): Double? =
        Who.table("wfa", sex).at(ageDays.toDouble())?.zOf(kg, adjust = true)

    fun zLhfa(sex: String, ageDays: Int, cm: Double): Double? =
        Who.table("lhfa", sex).at(ageDays.toDouble())?.zOf(cm, adjust = false)

    /** BB/PB untuk usia < 24 bulan, BB/TB untuk usia ≥ 24 bulan. */
    fun zWfl(sex: String, ageDays: Int, cm: Double, kg: Double): Double? {
        val table = if (ageDays < 731) Who.table("wfl", sex) else Who.table("wfh", sex)
        return table.at(cm)?.zOf(kg, adjust = true)
    }

    /** Menilai satu pengukuran. Null bila tanggal lahir/pengukuran tidak valid atau berat/tinggi kosong. */
    fun assess(child: Child, m: Measure): GrowthStatus? {
        val dob = Day.parse(child.dob) ?: return null
        val at = Day.parse(m.date) ?: return null
        val ageDays = dob.daysTo(at)
        val kg = m.weight.toNum()?.toDouble()
        val cm = m.height.toNum()?.toDouble()
        val bbuT = "Berat menurut umur (BB/U)"
        val tbuT = if (ageDays < 731) "Panjang menurut umur (PB/U)" else "Tinggi menurut umur (TB/U)"
        val bbtbT = if (ageDays < 731) "Berat menurut panjang (BB/PB)" else "Berat menurut tinggi (BB/TB)"
        if (ageDays < 0) {
            val r = { c: String, t: String -> na(c, t, "Tanggal pengukuran sebelum tanggal lahir") }
            return GrowthStatus(m, ageDays, r("BB/U", bbuT), r("TB/U", tbuT), r("BB/TB", bbtbT))
        }
        if (ageDays > Growth.MAX_DAYS) {
            val r = { c: String, t: String -> na(c, t, "Di luar rentang standar WHO (0–60 bulan)") }
            return GrowthStatus(m, ageDays, r("BB/U", bbuT), r("TB/U", tbuT), r("BB/TB", bbtbT))
        }
        val sex = child.gender
        val bbu = if (kg == null) na("BB/U", bbuT, "Berat belum diisi")
        else zWfa(sex, ageDays, kg)?.let { build("BB/U", bbuT, it, ::classifyBbu, -6.0..5.0) } ?: na("BB/U", bbuT, "Di luar rentang tabel")
        val tbu = if (cm == null) na("TB/U", tbuT, "Tinggi belum diisi")
        else zLhfa(sex, ageDays, cm)?.let { build("TB/U", tbuT, it, ::classifyTbu, -6.0..6.0) } ?: na("TB/U", tbuT, "Di luar rentang tabel")
        val bbtb = if (kg == null || cm == null) na("BB/TB", bbtbT, "Berat/tinggi belum diisi")
        else zWfl(sex, ageDays, cm, kg)?.let { build("BB/TB", bbtbT, it, ::classifyBbtb, -5.0..5.0) }
            ?: na("BB/TB", bbtbT, "Tinggi di luar rentang tabel (${if (ageDays < 731) "45–110" else "65–120"} cm)")
        return GrowthStatus(m, ageDays, bbu, tbu, bbtb)
    }

    /** Titik kurva WHO (usia dalam bulan, nilai) untuk simpangan baku [z], dari [fromMonth] sampai [toMonth]. */
    fun curve(indicator: String, sex: String, z: Double, fromMonth: Float, toMonth: Float, stepMonth: Float = 0.5f): List<Pair<Float, Float>> {
        val table = Who.table(indicator, sex)
        val out = ArrayList<Pair<Float, Float>>()
        var mo = fromMonth.coerceAtLeast(0f)
        val end = toMonth.coerceAtMost(MAX_DAYS / DAYS_PER_MONTH.toFloat())
        while (mo <= end + 1e-4f) {
            table.at(mo * DAYS_PER_MONTH)?.let { out += mo to it.valueAt(z).toFloat() }
            mo += stepMonth
        }
        return out
    }
}
