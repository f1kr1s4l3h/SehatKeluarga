package com.sehatkeluarga.app

data class AlertItem(val childName: String, val title: String, val detail: String, val level: Level)

/** Peringatan yang perlu ditindaklanjuti orang tua: imunisasi terlewat, status gizi tidak normal, pengukuran sudah lama. */
object Alerts {
    const val STALE_DAYS = 60

    fun build(children: List<Child>, measures: List<Measure>, given: Map<String, String>, today: Day): List<AlertItem> {
        val out = ArrayList<AlertItem>()
        children.forEach { c ->
            Immunization.build(c, given, today).filter { it.status == "Terlewat" }.forEach {
                out += AlertItem(c.name, "Imunisasi terlewat: ${it.def.name}", Immunization.dueText(it) + ". Segera hubungi Posyandu/Puskesmas.", Level.BAD)
            }
            val mine = measures.filter { it.childId == c.id }.newestFirst()
            val latest = mine.firstOrNull()
            if (latest == null) {
                out += AlertItem(c.name, "Belum ada data pengukuran", "Catat berat dan tinggi badan untuk memantau status gizi.", Level.WARN)
            } else {
                Growth.assess(c, latest)?.let { st ->
                    st.all.filter { it.level == Level.BAD || it.level == Level.WARN }.forEach {
                        out += AlertItem(c.name, "${it.code}: ${it.category}", "Pengukuran ${latest.date}. Konsultasikan ke kader/Puskesmas.", it.level)
                    }
                }
                val last = Day.parse(latest.date)
                if (last != null && last.daysTo(today) > STALE_DAYS) {
                    out += AlertItem(c.name, "Pengukuran sudah ${last.daysTo(today)} hari lalu", "Timbang dan ukur lagi di Posyandu setiap bulan.", Level.WARN)
                }
            }
        }
        return out.sortedBy { if (it.level == Level.BAD) 0 else 1 }
    }
}
