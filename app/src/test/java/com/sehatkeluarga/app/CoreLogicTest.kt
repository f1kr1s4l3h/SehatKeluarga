package com.sehatkeluarga.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.math.abs

class CoreLogicTest {

    @Before fun setUp() {
        Who.reader = { name -> File("src/main/assets/who/$name").readText() }
    }

    private val naya = Child("c1", "Naya Putri", "12 Mei 2023", "P")

    // ---------- Tanggal ----------
    @Test fun dayEpochAndRoundTrip() {
        assertEquals(0L, Day(1970, 1, 1).epoch())
        for (e in -1000L..30000L step 37L) assertEquals(e, Day.fromEpoch(e).epoch())
        assertEquals(Day(2024, 2, 29), Day(2024, 1, 31).plusMonths(1))
        assertEquals(Day(2025, 2, 28), Day(2024, 11, 30).plusMonths(3))
        assertEquals("12 Mei 2023", Day.parse("12 mei 2023")!!.str())
        assertNull(Day.parse("31 Feb 2024"))
        assertNull(Day.parse("abc"))
    }

    @Test fun ageMonthsAndLabel() {
        val dob = Day(2023, 5, 12)
        assertEquals(42, dob.ageMonthsAt(Day(2026, 11, 12)))
        assertEquals(41, dob.ageMonthsAt(Day(2026, 11, 11)))
        assertEquals("3 tahun 7 bulan", ageLabel(dob, Day(2026, 12, 20)))
        assertEquals("5 bulan", ageLabel(Day(2026, 7, 20), Day(2026, 12, 20)))
        assertEquals("12 hari", ageLabel(Day(2026, 12, 8), Day(2026, 12, 20)))
    }

    // ---------- Z-score WHO (dicocokkan dengan nilai SD pada tabel resmi WHO) ----------
    @Test fun medianGivesZeroAndSdValuesMatchTable() {
        // Perempuan, hari 0: M = 3,2322; SD2neg = 2,395; SD3pos = 4,793 (tabel WFA WHO)
        assertEquals(0.0, Growth.zWfa("P", 0, 3.2322)!!, 0.01)
        assertEquals(-2.0, Growth.zWfa("P", 0, 2.395)!!, 0.02)
        assertEquals(3.0, Growth.zWfa("P", 0, 4.793)!!, 0.02)
        // Koreksi WHO untuk |z| > 3: SD4pos = 5,356 harus memberi z ≈ 4
        assertEquals(4.0, Growth.zWfa("P", 0, 5.356)!!, 0.05)
        // BB/TB perempuan pada 65 cm: M = 7,2402; SD2neg = 6,071
        assertEquals(0.0, Growth.zWfl("P", 800, 65.0, 7.2402)!!, 0.01)
        assertEquals(-2.0, Growth.zWfl("P", 800, 65.0, 6.071)!!, 0.02)
        // PB/U perempuan hari 0: M = 49,1477; SD2neg = 45,422
        assertEquals(-2.0, Growth.zLhfa("P", 0, 45.422)!!, 0.02)
    }

    @Test fun outOfTableRangeReturnsNull() {
        assertNull(Growth.zWfa("P", 2000, 15.0))
        assertNull(Growth.zWfl("P", 100, 200.0, 10.0))
    }

    @Test fun classificationBoundariesFollowPermenkes() {
        assertEquals(Level.BAD, Growth.classifyBbtb(-3.01).second)
        assertEquals("Gizi kurang", Growth.classifyBbtb(-2.5).first)
        assertEquals("Gizi baik", Growth.classifyBbtb(-2.0).first)
        assertEquals("Gizi baik", Growth.classifyBbtb(1.0).first)
        assertEquals("Berisiko gizi lebih", Growth.classifyBbtb(1.5).first)
        assertEquals("Gizi lebih", Growth.classifyBbtb(2.5).first)
        assertEquals("Obesitas", Growth.classifyBbtb(3.5).first)
        assertEquals("Pendek (stunting)", Growth.classifyTbu(-2.1).first)
        assertEquals("Sangat pendek (stunting berat)", Growth.classifyTbu(-3.1).first)
        assertEquals("Berat badan kurang", Growth.classifyBbu(-2.1).first)
        assertEquals("Berat badan normal", Growth.classifyBbu(0.0).first)
    }

    // ---------- Penilaian pengukuran ----------
    @Test fun seedMeasurementsOfNayaAreAllNormal() {
        listOf(
            Measure("12 Nov 2026", "14,9", "98,6", "", ""), Measure("12 Mei 2026", "13,7", "94,5", "", ""),
            Measure("12 Nov 2025", "12,5", "90,5", "", ""), Measure("12 Mei 2025", "11,3", "85,6", "", ""),
            Measure("12 Nov 2024", "10,0", "79,6", "", ""), Measure("12 Mei 2024", "8,8", "72,8", "", "")
        ).forEach {
            val st = Growth.assess(naya, it)!!
            assertEquals(it.date, Level.GOOD, st.worst)
        }
    }

    @Test fun shortChildIsFlaggedAsStunted() {
        // Perempuan 42 bulan, tinggi 85 cm jauh di bawah median (~98,6 cm)
        val st = Growth.assess(naya, Measure("12 Nov 2026", "12,0", "85,0", "", ""))!!
        assertEquals(Level.BAD, st.tbu.level)
        assertTrue(st.tbu.z!! < -3)
    }

    @Test fun thinChildIsFlaggedAsWasted() {
        val st = Growth.assess(naya, Measure("12 Nov 2026", "11,0", "98,0", "", ""))!!
        assertTrue(st.bbtb.level == Level.BAD || st.bbtb.level == Level.WARN)
        assertTrue(st.bbtb.z!! < -2)
    }

    @Test fun implausibleAndInvalidInputsAreHandled() {
        val crazy = Growth.assess(naya, Measure("12 Nov 2026", "40,0", "98,0", "", ""))!!
        assertEquals(Level.NA, crazy.bbu.level)
        val beforeBirth = Growth.assess(naya, Measure("01 Jan 2023", "3,0", "50,0", "", ""))!!
        assertEquals(Level.NA, beforeBirth.worst)
        val tooOld = Growth.assess(naya.copy(dob = "01 Jan 2018"), Measure("12 Nov 2026", "20,0", "110,0", "", ""))!!
        assertEquals(Level.NA, tooOld.worst)
        assertNull(Growth.assess(naya.copy(dob = "bukan tanggal"), Measure("12 Nov 2026", "14,9", "98,6", "", "")))
    }

    @Test fun maleAndFemaleTablesDiffer() {
        val boy = Growth.zWfa("L", 365, 8.9)!!
        val girl = Growth.zWfa("P", 365, 8.9)!!
        assertTrue(abs(boy - girl) > 0.2)
    }

    @Test fun curveIsOrderedBySd() {
        val up = Growth.curve("wfa", "P", 2.0, 0f, 24f)
        val md = Growth.curve("wfa", "P", 0.0, 0f, 24f)
        val lo = Growth.curve("wfa", "P", -2.0, 0f, 24f)
        assertNotNull(up.firstOrNull())
        for (i in md.indices) assertTrue(up[i].second > md[i].second && md[i].second > lo[i].second)
    }

    // ---------- Imunisasi ----------
    @Test fun scheduleDueDatesComeFromBirthDate() {
        val items = Immunization.build(naya, emptyMap(), Day(2026, 12, 20))
        assertEquals(Day(2024, 11, 12), items.first { it.key == "dptb" }.due)
        assertEquals(Day(2023, 5, 12), items.first { it.key == "hb0" }.due)
    }

    @Test fun statusIsDerivedAutomatically() {
        val today = Day(2026, 12, 20)
        val given = mapOf(Immunization.givenKey("c1", "hb0") to "12 Mei 2023")
        val items = Immunization.build(naya, given, today).associateBy { it.key }
        assertEquals("Sudah", items["hb0"]!!.status)
        assertEquals("Terlewat", items["bcg"]!!.status)
        // bayi baru lahir: belum ada yang terlewat
        val baby = Child("b1", "Bayi", today.str(), "L")
        val b = Immunization.build(baby, emptyMap(), today).associateBy { it.key }
        assertEquals("Belum", b["hb0"]!!.status)
        assertEquals("Belum", b["bcg"]!!.status)
        // toleransi: jatuh tempo 10 hari lalu masih "Belum", 40 hari lalu "Terlewat"
        val c10 = Child("x", "X", today.plusDays(-10).plusMonths(-1).str(), "P")
        assertEquals("Belum", Immunization.build(c10, emptyMap(), today).first { it.key == "bcg" }.status)
        val c40 = Child("y", "Y", today.plusDays(-40).plusMonths(-1).str(), "P")
        assertEquals("Terlewat", Immunization.build(c40, emptyMap(), today).first { it.key == "bcg" }.status)
    }

    // ---------- Pengingat ----------
    @Test fun reminderPlanSchedulesUpcomingVaccines() {
        val today = Day(2026, 12, 20)
        val now = today.atMillis(0, 0)
        val dob = Day(2026, 12, 22).plusMonths(-1)  // BCG jatuh tempo 22 Des 2026 (2 hari lagi)
        val c = Child("k1", "Kiki", dob.str(), "P")
        val given = mapOf(Immunization.givenKey("k1", "hb0") to dob.str())
        val plan = ReminderPlanner.plan(listOf(c), given, emptyList(), today, now).filter { it.key.startsWith("vac|k1|bcg") }
        // H-3 sudah lewat (19 Des) sehingga hanya H-1 dan hari-H
        assertEquals(listOf("Besok", "Hari ini"), plan.map { it.label })
        assertEquals(Day(2026, 12, 21).atMillis(8, 0), plan[0].whenMs)
        assertTrue(plan.all { it.whenMs > now })
    }

    @Test fun reminderPlanCoversPosyanduEventsOnlyWhenEnabled() {
        val today = Day(2026, 12, 20)
        val now = today.atMillis(0, 0)
        val on = PosyanduEvent("Penimbangan", Day(2026, 12, 22).str(), "08.00", "Balai", true)
        val off = on.copy(title = "Kelas", remind = false)
        val plan = ReminderPlanner.plan(emptyList(), emptyMap(), listOf(on, off), today, now)
        assertEquals(2, plan.size)
        assertTrue(plan.all { it.key.contains("Penimbangan") })
        assertEquals(Day(2026, 12, 22).atMillis(7, 0), plan.last().whenMs)
    }

    @Test fun givenVaccinesProduceNoReminders() {
        val today = Day(2026, 12, 20)
        val baby = Child("b1", "Bayi", today.str(), "L")
        val all = Immunization.schedule.associate { Immunization.givenKey("b1", it.key) to today.str() }
        val plan = ReminderPlanner.plan(listOf(baby), all, emptyList(), today, today.atMillis(0, 0))
        assertTrue(plan.none { it.key.startsWith("vac|") })
    }

    // ---------- Peringatan ----------
    @Test fun alertsReportOverdueVaccinesAndStaleMeasurements() {
        val today = Day(2026, 12, 20)
        val ms = listOf(Measure("12 Nov 2026", "14,9", "98,6", "", "", "c1"))
        val alerts = Alerts.build(listOf(naya), ms, emptyMap(), today)
        assertTrue(alerts.any { it.title.startsWith("Imunisasi terlewat") })
        assertTrue(alerts.none { it.title.contains("hari lalu") })   // 38 hari: belum basi
        val stale = Alerts.build(listOf(naya), ms, emptyMap(), Day(2027, 2, 20))
        assertTrue(stale.any { it.title.contains("hari lalu") })
    }

    @Test fun zonePositionIsMonotonic() {
        var prev = -1f
        for (i in -40..40) { val p = zonePosition(i / 10.0); assertTrue(p >= prev); prev = p }
        assertEquals(0f, zonePosition(-3.0), 0.001f)
        assertEquals(1f, zonePosition(3.0), 0.001f)
    }
}
