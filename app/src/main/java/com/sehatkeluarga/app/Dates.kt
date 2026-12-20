package com.sehatkeluarga.app

import java.util.Calendar
import java.util.Locale

/**
 * Tanggal kalender sederhana (tanpa zona waktu) yang bisa dihitung, diurutkan, dan
 * ditampilkan dalam format "18 Jun 2025". Dipakai untuk usia anak, jadwal imunisasi, dan pengingat.
 */
data class Day(val y: Int, val m: Int, val d: Int) : Comparable<Day> {

    /** Jumlah hari sejak 1 Jan 1970 (algoritma civil-from-days). */
    fun epoch(): Long {
        val yy = if (m <= 2) y - 1 else y
        val era = Math.floorDiv(yy, 400)
        val yoe = yy - era * 400
        val mp = if (m > 2) m - 3 else m + 9
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era.toLong() * 146097 + doe - 719468
    }

    fun plusDays(n: Int): Day = fromEpoch(epoch() + n)

    fun plusMonths(n: Int): Day {
        val total = y * 12 + (m - 1) + n
        val ny = Math.floorDiv(total, 12)
        val nm = Math.floorMod(total, 12) + 1
        return Day(ny, nm, minOf(d, lengthOfMonth(ny, nm)))
    }

    /** Selisih hari dari tanggal ini ke [other] (positif bila [other] lebih baru). */
    fun daysTo(other: Day): Int = (other.epoch() - epoch()).toInt()

    /** Usia dalam bulan penuh pada tanggal [at]. */
    fun ageMonthsAt(at: Day): Int {
        var months = (at.y - y) * 12 + (at.m - m)
        if (at.d < d) months--
        return months.coerceAtLeast(0)
    }

    override fun compareTo(other: Day): Int = epoch().compareTo(other.epoch())

    fun str(): String = String.format(Locale.US, "%02d %s %d", d, MONTHS[m - 1], y)

    companion object {
        val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

        fun lengthOfMonth(y: Int, m: Int): Int = when (m) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            else -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
        }

        fun fromEpoch(days: Long): Day {
            val z = days + 719468
            val era = Math.floorDiv(z, 146097L)
            val doe = (z - era * 146097).toInt()
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = doy - (153 * mp + 2) / 5 + 1
            val m = if (mp < 10) mp + 3 else mp - 9
            val y = (yoe + era * 400).toInt() + if (m <= 2) 1 else 0
            return Day(y, m, d)
        }

        fun today(): Day {
            val c = Calendar.getInstance()
            return Day(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        }

        /** Membaca "18 Jun 2025" (nama bulan 3 huruf Indonesia). Mengembalikan null bila tidak valid. */
        fun parse(s: String?): Day? {
            val parts = s?.trim()?.split(Regex("\\s+")) ?: return null
            if (parts.size != 3) return null
            val d = parts[0].toIntOrNull() ?: return null
            val mi = MONTHS.indexOfFirst { it.equals(parts[1].take(3), ignoreCase = true) }
            val y = parts[2].toIntOrNull() ?: return null
            if (mi < 0 || y !in 1900..2200) return null
            val m = mi + 1
            if (d !in 1..lengthOfMonth(y, m)) return null
            return Day(y, m, d)
        }
    }
}

/** Teks usia, mis. "5 bulan", "3 tahun 7 bulan", atau "12 hari". */
fun ageLabel(dob: Day, at: Day): String {
    val months = dob.ageMonthsAt(at)
    return when {
        months < 1 -> "${dob.daysTo(at).coerceAtLeast(0)} hari"
        months < 24 -> "$months bulan"
        months % 12 == 0 -> "${months / 12} tahun"
        else -> "${months / 12} tahun ${months % 12} bulan"
    }
}

/** "08.00" atau "08:00" menjadi (jam, menit). */
fun parseTime(s: String): Pair<Int, Int>? {
    val p = s.trim().split('.', ':')
    val h = p.getOrNull(0)?.toIntOrNull() ?: return null
    val mnt = p.getOrNull(1)?.toIntOrNull() ?: 0
    if (h !in 0..23 || mnt !in 0..59) return null
    return h to mnt
}

/** Milidetik waktu setempat untuk tanggal [day] pukul [hour]:[minute]. */
fun Day.atMillis(hour: Int, minute: Int): Long =
    Calendar.getInstance().apply { set(y, m - 1, d, hour, minute, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
