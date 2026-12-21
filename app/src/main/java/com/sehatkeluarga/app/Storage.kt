package com.sehatkeluarga.app

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lapisan penyimpanan lokal (SharedPreferences) untuk seluruh aplikasi:
 * sesi login, daftar anak, pemeriksaan, imunisasi, rencana gizi, serta modul
 * layanan (Posyandu & MBG).
 *
 * Data per anak disimpan dengan kunci berakhiran id anak, mis. "measures_c1".
 * Saat dikembangkan ke server (Retrofit/Room), cukup ganti isi class ini.
 */
class ServiceStore(private val prefs: SharedPreferences) {

    // ================= Sesi login =================

    var session: Session
        get() = Session(
            prefs.getBoolean("logged", false),
            UserRole.from(prefs.getString("role", null)),
            prefs.getString("user_name", null) ?: "Ibu Anisa"
        )
        set(v) {
            prefs.edit()
                .putBoolean("logged", v.loggedIn)
                .putString("role", v.role.id)
                .putString("user_name", v.name)
                .apply()
        }

    fun logout() {
        prefs.edit().putBoolean("logged", false).apply()
    }

    // ================= Daftar anak =================

    private val defaultChildren = listOf(
        Child("c1", "Naya Putri", "12 Mei 2023", "Perempuan", "Ibu Anisa", "Posyandu Melati 3"),
        Child("c2", "Rafa Alfarizi", "04 Feb 2024", "Laki-laki", "Ibu Dewi", "Posyandu Melati 3"),
        Child("c3", "Bilqis Humaira", "21 Sep 2022", "Perempuan", "Ibu Sari", "Posyandu Melati 3"),
        Child("c4", "Arkan Pratama", "08 Jan 2023", "Laki-laki", "Ibu Rina", "Posyandu Melati 3")
    )

    fun loadChildren(): List<Child> = prefs.loadList("children", defaultChildren) { o ->
        Child(
            o.optString("id"), o.optString("name"), o.optString("birthDate"), o.optString("gender"),
            o.optString("parent"), o.optString("posyandu"), o.optString("note")
        )
    }

    fun saveChildren(list: List<Child>) = prefs.saveList("children", list) {
        JSONObject().put("id", it.id).put("name", it.name).put("birthDate", it.birthDate)
            .put("gender", it.gender).put("parent", it.parent).put("posyandu", it.posyandu)
            .put("note", it.note)
    }

    /** Tambah anak baru beserta pengukuran awal (bila diisi). Mengembalikan anak yang dibuat. */
    fun addChild(
        name: String, birthDate: String, gender: String, parent: String,
        posyandu: String = posyanduInfo.name,
        weight: String = "", height: String = "", head: String = "",
        source: String = Measure.SRC_PARENT
    ): Child {
        val list = loadChildren()
        val id = "c" + (System.currentTimeMillis() % 100000000L).toString()
        val child = Child(id, name.trim(), normalizeIdDate(birthDate), gender, parent.trim(), posyandu)
        saveChildren(list + child)
        if (weight.isNotBlank() || height.isNotBlank() || head.isNotBlank()) {
            saveMeasures(
                id,
                listOf(Measure(todayId(), weight.trim(), height.trim(), head.trim(), "Data awal saat pendaftaran.", source))
            )
        }
        return child
    }

    fun childById(id: String?): Child? = id?.let { cid -> loadChildren().firstOrNull { it.id == cid } }

    /** Anak milik satu orang tua (dicocokkan dari nama akun). */
    fun childrenOf(parent: String): List<Child> =
        loadChildren().filter { it.parent.equals(parent.trim(), ignoreCase = true) }

    var activeChildId: String
        get() = prefs.getString("active_child", null) ?: "c1"
        set(v) { prefs.edit().putString("active_child", v).apply() }

    // ================= Pemeriksaan per anak =================

    private val defaultMeasures = mapOf(
        "c1" to listOf(
            Measure("18 Nov 2026", "11,2", "82,5", "47,1", "Anak aktif, nafsu makan baik.", Measure.SRC_POSYANDU),
            Measure("16 Okt 2026", "10,9", "81,8", "46,8", "", Measure.SRC_POSYANDU),
            Measure("18 Sep 2026", "10,7", "81,0", "46,5", "", Measure.SRC_PARENT)
        ),
        "c2" to listOf(
            Measure("18 Nov 2026", "9,8", "76,4", "44,9", "Berat naik tipis, pantau asupan.", Measure.SRC_POSYANDU),
            Measure("16 Okt 2026", "9,7", "75,8", "44,7", "", Measure.SRC_POSYANDU)
        ),
        "c3" to listOf(
            Measure("18 Nov 2026", "13,4", "95,2", "48,6", "", Measure.SRC_POSYANDU),
            Measure("16 Okt 2026", "13,1", "94,5", "48,4", "", Measure.SRC_POSYANDU)
        ),
        "c4" to listOf(
            Measure("18 Nov 2026", "10,1", "84,0", "46,2", "Perlu pendampingan gizi.", Measure.SRC_POSYANDU)
        )
    )

    fun loadMeasures(childId: String): List<Measure> =
        prefs.loadList("measures_$childId", defaultMeasures[childId] ?: emptyList()) { o ->
            Measure(
                o.optString("date"), o.optString("weight"), o.optString("height"),
                o.optString("head"), o.optString("note"),
                o.optString("source").ifBlank { Measure.SRC_PARENT }
            )
        }

    fun saveMeasures(childId: String, list: List<Measure>) = prefs.saveList("measures_$childId", list) {
        JSONObject().put("date", it.date).put("weight", it.weight).put("height", it.height)
            .put("head", it.head).put("note", it.note).put("source", it.source)
    }

    /** Tambah satu pemeriksaan di urutan paling depan (terbaru). */
    fun addMeasure(childId: String, m: Measure): List<Measure> {
        val list = listOf(m) + loadMeasures(childId)
        saveMeasures(childId, list)
        return list
    }

    // ================= Imunisasi per anak =================

    private fun defaultVaccines(child: Child?): List<Vaccine> {
        val b = child?.birthDate ?: "12 Mei 2023"
        return listOf(
            Vaccine("Hepatitis B", "Saat lahir", b, "Sudah"),
            Vaccine("BCG & Polio 1", "Usia 1 bulan", "-", "Sudah"),
            Vaccine("DPT-HB-Hib 1", "Usia 2 bulan", "-", "Sudah"),
            Vaccine("Campak Rubela", "Usia 9 bulan", "-", "Sudah"),
            Vaccine("PCV dosis 3", "Usia 12 bulan", "-", "Belum"),
            Vaccine("DPT-HB-Hib lanjutan", "Usia 18 bulan", "-", "Terlewat")
        )
    }

    fun loadVaccines(childId: String): List<Vaccine> =
        prefs.loadList("vaccines_$childId", defaultVaccines(childById(childId))) { o ->
            Vaccine(o.optString("name"), o.optString("dose"), o.optString("date"), o.optString("status"))
        }

    fun saveVaccines(childId: String, list: List<Vaccine>) = prefs.saveList("vaccines_$childId", list) {
        JSONObject().put("name", it.name).put("dose", it.dose).put("date", it.date).put("status", it.status)
    }

    // ================= Rencana gizi (Badan Gizi Nasional) =================

    fun loadPlan(childId: String): NutritionPlan? {
        val raw = prefs.getString("plan_$childId", null) ?: return null
        return try {
            val o = JSONObject(raw)
            NutritionPlan(
                o.optString("date"), o.optString("officer"), o.optString("status"),
                o.optInt("kcal"), o.optInt("protein"),
                o.optString("mealPattern"), o.optString("lifePattern"),
                o.optString("avoid"), o.optString("note")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun savePlan(childId: String, p: NutritionPlan) {
        val o = JSONObject()
            .put("date", p.date).put("officer", p.officer).put("status", p.status)
            .put("kcal", p.kcal).put("protein", p.protein)
            .put("mealPattern", p.mealPattern).put("lifePattern", p.lifePattern)
            .put("avoid", p.avoid).put("note", p.note)
        prefs.edit().putString("plan_$childId", o.toString()).apply()
    }

    fun deletePlan(childId: String) {
        prefs.edit().remove("plan_$childId").apply()
    }

    // ================= Posyandu =================

    val posyanduInfo = PosyanduInfo(
        "Posyandu Melati 3", "RW 05, Kelurahan Contoh", "Bu Sri (kader)", "0812-0000-0000"
    )

    fun loadEvents(): List<PosyanduEvent> = prefs.loadList(
        "pos_events",
        listOf(
            PosyanduEvent("Penimbangan & imunisasi bulanan", "18 Des 2026", "08.00", "Balai RW 05", true),
            PosyanduEvent("Kelas ibu hamil", "08 Jan 2027", "09.00", "Balai RW 05", false),
            PosyanduEvent("Pemberian makanan tambahan (PMT)", "15 Jan 2027", "08.30", "Balai RW 05", false),
            PosyanduEvent("Bulan vitamin A", "10 Feb 2027", "08.00", "Balai RW 05", false)
        )
    ) { o -> PosyanduEvent(o.optString("title"), o.optString("date"), o.optString("time"), o.optString("place"), o.optBoolean("remind")) }

    fun saveEvents(list: List<PosyanduEvent>) = prefs.saveList("pos_events", list) {
        JSONObject().put("title", it.title).put("date", it.date).put("time", it.time).put("place", it.place).put("remind", it.remind)
    }

    private val defaultVisits = mapOf(
        "c1" to listOf(
            PosyanduVisit("18 Nov 2026", "11,2", "82,5", "47,1", false, true, "PMT biskuit diterima."),
            PosyanduVisit("18 Agu 2026", "10,6", "80,4", "46,6", true, false, "Vitamin A biru/merah sesuai usia.")
        )
    )

    fun loadVisits(childId: String): List<PosyanduVisit> =
        prefs.loadList("pos_visits_$childId", defaultVisits[childId] ?: emptyList()) { o ->
            PosyanduVisit(
                o.optString("date"), o.optString("weight"), o.optString("height"), o.optString("head"),
                o.optBoolean("vitA"), o.optBoolean("pmt"), o.optString("note")
            )
        }

    fun saveVisits(childId: String, list: List<PosyanduVisit>) = prefs.saveList("pos_visits_$childId", list) {
        JSONObject().put("date", it.date).put("weight", it.weight).put("height", it.height)
            .put("head", it.head).put("vitA", it.vitA).put("pmt", it.pmt).put("note", it.note)
    }

    // ================= MBG =================

    val giziTargets = listOf(
        GiziTarget("Balita 1–3 th", 1350, 20),
        GiziTarget("Balita 4–6 th", 1400, 25),
        GiziTarget("Anak SD kelas 1–3", 1650, 40),
        GiziTarget("Anak SD kelas 4–6", 1900, 55),
        GiziTarget("Ibu hamil", 2500, 80),
        GiziTarget("Ibu menyusui", 2600, 75)
    )

    var mbgTarget: Int
        get() = prefs.getInt("mbg_target", 0).coerceIn(0, giziTargets.lastIndex)
        set(v) { prefs.edit().putInt("mbg_target", v).apply() }

    var allergy: String
        get() = prefs.getString("mbg_allergy", "") ?: ""
        set(v) { prefs.edit().putString("mbg_allergy", v).apply() }

    fun loadMenus(): List<MbgMenu> = prefs.loadList(
        "mbg_menus",
        listOf(
            MbgMenu("Senin", "Nasi, ayam suwir kuah, tumis buncis, tempe, pisang", 620, 24),
            MbgMenu("Selasa", "Nasi, ikan lele goreng, sayur bening bayam, tahu, jeruk", 590, 26),
            MbgMenu("Rabu", "Nasi, telur dadar, capcay, tempe orek, pepaya", 560, 20),
            MbgMenu("Kamis", "Nasi, ikan tongkol balado, sop sayur, semangka, susu", 640, 27),
            MbgMenu("Jumat", "Nasi, ayam panggang, tumis kangkung, perkedel tahu, melon", 610, 25)
        )
    ) { o -> MbgMenu(o.optString("day"), o.optString("items"), o.optInt("kcal"), o.optInt("protein")) }

    fun saveMenus(list: List<MbgMenu>) = prefs.saveList("mbg_menus", list) {
        JSONObject().put("day", it.day).put("items", it.items).put("kcal", it.kcal).put("protein", it.protein)
    }

    private val defaultLogs = mapOf(
        "c1" to listOf(
            MbgLog("11 Des 2026", "Jumat", "Habis", 5, ""),
            MbgLog("10 Des 2026", "Kamis", "Sebagian", 3, "Sayur kurang disukai.")
        )
    )

    fun loadMbgLogs(childId: String): List<MbgLog> =
        prefs.loadList("mbg_logs_$childId", defaultLogs[childId] ?: emptyList()) { o ->
            MbgLog(o.optString("date"), o.optString("menu"), o.optString("eaten"), o.optInt("rating"), o.optString("complaint"))
        }

    fun saveMbgLogs(childId: String, list: List<MbgLog>) = prefs.saveList("mbg_logs_$childId", list) {
        JSONObject().put("date", it.date).put("menu", it.menu).put("eaten", it.eaten)
            .put("rating", it.rating).put("complaint", it.complaint)
    }

    fun updateChild(id: String, name: String, birthDate: String, gender: String, parent: String, posyandu: String = posyanduInfo.name) {
        val list = loadChildren().map { if (it.id == id) it.copy(name = name.trim(), birthDate = normalizeIdDate(birthDate), gender = gender, parent = parent.trim(), posyandu = posyandu) else it }
        saveChildren(list)
    }

    fun deleteChild(id: String) {
        val list = loadChildren().filter { it.id != id }
        saveChildren(list)
    }

    fun deleteMeasure(childId: String, m: Measure) {
        val list = loadMeasures(childId).filter { it != m }
        saveMeasures(childId, list)
    }

    fun loadGiven(): Map<String, String> {
        val raw = prefs.getString("vacc_given", null)
        if (raw == null) {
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

    fun markVaccine(childId: String, key: String, date: String?) {
        val given = loadGiven().toMutableMap()
        val fullKey = Immunization.givenKey(childId, key)
        if (date != null) given[fullKey] = date else given.remove(fullKey)
        saveGiven(given)
    }

    fun loadVaccineDates(childId: String): Map<String, String> {
        val prefix = "$childId#"
        return loadGiven().filterKeys { it.startsWith(prefix) }.mapKeys { it.key.substringAfter('#') }
    }

    var remindersOn: Boolean
        get() = prefs.getBoolean("reminders_on", true)
        set(v) { prefs.edit().putBoolean("reminders_on", v).apply() }

    val events: List<PosyanduEvent>
        get() = loadEvents()
}

private fun <T> SharedPreferences.loadList(key: String, defaults: List<T>, parse: (JSONObject) -> T): List<T> {
    val raw = getString(key, null) ?: return defaults
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
    } catch (_: Exception) { defaults }
}

private fun <T> SharedPreferences.saveList(key: String, list: List<T>, build: (T) -> JSONObject) {
    val arr = JSONArray()
    list.forEach { arr.put(build(it)) }
    edit().putString(key, arr.toString()).apply()
}
