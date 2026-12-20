package com.sehatkeluarga.app

/** Satu jenis imunisasi dalam jadwal. [graceDays] = toleransi sebelum dianggap terlewat. */
data class VaccineDef(val key: String, val name: String, val ageMonths: Int, val dose: String, val graceDays: Int = 30)

/** Imunisasi untuk satu anak: tanggal jatuh tempo dihitung dari tanggal lahir. */
data class VaccineItem(
    val def: VaccineDef,
    val due: Day,
    val givenOn: String?,
    val status: String,       // "Sudah" | "Belum" | "Terlewat"
    val daysToDue: Int        // negatif = sudah lewat jatuh tempo
) {
    val key get() = def.key
}

/**
 * Jadwal imunisasi dasar (program imunisasi rutin Kemenkes / rekomendasi IDAI).
 * CONTOH untuk prototipe: verifikasi dengan buku KIA dan tenaga kesehatan.
 */
object Immunization {
    val schedule = listOf(
        VaccineDef("hb0", "Hepatitis B (HB-0)", 0, "Saat lahir (< 24 jam)", graceDays = 7),
        VaccineDef("bcg", "BCG & Polio 1", 1, "Usia 1 bulan"),
        VaccineDef("dpt1", "DPT-HB-Hib 1, Polio 2 & PCV 1", 2, "Usia 2 bulan"),
        VaccineDef("dpt2", "DPT-HB-Hib 2 & Polio 3", 3, "Usia 3 bulan"),
        VaccineDef("dpt3", "DPT-HB-Hib 3, Polio 4, IPV 1 & PCV 2", 4, "Usia 4 bulan"),
        VaccineDef("mr1", "Campak-Rubela (MR) 1 & IPV 2", 9, "Usia 9 bulan"),
        VaccineDef("pcv3", "PCV 3 (booster)", 12, "Usia 12 bulan"),
        VaccineDef("dptb", "DPT-HB-Hib lanjutan", 18, "Usia 18 bulan"),
        VaccineDef("mr2", "Campak-Rubela (MR) 2", 18, "Usia 18 bulan")
    )

    fun givenKey(childId: String, vaccineKey: String) = "$childId|$vaccineKey"

    /** Membangun jadwal anak. [given] = peta "childId|key" -> tanggal pemberian. */
    fun build(child: Child, given: Map<String, String>, today: Day): List<VaccineItem> {
        val dob = Day.parse(child.dob) ?: return emptyList()
        return schedule.map { def ->
            val due = dob.plusMonths(def.ageMonths)
            val givenOn = given[givenKey(child.id, def.key)]
            val toDue = today.daysTo(due)
            val status = when {
                givenOn != null -> "Sudah"
                toDue + def.graceDays < 0 -> "Terlewat"
                else -> "Belum"
            }
            VaccineItem(def, due, givenOn, status, toDue)
        }
    }

    /** Teks jatuh tempo ramah baca. */
    fun dueText(v: VaccineItem): String = when {
        v.givenOn != null -> "Diberikan ${v.givenOn}"
        v.daysToDue > 1 -> "Jatuh tempo ${v.due.str()} (${v.daysToDue} hari lagi)"
        v.daysToDue == 1 -> "Jatuh tempo besok (${v.due.str()})"
        v.daysToDue == 0 -> "Jatuh tempo hari ini (${v.due.str()})"
        else -> "Jatuh tempo ${v.due.str()} (terlambat ${-v.daysToDue} hari)"
    }
}
