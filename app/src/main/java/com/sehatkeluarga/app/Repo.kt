package com.sehatkeluarga.app

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Profil anak. [dob] berformat "12 Mei 2023"; [gender] "L" (laki-laki) atau "P" (perempuan). */
data class Child(
    val id: String,
    val name: String,
    val birthDate: String = "12 Mei 2023",
    val gender: String = "Perempuan",
    val parent: String = "",
    val posyandu: String = "",
    val note: String = "",
    val birthWeight: String = "",
    val birthLength: String = ""
) {
    val dob: String get() = birthDate
    val genderLabel get() = if (gender == "L" || gender.startsWith("L", true)) "Laki-laki" else "Perempuan"
}

/** Hasil pemeriksaan. [childId] mengikat data ke satu anak. */
data class Measure(
    val date: String,
    val weight: String,
    val height: String,
    val head: String,
    val note: String,
    val childId: String = "",
    val source: String = SRC_PARENT
) {
    companion object {
        const val SRC_PARENT = "Orang tua"
        const val SRC_POSYANDU = "Posyandu"
        const val SRC_BGN = "Badan Gizi Nasional"
    }
}

/** Urutan terbaru dulu berdasarkan tanggal sebenarnya (bukan urutan input). */
fun List<Measure>.newestFirst(): List<Measure> = sortedByDescending { Day.parse(it.date)?.epoch() ?: Long.MIN_VALUE }

/**
 * Penyimpanan data utama (anak, pemeriksaan, imunisasi). SharedPreferences untuk prototipe;
 * ganti dengan Room/Retrofit nanti tanpa mengubah layar.
 */
class AppRepo(private val prefs: SharedPreferences) {

    // ---------- Anak ----------
    fun loadChildren(): List<Child> {
        prefs.getString("children", null)?.let { raw ->
            try {
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    Child(o.getString("id"), o.optString("name"), o.optString("dob"), o.optString("gender", "P"),
                        o.optString("bw"), o.optString("bl"))
                }
                if (list.isNotEmpty()) return list
            } catch (_: Exception) { }
        }
        // Migrasi dari versi lama yang hanya menyimpan satu nama anak.
        val seed = Child("c1", prefs.getString("child", "Naya Putri") ?: "Naya Putri", "12 Mei 2023", "P", "3,2", "49,0")
        saveChildren(listOf(seed))
        return listOf(seed)
    }

    fun saveChildren(list: List<Child>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("dob", it.dob).put("gender", it.gender)
                .put("bw", it.birthWeight).put("bl", it.birthLength))
        }
        prefs.edit().putString("children", arr.toString()).apply()
    }

    fun activeChildId(children: List<Child>): String {
        val id = prefs.getString("active_child", null)
        return if (children.any { it.id == id }) id!! else children.first().id
    }

    fun setActiveChild(id: String) { prefs.edit().putString("active_child", id).apply() }

    fun newChildId(): String = "c" + System.currentTimeMillis().toString(36)

    // ---------- Pemeriksaan ----------
    fun loadMeasures(firstChildId: String): List<Measure> {
        val raw = prefs.getString("measures_v2", null)
        if (raw != null) return parseMeasures(raw, firstChildId)
        // Migrasi data lama ("measures") ke anak pertama; bila belum ada, pakai data contoh.
        val old = prefs.getString("measures", null)
        val list = if (old != null) parseMeasures(old, firstChildId) else seedMeasures(firstChildId)
        saveMeasures(list)
        return list
    }

    private fun parseMeasures(raw: String, defaultChild: String): List<Measure> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Measure(o.optString("date"), o.optString("weight"), o.optString("height"), o.optString("head"),
                o.optString("note"), o.optString("childId").ifBlank { defaultChild })
        }
    } catch (_: Exception) { emptyList() }

    fun saveMeasures(list: List<Measure>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("date", it.date).put("weight", it.weight).put("height", it.height)
                .put("head", it.head).put("note", it.note).put("childId", it.childId))
        }
        prefs.edit().putString("measures_v2", arr.toString()).apply()
    }

    /** Data contoh Naya (lahir 12 Mei 2023): tumbuh normal mengikuti kurva WHO. */
    private fun seedMeasures(id: String) = listOf(
        Measure("12 Nov 2026", "14,9", "98,6", "49,0", "Anak aktif, nafsu makan baik.", id),
        Measure("12 Mei 2026", "13,7", "94,5", "48,6", "", id),
        Measure("12 Nov 2025", "12,5", "90,5", "48,1", "", id),
        Measure("12 Mei 2025", "11,3", "85,6", "47,6", "", id),
        Measure("12 Nov 2024", "10,0", "79,6", "46,9", "", id),
        Measure("12 Mei 2024", "8,8", "72,8", "45,8", "", id)
    )

    // ---------- Imunisasi (hanya mencatat yang sudah diberikan) ----------
    fun loadGiven(): Map<String, String> {
        val raw = prefs.getString("vacc_given", null)
        if (raw == null) {
            // Contoh: Naya sudah menerima semua imunisasi sampai usia 12 bulan.
            val seeded = Immunization.schedule.filter { it.ageMonths <= 12 }.associate {
                Immunization.givenKey("c1", it.key) to (Day.parse("12 Mei 2023")!!.plusMonths(it.ageMonths).str())
            }
            saveGiven(seeded)
            return seeded
        }
        return try {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { o.getString(it) }
        } catch (_: Exception) { emptyMap() }
    }

    fun saveGiven(map: Map<String, String>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("vacc_given", o.toString()).apply()
    }

    // ---------- Pengaturan ----------
    var remindersOn: Boolean
        get() = prefs.getBoolean("reminders_on", true)
        set(v) { prefs.edit().putBoolean("reminders_on", v).apply() }
}
