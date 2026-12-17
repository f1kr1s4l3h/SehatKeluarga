package com.sehatkeluarga.app

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lapisan penyimpanan lokal untuk modul layanan (Posyandu, MBG).
 * Saat dikembangkan ke server (Retrofit/Room), cukup ganti isi class ini;
 * layar tidak perlu diubah.
 */
class ServiceStore(private val prefs: SharedPreferences) {

    // ---------- Posyandu ----------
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

    fun loadVisits(): List<PosyanduVisit> = prefs.loadList(
        "pos_visits",
        listOf(
            PosyanduVisit("20 Nov 2026", "12,1", "86,0", false, true, "PMT biskuit diterima."),
            PosyanduVisit("18 Agu 2026", "11,8", "84,9", true, false, "Vitamin A biru/merah sesuai usia.")
        )
    ) { o -> PosyanduVisit(o.optString("date"), o.optString("weight"), o.optString("height"), o.optBoolean("vitA"), o.optBoolean("pmt"), o.optString("note")) }

    fun saveVisits(list: List<PosyanduVisit>) = prefs.saveList("pos_visits", list) {
        JSONObject().put("date", it.date).put("weight", it.weight).put("height", it.height)
            .put("vitA", it.vitA).put("pmt", it.pmt).put("note", it.note)
    }

    // ---------- MBG ----------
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

    fun loadMbgLogs(): List<MbgLog> = prefs.loadList(
        "mbg_logs",
        listOf(
            MbgLog("11 Des 2026", "Jumat", "Habis", 5, ""),
            MbgLog("10 Des 2026", "Kamis", "Sebagian", 3, "Sayur kurang disukai.")
        )
    ) { o -> MbgLog(o.optString("date"), o.optString("menu"), o.optString("eaten"), o.optInt("rating"), o.optString("complaint")) }

    fun saveMbgLogs(list: List<MbgLog>) = prefs.saveList("mbg_logs", list) {
        JSONObject().put("date", it.date).put("menu", it.menu).put("eaten", it.eaten)
            .put("rating", it.rating).put("complaint", it.complaint)
    }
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
