package com.sehatkeluarga.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

// ------------------------------------------------------------------
// Utilitas tampilan
// ------------------------------------------------------------------

internal fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

/** Selisih dua pengukuran terakhir, mis. "+0,3 kg". */
private fun delta(measures: List<Measure>, pick: (Measure) -> String, unit: String): String? {
    val a = measures.getOrNull(0)?.let { pick(it).toNum() } ?: return null
    val b = measures.getOrNull(1)?.let { pick(it).toNum() } ?: return null
    val d = a - b
    val sign = if (d >= 0) "+" else "−"
    return "$sign${kotlin.math.abs(d).fmt1()} $unit"
}

private fun vaccineColor(status: String) = when (status) { "Sudah" -> Green; "Terlewat" -> Red; else -> Orange }

private fun childAge(child: Child, today: Day = Day.today()): String =
    Day.parse(child.dob)?.let { ageLabel(it, today) } ?: "-"

// ------------------------------------------------------------------
// Beranda
// ------------------------------------------------------------------

@Composable
fun HomeScreen(
    parent: String,
    children: List<Child>,
    child: Child,
    measures: List<Measure>,
    status: GrowthStatus?,
    vaccines: List<VaccineItem>,
    alertCount: Int,
    onSwitchChild: (String) -> Unit,
    onAddChild: () -> Unit,
    onAdd: () -> Unit,
    onPage: (String) -> Unit,
    onService: (String) -> Unit = {}
) {
    val latest = measures.firstOrNull()
    val nextVaccine = vaccines.firstOrNull { it.status != "Sudah" }
    val weights = measures.mapNotNull { it.weight.toNum() }.reversed()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader(overlap = 64.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${greeting()},", color = Color.White.copy(alpha = .85f), fontSize = 14.sp)
                        Text(parent, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    }
                    Box {
                        HeaderIconButton(Icons.Default.NotificationsNone, "Notifikasi") { onPage("Notifikasi") }
                        if (alertCount > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).size(14.dp).clip(CircleShape).background(Red).border(2.dp, Color.White, CircleShape),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                AppCard(onClick = { onPage("Profil") }, radius = 26.dp, padding = PaddingValues(18.dp), elevation = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChildAvatar(child, 54.dp, 30.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Anak yang dipantau", fontSize = 11.sp, color = Muted)
                            Text(child.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                            Text("${childAge(child)} • ${child.genderLabel}", fontSize = 12.sp, color = Muted)
                        }
                        if (status != null && status.primary.level != Level.NA) Tag(status.primary.category, status.primary.level.color())
                        else Tag("Belum diukur", Muted)
                    }
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Line)
                    Spacer(Modifier.height(14.dp))
                    Row {
                        MiniStat("Berat", "${latest?.weight ?: "-"} kg", Modifier.weight(1f))
                        MiniStat("Tinggi", "${latest?.height ?: "-"} cm", Modifier.weight(1f))
                        MiniStat("Lingkar kepala", "${latest?.head?.ifBlank { "-" } ?: "-"} cm", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                children.forEach { c -> PillChip(c.name, c.id == child.id, { onSwitchChild(c.id) }) }
                PillChip("+ Tambah anak", false, onAddChild, color = Green)
            }
        }

        item {
            Column(Modifier.padding(horizontal = ScreenPad)) {
                SectionHeader("Kondisi ${child.name} saat ini")
                Text("Pembaruan terakhir • ${latest?.date ?: "-"}", color = Muted, fontSize = 12.sp)
            }
        }

        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Berat badan", latest?.weight ?: "-", "kg", delta(measures, { it.weight }, "kg"), Icons.Default.MonitorWeight, Green, Modifier.weight(1f).fillMaxHeight())
                MetricCard("Tinggi badan", latest?.height ?: "-", "cm", delta(measures, { it.height }, "cm"), Icons.Default.Straighten, Sky, Modifier.weight(1f).fillMaxHeight())
            }
        }

        item { StatusCard(status, child, Modifier.padding(horizontal = ScreenPad), onAdd = onAdd) }

        item {
            AppCard(Modifier.padding(horizontal = ScreenPad)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tren berat badan", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                        Text("${weights.size} pengukuran terakhir", fontSize = 11.sp, color = Muted)
                    }
                    Text(
                        "Detail", color = Green, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Pale).clickable { onPage("Pertumbuhan") }.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                GrowthChart(weights)
                DateRange(measures)
            }
        }

        if (nextVaccine != null) {
            item {
                AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onPage("Imunisasi") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.Vaccines, Violet)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Imunisasi berikutnya", fontSize = 11.sp, color = Muted)
                            Text(nextVaccine.def.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarMonth, null, tint = Muted, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(Immunization.dueText(nextVaccine), fontSize = 12.sp, color = Muted)
                            }
                        }
                        Tag(nextVaccine.status, vaccineColor(nextVaccine.status))
                    }
                }
            }
        }

        item { SectionHeader("Layanan cepat", Modifier.padding(horizontal = ScreenPad), action = "Semua") { onPage("Layanan") } }
        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickService("Posyandu", "Jadwal & kunjungan", Icons.Default.LocalHospital, Coral, Modifier.weight(1f).fillMaxHeight()) { onService("Posyandu") }
                QuickService("MBG", "Menu & catatan gizi", Icons.Default.Restaurant, Orange, Modifier.weight(1f).fillMaxHeight()) { onService("MBG") }
            }
        }
        item { GradientButton("Tambah Pemeriksaan", Modifier.padding(horizontal = ScreenPad), icon = Icons.Default.Add, onClick = onAdd) }
    }
}

@Composable
private fun ChildAvatar(child: Child, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp) {
    val colors = if (child.gender == "L") listOf(Color(0xFFBFE3FF), Color(0xFF7CC0F5)) else listOf(Color(0xFFFFD6C9), Color(0xFFFFB199))
    Box(Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(colors)), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.ChildCare, null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
        Text(label, fontSize = 11.sp, color = Muted)
    }
}

@Composable
fun MetricCard(title: String, value: String, unit: String, trend: String?, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    AppCard(modifier, radius = 22.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint, size = 38.dp, iconSize = 20.dp, radius = 12.dp)
            Spacer(Modifier.weight(1f))
            if (trend != null) Tag(trend, if (trend.startsWith("+")) Green else Orange)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.width(4.dp))
            Text(unit, fontSize = 13.sp, color = Muted, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text(title, fontSize = 12.sp, color = Muted)
    }
}

/** Posisi penanda 0..1 pada skala tiga zona (Kurang | Baik | Lebih) dari z-score. */
internal fun zonePosition(z: Double): Float {
    val total = 3.4
    val pos = when {
        z <= -3 -> 0.0
        z < -2 -> (z + 3) / total
        z <= 1 -> (1.0 + (z + 2) / 3 * 1.4) / total
        z < 3 -> (2.4 + (z - 1) / 2) / total
        else -> 1.0
    }
    return pos.coerceIn(0.0, 1.0).toFloat()
}

/** Status gizi berbasis standar WHO dari pengukuran terakhir. */
@Composable
fun StatusCard(status: GrowthStatus?, child: Child, modifier: Modifier = Modifier, onAdd: (() -> Unit)? = null) {
    AppCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Default.Favorite, Pink, size = 38.dp, iconSize = 20.dp, radius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Status gizi (standar WHO)", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                val sub = if (status == null) "Belum ada pengukuran" else {
                    val dob = Day.parse(child.dob); val at = Day.parse(status.measure.date)
                    "Pengukuran ${status.measure.date}" + if (dob != null && at != null) " • usia ${ageLabel(dob, at)}" else ""
                }
                Text(sub, fontSize = 11.sp, color = Muted)
            }
            if (status != null) Tag(status.primary.category.take(26), status.primary.level.color())
        }
        if (status == null) {
            Spacer(Modifier.height(12.dp))
            Text("Tambahkan berat dan tinggi badan untuk melihat status gizi berdasarkan z-score WHO.", fontSize = 12.sp, color = Muted)
            if (onAdd != null) {
                Spacer(Modifier.height(12.dp))
                SoftButton("Tambah pemeriksaan pertama", icon = Icons.Default.Add, onClick = onAdd)
            }
            return@AppCard
        }
        val z = status.primary.z
        if (z != null && status.primary.level != Level.NA) {
            Spacer(Modifier.height(16.dp))
            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp)) {
                Row(Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Orange.copy(alpha = .75f)))
                    Box(Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Green))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Coral.copy(alpha = .75f)))
                }
                Box(
                    Modifier
                        .offset(x = (maxWidth - 22.dp) * zonePosition(z))
                        .size(22.dp).clip(CircleShape).background(Color.White)
                        .border(5.dp, status.primary.level.color(), CircleShape)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("Kurang", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
                Text("Baik", fontSize = 11.sp, color = GreenDark, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                Text("Lebih", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Line)
        status.all.forEach { IndicatorRow(it) }
        if (status.worst == Level.WARN || status.worst == Level.BAD) {
            Spacer(Modifier.height(6.dp))
            InfoNote("Hasil ini bukan diagnosis. Konsultasikan dengan kader Posyandu atau tenaga kesehatan untuk pemeriksaan lanjutan.")
        }
    }
}

@Composable
private fun DateRange(measures: List<Measure>) {
    if (measures.size < 2) return
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(measures.last().date, fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
        Text(measures.first().date, fontSize = 11.sp, color = Muted)
    }
}

// ------------------------------------------------------------------
// Pertumbuhan
// ------------------------------------------------------------------

@Composable
fun GrowthScreen(child: Child, measures: List<Measure>, status: GrowthStatus?, onAdd: () -> Unit = {}, onDelete: (Measure) -> Unit = {}) {
    var type by remember { mutableIntStateOf(0) } // 0 = berat, 1 = tinggi
    var period by remember { mutableStateOf("1 tahun") }
    var toDelete by remember { mutableStateOf<Measure?>(null) }
    val isWeight = type == 0
    val unit = if (isWeight) "kg" else "cm"
    val color = if (isWeight) Green else Sky
    val change = delta(measures, { if (isWeight) it.weight else it.height }, unit)

    val dob = Day.parse(child.dob)
    val today = Day.today()
    // titik data: (usia bulan, nilai) dari lama ke baru, termasuk data lahir bila diisi
    val points = remember(child, measures, isWeight) {
        val list = ArrayList<Pair<Float, Float>>()
        if (dob != null) {
            (if (isWeight) child.birthWeight else child.birthLength).toNum()?.let { list += 0f to it }
            measures.asReversed().forEach { m ->
                val at = Day.parse(m.date) ?: return@forEach
                val v = (if (isWeight) m.weight else m.height).toNum() ?: return@forEach
                val age = dob.daysTo(at) / Growth.DAYS_PER_MONTH.toFloat()
                if (age >= 0) list += age to v
            }
        }
        list
    }
    val ageNow = dob?.let { it.daysTo(today) / Growth.DAYS_PER_MONTH.toFloat() } ?: 0f
    val latestAge = points.maxOfOrNull { it.first } ?: ageNow
    val maxMonth = Growth.MAX_DAYS / Growth.DAYS_PER_MONTH.toFloat()
    val windowMonths = when (period) { "3 bulan" -> 3f; "6 bulan" -> 6f; "1 tahun" -> 12f; else -> 60f }
    val end = if (period == "Semua") maxMonth else (latestAge + (windowMonths * 0.15f).coerceAtLeast(1f)).coerceAtMost(maxMonth)
    val start = if (period == "Semua") 0f else (latestAge - windowMonths).coerceAtLeast(0f).coerceAtMost(end - 6f).coerceAtLeast(0f)
    val outOfRange = latestAge > maxMonth + 0.5f

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Grafik Pertumbuhan", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text("${child.name} • kurva standar WHO", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    HeaderIconButton(Icons.Default.Add, "Tambah pemeriksaan", onAdd)
                }
                Spacer(Modifier.height(18.dp))
                SegmentedTabs(listOf("Berat badan", "Tinggi badan"), type, { type = it }, onDark = true)
                Spacer(Modifier.height(24.dp))
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3 bulan", "6 bulan", "1 tahun", "Semua").forEach { t -> PillChip(t, period == t, { period = t }) }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 26.dp, padding = PaddingValues(20.dp)) {
                Text("${if (isWeight) "Berat" else "Tinggi"} badan saat ini", color = Muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${(if (isWeight) measures.firstOrNull()?.weight else measures.firstOrNull()?.height) ?: "-"} $unit",
                        fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink
                    )
                    Spacer(Modifier.width(10.dp))
                    if (change != null) Tag("$change dari sebelumnya", if (change.startsWith("+")) Green else Orange)
                }
                Spacer(Modifier.height(12.dp))
                if (outOfRange || dob == null) {
                    Text("Anak berusia di atas 5 tahun. Kurva standar WHO 0–60 bulan tidak tersedia.", color = Muted, fontSize = 12.sp)
                } else {
                    WhoChart(child.gender, if (isWeight) "wfa" else "lhfa", points, color, start, end)
                    Spacer(Modifier.height(6.dp))
                    ChartLegend()
                }
            }
        }
        item { StatusCard(status, child, Modifier.padding(horizontal = ScreenPad), onAdd = onAdd) }
        item {
            InfoNote(
                "Kurva dan klasifikasi memakai Standar Pertumbuhan Anak WHO 2006 (0–60 bulan), acuan Permenkes No. 2 Tahun 2020. " +
                    "Bukan alat diagnosis; interpretasi akhir oleh tenaga kesehatan.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
        item { SectionHeader("Riwayat pengukuran", Modifier.padding(horizontal = ScreenPad)) }
        if (measures.isEmpty()) item { InfoNote("Belum ada pengukuran.", Modifier.padding(horizontal = ScreenPad)) }
        items(measures) { m ->
            MeasureRow(child, m, Modifier.padding(horizontal = ScreenPad)) { toDelete = m }
        }
    }

    toDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Hapus pengukuran?", fontWeight = FontWeight.Bold, color = Ink) },
            text = { Text("Data tanggal ${m.date} (${m.weight} kg, ${m.height} cm) akan dihapus.", color = Muted) },
            confirmButton = { TextButton(onClick = { onDelete(m); toDelete = null }) { Text("Hapus", color = Red, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal", color = Muted) } }
        )
    }
}

@Composable
private fun MeasureRow(child: Child, m: Measure, modifier: Modifier = Modifier, onDelete: () -> Unit) {
    val parts = m.date.split(" ")
    val st = remember(child, m) { Growth.assess(child, m) }
    AppCard(modifier, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Pale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(parts.getOrElse(0) { "-" }, fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 17.sp)
                Text(parts.drop(1).joinToString(" "), fontSize = 9.sp, color = GreenDark)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("${m.weight} kg  •  ${m.height} cm", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                val extra = listOfNotNull(m.head.takeIf { it.isNotBlank() }?.let { "LK $it cm" }, m.note.takeIf { it.isNotBlank() }).joinToString(" • ")
                if (extra.isNotBlank()) Text(extra, fontSize = 12.sp, color = Muted, maxLines = 2)
                if (st != null && st.primary.level != Level.NA) {
                    Spacer(Modifier.height(4.dp))
                    Tag(st.primary.category, st.primary.level.color())
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, "Hapus", tint = Muted) }
        }
    }
}

// ------------------------------------------------------------------
// Imunisasi
// ------------------------------------------------------------------

@Composable
fun VaccineScreen(child: Child, vaccines: List<VaccineItem>, onMark: (String, String?) -> Unit) {
    var filter by remember { mutableStateOf("Semua") }
    var marking by remember { mutableStateOf<VaccineItem?>(null) }
    val filtered = vaccines.filter { filter == "Semua" || it.status == filter }
    val done = vaccines.count { it.status == "Sudah" }
    val progress = if (vaccines.isEmpty()) 0f else done.toFloat() / vaccines.size

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GradientHeader {
                Text("Imunisasi", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text("${child.name} • jadwal dihitung dari tanggal lahir", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(progress, size = 92.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(progress * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("lengkap", color = Color.White.copy(alpha = .8f), fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("Kelengkapan imunisasi", color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                        Text("$done dari ${vaccines.size} selesai", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HeaderPill("${vaccines.count { it.status == "Belum" }} belum")
                            HeaderPill("${vaccines.count { it.status == "Terlewat" }} terlewat")
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Semua", "Belum", "Sudah", "Terlewat").forEach { t -> PillChip(t, filter == t, { filter = t }) }
            }
        }
        items(filtered, key = { it.key }) { v ->
            val c = vaccineColor(v.status)
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        when (v.status) { "Sudah" -> Icons.Default.CheckCircle; "Terlewat" -> Icons.Default.ErrorOutline; else -> Icons.Default.Schedule },
                        c, size = 44.dp, iconSize = 22.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(v.def.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                        Text(v.def.dose, fontSize = 12.sp, color = Muted)
                        Text(Immunization.dueText(v), fontSize = 12.sp, color = if (v.status == "Terlewat") Red else Muted)
                    }
                    Tag(v.status, c)
                }
                Spacer(Modifier.height(12.dp))
                if (v.status != "Sudah") {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Pale).clickable { marking = v }.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, null, tint = GreenDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tandai sudah diimunisasi", fontSize = 12.sp, color = GreenDark, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        "Batalkan tanda", fontSize = 11.sp, color = Muted, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onMark(v.key, null) }.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text("Tidak ada imunisasi dengan status \"$filter\".", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
        }
        item {
            InfoNote(
                "Jadwal mengikuti program imunisasi dasar Kemenkes/IDAI sebagai contoh. Status \"Terlewat\" muncul bila lewat toleransi 30 hari dari jatuh tempo. " +
                    "Konfirmasi dengan buku KIA dan fasilitas kesehatan.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }

    marking?.let { v ->
        MarkVaccineDialog(child, v, onDismiss = { marking = null }) { date -> onMark(v.key, date); marking = null }
    }
}

@Composable
private fun MarkVaccineDialog(child: Child, v: VaccineItem, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var date by remember { mutableStateOf(Day.today().str()) }
    val picked = Day.parse(date)
    val dob = Day.parse(child.dob)
    val valid = picked != null && dob != null && picked >= dob && picked <= Day.today()
    FormDialog(
        title = "Tandai sudah diimunisasi", subtitle = v.def.name, icon = Icons.Default.Vaccines,
        onDismiss = onDismiss, onConfirm = { if (valid) onSave(date) }
    ) {
        DateField("Tanggal diberikan", date, { date = it })
        if (!valid) Text("Tanggal tidak boleh sebelum tanggal lahir atau di masa depan.", fontSize = 11.sp, color = Red)
    }
}

@Composable
private fun HeaderPill(text: String) {
    Text(
        text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = .18f)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// ------------------------------------------------------------------
// Profil
// ------------------------------------------------------------------

@Composable
fun ProfileScreen(
    children: List<Child>, child: Child, parent: String, count: Int, done: Int, total: Int,
    onPage: (String) -> Unit, onSwitchChild: (String) -> Unit, onEditChild: (Child) -> Unit,
    onAddChild: () -> Unit, onLogout: () -> Unit
) {
    val today = Day.today()
    val dob = Day.parse(child.dob)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader(overlap = 44.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Profil Anak", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    HeaderIconButton(Icons.Default.Edit, "Ubah profil") { onEditChild(child) }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f)).padding(5.dp), contentAlignment = Alignment.Center) {
                        ChildAvatar(child, 86.dp, 50.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(child.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("${childAge(child)} • ${child.genderLabel}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(vertical = 16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniStat("Pemeriksaan", "$count", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Imunisasi", "$done/$total", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Usia", dob?.let { "${it.ageMonthsAt(today)} bln" } ?: "-", Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad)) {
                Text("Informasi anak", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                InfoLine(Icons.Default.Cake, "Tanggal lahir", child.dob, Coral)
                InfoLine(Icons.Default.Face, "Jenis kelamin", child.genderLabel, Pink)
                InfoLine(Icons.Default.MonitorWeight, "Berat lahir", child.birthWeight.ifBlank { "-" }.let { if (it == "-") it else "$it kg" }, Green)
                InfoLine(Icons.Default.Straighten, "Panjang lahir", child.birthLength.ifBlank { "-" }.let { if (it == "-") it else "$it cm" }, Sky)
                InfoLine(Icons.Default.FamilyRestroom, "Orang tua / wali", parent, Violet)
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), padding = PaddingValues(16.dp)) {
                Text("Anak terdaftar (${children.size})", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                children.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSwitchChild(c.id) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChildAvatar(c, 40.dp, 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
                            Text("${childAge(c)} • ${c.genderLabel}", fontSize = 12.sp, color = Muted)
                        }
                        if (c.id == child.id) Tag("Dipantau", Green)
                    }
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                ProfileRow(Icons.Default.MedicalInformation, "Riwayat pemeriksaan", "$count catatan pemeriksaan", Green) { onPage("Pertumbuhan") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.Default.Vaccines, "Riwayat imunisasi", "$done dari $total tercatat selesai", Violet) { onPage("Imunisasi") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.AutoMirrored.Filled.ShowChart, "Grafik pertumbuhan", "Bandingkan dengan kurva WHO", Sky) { onPage("Pertumbuhan") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.Default.Notifications, "Notifikasi & pengingat", "Atur pengingat imunisasi dan Posyandu", Orange) { onPage("Notifikasi") }
            }
        }
        item { SoftButton("Tambah Anak", Modifier.padding(horizontal = ScreenPad), icon = Icons.Default.Add, onClick = onAddChild) }
        item { SoftButton("Keluar dari akun", Modifier.padding(horizontal = ScreenPad), icon = Icons.AutoMirrored.Filled.Logout, color = Red, onClick = onLogout) }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, label: String, value: String, tint: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, size = 36.dp, iconSize = 18.dp, radius = 12.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.sp, color = Muted)
            Text(value, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
        }
    }
}

@Composable
fun ProfileRow(icon: ImageVector, title: String, subtitle: String, tint: Color = Green, onClick: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, tint, size = 40.dp, iconSize = 20.dp, radius = 13.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
            Text(subtitle, fontSize = 12.sp, color = Muted)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

// ------------------------------------------------------------------
// Dialog
// ------------------------------------------------------------------

@Composable
fun AddMeasurementDialog(child: Child, onDismiss: () -> Unit, onSave: (Measure) -> Unit) {
    var date by remember { mutableStateOf(Day.today().str()) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val kg = weight.toNum(); val cm = height.toNum()
    val dob = Day.parse(child.dob); val at = Day.parse(date)
    val dateOk = dob != null && at != null && at >= dob && at <= Day.today()
    val numbersOk = kg != null && kg in 0.5f..40f && cm != null && cm in 30f..150f
    val preview = remember(child, date, weight, height) {
        if (dateOk && numbersOk) Growth.assess(child, Measure(date, weight, height, "", "")) else null
    }
    FormDialog(
        title = "Tambah Pemeriksaan",
        subtitle = child.name,
        icon = Icons.Default.MonitorWeight,
        onDismiss = onDismiss,
        onConfirm = { if (dateOk && numbersOk) onSave(Measure(date, weight, height, head, note, child.id)) }
    ) {
        DateField("Tanggal pemeriksaan", date, { date = it })
        if (!dateOk) Text("Tanggal tidak boleh sebelum tanggal lahir (${child.dob}) atau di masa depan.", fontSize = 11.sp, color = Red)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it }, "11,2", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it }, "82,5", keyboardType = KeyboardType.Decimal) }
        }
        if ((weight.isNotBlank() && (kg == null || kg !in 0.5f..40f)) || (height.isNotBlank() && (cm == null || cm !in 30f..150f))) {
            Text("Berat harus 0,5–40 kg dan tinggi 30–150 cm.", fontSize = 11.sp, color = Red)
        }
        Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        Field("Catatan pemeriksaan", note, { note = it }, "Opsional", singleLine = false, minLines = 2)
        if (preview != null) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("Pratinjau status gizi (WHO)", fontSize = 11.sp, color = Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                preview.all.forEach { IndicatorRow(it) }
            }
        }
    }
}

/** Formulir tambah/ubah anak. [initial] null = anak baru. */
@Composable
fun ChildFormDialog(
    initial: Child?, canDelete: Boolean, onDismiss: () -> Unit,
    onSave: (name: String, dob: String, gender: String, birthWeight: String, birthLength: String) -> Unit,
    onDelete: () -> Unit = {}
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var dob by remember { mutableStateOf(initial?.dob ?: Day.today().str()) }
    var gender by remember { mutableStateOf(initial?.gender ?: "P") }
    var bw by remember { mutableStateOf(initial?.birthWeight ?: "") }
    var bl by remember { mutableStateOf(initial?.birthLength ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    val d = Day.parse(dob)
    val dobOk = d != null && d <= Day.today()
    val ageMonths = d?.ageMonthsAt(Day.today()) ?: 0
    FormDialog(
        title = if (initial == null) "Tambah Anak" else "Ubah Profil Anak",
        subtitle = initial?.name,
        icon = Icons.Default.ChildCare,
        onDismiss = onDismiss,
        onConfirm = { if (name.isNotBlank() && dobOk) onSave(name.trim(), dob, gender, bw.trim(), bl.trim()) }
    ) {
        Field("Nama anak", name, { name = it }, "Nama lengkap", leading = Icons.Default.Person)
        DateField("Tanggal lahir", dob, { dob = it })
        Text("Jenis kelamin", fontSize = 12.sp, color = Muted)
        SegmentedTabs(listOf("Laki-laki", "Perempuan"), if (gender == "L") 0 else 1, { gender = if (it == 0) "L" else "P" })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat lahir (kg)", bw, { bw = it }, "3,2", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Panjang lahir (cm)", bl, { bl = it }, "49", keyboardType = KeyboardType.Decimal) }
        }
        if (ageMonths > 60) Text("Anak berusia di atas 5 tahun: kurva dan status gizi WHO 0–60 bulan tidak berlaku.", fontSize = 11.sp, color = Orange)
        if (canDelete && initial != null) {
            if (!confirmDelete) {
                SoftButton("Hapus anak ini", icon = Icons.Default.DeleteOutline, color = Red) { confirmDelete = true }
            } else {
                SoftButton("Ketuk lagi untuk menghapus data ${initial.name}", icon = Icons.Default.Warning, color = Red) { onDelete() }
            }
        }
    }
}
