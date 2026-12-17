package com.sehatkeluarga.app

/** Kunjungan ke Posyandu (penimbangan bulanan, vitamin A, PMT). */
data class PosyanduVisit(
    val date: String, val weight: String, val height: String,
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
