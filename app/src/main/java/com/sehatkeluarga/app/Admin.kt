package com.sehatkeluarga.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// ==================================================================
// Bagian bersama untuk dashboard Posyandu & Badan Gizi Nasional
// ==================================================================

/** Warna aksen tiap peran petugas. */
internal fun roleColor(role: UserRole): Color = when (role) {
    UserRole.POSYANDU -> Coral
    UserRole.BGN -> Sky
    UserRole.PARENT -> Green
}

/** Sumber pencatatan sesuai peran yang sedang masuk. */
internal fun roleSource(role: UserRole): String = when (role) {
    UserRole.POSYANDU -> Measure.SRC_POSYANDU
    UserRole.BGN -> Measure.SRC_BGN
    UserRole.PARENT -> Measure.SRC_PARENT
}

/**
 * Estimasi KASAR kebutuhan energi & protein harian anak berdasarkan berat badan
 * terakhir dan usia. Hanya alat bantu isian; WAJIB diverifikasi ahli gizi.
 */
internal fun estimateNeeds(child: Child, latest: Measure?): Pair<Int, Int> {
    val months = ageMonths(child.birthDate) ?: 24
    val weight = latest?.weight?.toNum() ?: when {
        months < 12 -> 8f
        months < 36 -> 11f
        months < 72 -> 16f
        else -> 22f
    }
    val kcalPerKg = when {
        months < 12 -> 100
        months < 36 -> 95
        months < 72 -> 85
        else -> 70
    }
    val proteinPerKg = when {
        months < 12 -> 1.6f
        months < 36 -> 1.2f
        months < 72 -> 1.1f
        else -> 1.0f
    }
    return Pair((weight * kcalPerKg).roundToInt(), (weight * proteinPerKg).roundToInt())
}

/** Selisih berat dua pemeriksaan terakhir, dipakai menandai anak yang perlu perhatian. */
internal fun weightTrend(measures: List<Measure>): Float? {
    val a = measures.getOrNull(0)?.weight?.toNum() ?: return null
    val b = measures.getOrNull(1)?.weight?.toNum() ?: return null
    return a - b
}

/** Anak dianggap perlu perhatian bila TB/BB tidak ideal, berat turun/stagnan, atau statusnya bukan "Gizi baik". */
internal fun needsAttention(store: ServiceStore, child: Child): Boolean {
    val plan = store.loadPlan(child.id)
    if (plan != null && plan.status != "Gizi baik") return true
    val measures = store.loadMeasures(child.id)
    val latest = measures.firstOrNull()
    val eval = evaluateGrowth(child.birthDate, latest?.weight?.toNum(), latest?.height?.toNum())
    if (!eval.isIdeal) return true
    val t = weightTrend(measures) ?: return false
    return t <= 0f
}

// ------------------------------------------------------------------
// Daftar anak (sasaran / penerima manfaat)
// ------------------------------------------------------------------

@Composable
fun ChildListScreen(
    store: ServiceStore,
    children: List<Child>,
    role: UserRole,
    title: String,
    subtitle: String,
    onOpen: (Child) -> Unit,
    onAdd: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Semua") }
    val accent = roleColor(role)

    val filtered = children.filter { c ->
        val q = query.trim()
        val match = q.isBlank() || c.name.contains(q, true) || c.parent.contains(q, true)
        val byFilter = when (filter) {
            "Perlu perhatian" -> needsAttention(store, c)
            "Belum ada rencana" -> store.loadPlan(c.id) == null
            else -> true
        }
        match && byFilter
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text(subtitle, color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    HeaderIconButton(Icons.Default.PersonAdd, "Tambah anak", onAdd)
                }
                Spacer(Modifier.height(16.dp))
                Field("Cari", query, { query = it }, "Nama anak atau nama orang tua", leading = Icons.Default.Search)
                Spacer(Modifier.height(20.dp))
            }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Semua", "Perlu perhatian", "Belum ada rencana").forEach { opt ->
                    PillChip(opt, filter == opt, { filter = opt }, color = accent)
                }
            }
        }
        item {
            Text(
                "${filtered.size} anak ditampilkan",
                fontSize = 12.sp, color = Muted,
                modifier = Modifier.padding(horizontal = ScreenPad)
            )
        }
        items(filtered) { c -> ChildRow(store, c, accent, Modifier.padding(horizontal = ScreenPad)) { onOpen(c) } }
        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    Icons.Default.SearchOff, "Tidak ada anak yang cocok",
                    "Ubah kata kunci atau filter, atau daftarkan anak baru lewat tombol di kanan atas.",
                    tint = accent
                )
            }
        }
        item { SoftButton("Daftarkan Anak Baru", Modifier.padding(horizontal = ScreenPad), Icons.Default.PersonAdd, accent, onAdd) }
        item {
            InfoNote(
                "Data tersimpan di perangkat ini saja (prototipe). Pada versi sesungguhnya diperlukan server, " +
                    "akun resmi, dan persetujuan orang tua sebelum mencatat data anak.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }
}

@Composable
private fun ChildRow(store: ServiceStore, c: Child, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val measures = store.loadMeasures(c.id)
    val latest = measures.firstOrNull()
    val plan = store.loadPlan(c.id)
    val attention = needsAttention(store, c)
    AppCard(modifier, onClick = onClick, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChildAvatar(c.name, c.gender)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, maxLines = 1)
                Text("${ageText(c.birthDate)} • ${c.gender}", fontSize = 12.sp, color = Muted)
                Text("Wali: ${c.parent}", fontSize = 11.sp, color = Muted, maxLines = 1)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(latest?.let { "${it.weight} kg" } ?: "Belum ditimbang", accent)
            if (latest != null && latest.height.isNotBlank()) Tag("${latest.height} cm", Sky)
            if (plan != null) Tag(plan.status, if (plan.status == "Gizi baik") Green else Orange)
            if (attention && plan == null) Tag("Perlu perhatian", Orange)
        }
    }
}

// ------------------------------------------------------------------
// Rincian satu anak
// ------------------------------------------------------------------

@Composable
fun ChildDetailScreen(
    store: ServiceStore,
    child: Child,
    role: UserRole,
    officer: String,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var version by remember { mutableStateOf(0) }
    var showExam by remember { mutableStateOf(false) }
    var showPlan by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }

    val current = remember(version, child.id) { store.childById(child.id) ?: child }
    val measures = remember(version, child.id) { store.loadMeasures(child.id) }
    val vaccines = remember(version, child.id) { store.loadVaccines(child.id) }
    val plan = remember(version, child.id) { store.loadPlan(child.id) }
    val accent = roleColor(role)
    val canPlan = role == UserRole.BGN
    BackHandler(onBack = onBack)

    val tabs = listOf("Profil", "Pemeriksaan", "Imunisasi", "Gizi")

    Column(Modifier.fillMaxSize()) {
        ServiceHeader(
            current.name,
            "${ageText(current.birthDate)} • ${current.gender}",
            onBack,
            icon = Icons.Default.ChildCare
        ) {
            SegmentedTabs(tabs, tab, { tab = it }, onDark = true)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPad, end = ScreenPad, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                // ---------------- Profil ----------------
                0 -> {
                    item {
                        AppCard(radius = 24.dp, padding = PaddingValues(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChildAvatar(current.name, current.gender, size = 58.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(current.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                                    Text(ageText(current.birthDate), fontSize = 12.sp, color = Muted)
                                }
                                IconButton(onClick = { showEdit = true }) {
                                    Icon(Icons.Default.Edit, "Ubah data anak", tint = accent)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = Line)
                            Spacer(Modifier.height(8.dp))
                            KeyValue("Tanggal lahir", current.birthDate)
                            KeyValue("Jenis kelamin", current.gender)
                            KeyValue("Usia", "${ageText(current.birthDate)} (${ageShort(current.birthDate)})")
                            KeyValue("Orang tua / wali", current.parent)
                            KeyValue("Posyandu", current.posyandu)
                            if (current.note.isNotBlank()) KeyValue("Catatan", current.note)
                        }
                    }
                    item {
                        val latest = measures.firstOrNull()
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatBox("Berat terakhir", latest?.let { "${it.weight} kg" } ?: "-", Modifier.weight(1f).fillMaxHeight(), Icons.Default.MonitorWeight, Green)
                            StatBox("Tinggi terakhir", latest?.let { "${it.height} cm" } ?: "-", Modifier.weight(1f).fillMaxHeight(), Icons.Default.Straighten, Sky)
                            StatBox("Lingkar kepala", latest?.head?.takeIf { it.isNotBlank() }?.let { "$it cm" } ?: "-", Modifier.weight(1f).fillMaxHeight(), Icons.Default.Face, Violet)
                        }
                    }
                    item {
                        AppCard(radius = 22.dp) {
                            Text("Tren berat badan", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                            Text("${measures.size} pemeriksaan tercatat", fontSize = 11.sp, color = Muted)
                            Spacer(Modifier.height(8.dp))
                            GrowthChart(measures.mapNotNull { it.weight.toNum() }.reversed(), height = 150.dp)
                        }
                    }
                    if (plan != null) {
                        item { SectionHeader("Rencana gizi berlaku") }
                        item { NutritionPlanCard(plan) }
                    }
                    item {
                        GradientButton("Catat Hasil Pemeriksaan", icon = Icons.Default.AddCircle) { showExam = true }
                    }
                }

                // ---------------- Pemeriksaan ----------------
                1 -> {
                    item { GradientButton("Catat Hasil Pemeriksaan", icon = Icons.Default.AddCircle) { showExam = true } }
                    item { SectionHeader("Riwayat pemeriksaan") }
                    if (measures.isEmpty()) {
                        item {
                            EmptyState(
                                Icons.Default.MonitorWeight, "Belum ada pemeriksaan",
                                "Catat berat, tinggi, dan lingkar kepala anak saat kunjungan.", tint = accent
                            )
                        }
                    }
                    items(measures) { m -> ExamRow(m) }
                }

                // ---------------- Imunisasi ----------------
                2 -> {
                    val done = vaccines.count { it.status == "Sudah" }
                    item {
                        AppCard(radius = 22.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Default.Vaccines, Violet)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Kelengkapan imunisasi", fontSize = 12.sp, color = Muted)
                                    Text("$done dari ${vaccines.size} selesai", fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                                }
                                Text(
                                    "${if (vaccines.isEmpty()) 0 else done * 100 / vaccines.size}%",
                                    fontWeight = FontWeight.Bold, color = Violet, fontSize = 18.sp
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            SoftProgress(if (vaccines.isEmpty()) 0f else done.toFloat() / vaccines.size, Violet)
                        }
                    }
                    itemsIndexed(vaccines) { i, v ->
                        val c = when (v.status) { "Sudah" -> Green; "Terlewat" -> Red; else -> Orange }
                        AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(
                                    when (v.status) {
                                        "Sudah" -> Icons.Default.CheckCircle
                                        "Terlewat" -> Icons.Default.ErrorOutline
                                        else -> Icons.Default.Schedule
                                    }, c, size = 42.dp, iconSize = 20.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(v.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                                    Text("${v.dose} • ${v.date}", fontSize = 11.sp, color = Muted)
                                }
                                Tag(v.status, c)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Sudah", "Belum", "Terlewat").forEach { s ->
                                    PillChip(s, v.status == s, {
                                        val list = vaccines.toMutableList()
                                        list[i] = list[i].copy(
                                            status = s,
                                            date = if (s == "Sudah" && (list[i].date.isBlank() || list[i].date == "-")) todayId() else list[i].date
                                        )
                                        store.saveVaccines(child.id, list)
                                        version++
                                        onChanged()
                                    }, color = c)
                                }
                            }
                        }
                    }
                    item { InfoNote("Perubahan status imunisasi langsung terlihat pada akun orang tua anak ini.") }
                }

                // ---------------- Gizi ----------------
                else -> {
                    val latest = measures.firstOrNull()
                    val (eKcal, eProtein) = estimateNeeds(current, latest)
                    item {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BrandGradient).padding(18.dp)
                        ) {
                            Text("Estimasi kebutuhan harian", color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                            Text(
                                "Berdasar berat ${latest?.weight ?: "-"} kg & usia ${ageText(current.birthDate)}",
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text("$eKcal kkal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text("energi per hari", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("$eProtein g", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text("protein per hari", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    item {
                        InfoNote(
                            "Estimasi memakai perkiraan kasar per kilogram berat badan dan hanya alat bantu isian. " +
                                "Angka final wajib ditetapkan ahli gizi/tenaga kesehatan."
                        )
                    }
                    item { SectionHeader("Rencana gizi anak") }
                    if (plan == null) {
                        item {
                            EmptyState(
                                Icons.Default.Restaurant, "Belum ada rencana gizi",
                                if (canPlan) "Susun rencana pola makan dan pola hidup yang akan disiapkan orang tua di rumah."
                                else "Rencana gizi disusun oleh petugas Badan Gizi Nasional.",
                                tint = accent
                            )
                        }
                    } else {
                        item { NutritionPlanCard(plan) }
                    }
                    if (canPlan) {
                        item {
                            GradientButton(
                                if (plan == null) "Susun Rencana Gizi" else "Perbarui Rencana Gizi",
                                icon = Icons.Default.EditNote
                            ) { showPlan = true }
                        }
                        if (plan != null) {
                            item {
                                SoftButton("Hapus Rencana Gizi", icon = Icons.Default.DeleteOutline, color = Red) {
                                    store.deletePlan(child.id); version++; onChanged()
                                }
                            }
                        }
                    } else {
                        item {
                            InfoNote("Peran Posyandu dapat melihat rencana gizi, namun penyesuaian gizi dilakukan Badan Gizi Nasional.")
                        }
                    }
                }
            }
        }
    }

    if (showExam) {
        ExamDialog(
            child = current,
            role = role,
            officer = officer,
            onDismiss = { showExam = false },
            onSave = { m, vitA, pmt ->
                store.addMeasure(child.id, m)
                if (role == UserRole.POSYANDU) {
                    val visits = listOf(PosyanduVisit(m.date, m.weight, m.height, m.head, vitA, pmt, m.note)) + store.loadVisits(child.id)
                    store.saveVisits(child.id, visits)
                }
                version++
                onChanged()
                showExam = false
            }
        )
    }

    if (showPlan) {
        val latest = measures.firstOrNull()
        val (eKcal, eProtein) = estimateNeeds(current, latest)
        NutritionPlanDialog(
            child = current,
            current = plan,
            officer = officer,
            suggestKcal = eKcal,
            suggestProtein = eProtein,
            onDismiss = { showPlan = false },
            onSave = { p ->
                store.savePlan(child.id, p)
                version++
                onChanged()
                showPlan = false
            }
        )
    }

    if (showEdit) {
        ChildFormDialog(
            title = "Ubah Data Anak",
            existing = current,
            defaultParent = current.parent,
            askInitialMeasure = false,
            onDismiss = { showEdit = false },
            onSave = { name, birth, gender, parent, _, _, _ ->
                val list = store.loadChildren().map {
                    if (it.id == child.id) it.copy(name = name, birthDate = birth, gender = gender, parent = parent) else it
                }
                store.saveChildren(list)
                version++
                onChanged()
                showEdit = false
            }
        )
    }
}

@Composable
private fun ExamRow(m: Measure) {
    val srcColor = when (m.source) {
        Measure.SRC_POSYANDU -> Coral
        Measure.SRC_BGN -> Sky
        else -> Green
    }
    AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Default.MonitorWeight, srcColor, size = 42.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${m.weight} kg  •  ${m.height} cm", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Text(m.date, fontSize = 12.sp, color = Muted)
            }
            Tag(m.source, srcColor)
        }
        if (m.head.isNotBlank() || m.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            val extra = listOfNotNull(
                m.head.takeIf { it.isNotBlank() }?.let { "Lingkar kepala $it cm" },
                m.note.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            Text(extra, fontSize = 12.sp, color = Muted, lineHeight = 17.sp)
        }
    }
}

/** Kartu ringkas rencana gizi, dipakai petugas maupun orang tua. */
@Composable
fun NutritionPlanCard(plan: NutritionPlan, modifier: Modifier = Modifier) {
    val statusColor = when (plan.status) {
        "Gizi baik" -> Green
        "Gizi lebih" -> Orange
        "Berisiko stunting" -> Red
        else -> Coral
    }
    AppCard(modifier, radius = 22.dp, padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Default.Restaurant, statusColor)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Rencana gizi", fontSize = 11.sp, color = Muted)
                Text(plan.status, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
            }
            Tag(plan.date, statusColor)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
            StatBox("Energi / hari", "${plan.kcal} kkal", Modifier.weight(1f).fillMaxHeight(), Icons.Default.LocalFireDepartment, Coral)
            StatBox("Protein / hari", "${plan.protein} g", Modifier.weight(1f).fillMaxHeight(), Icons.Default.Egg, Green)
        }
        if (plan.mealPattern.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            HighlightBox(Icons.Default.RestaurantMenu, "Pola makan di rumah", plan.mealPattern, Green)
        }
        if (plan.lifePattern.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HighlightBox(Icons.AutoMirrored.Filled.DirectionsRun, "Pola hidup", plan.lifePattern, Sky)
        }
        if (plan.avoid.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HighlightBox(Icons.Default.NoFood, "Dibatasi / dihindari", plan.avoid, Red)
        }
        if (plan.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HighlightBox(Icons.AutoMirrored.Filled.StickyNote2, "Catatan petugas", plan.note, Violet)
        }
        Spacer(Modifier.height(10.dp))
        Text("Disusun oleh ${plan.officer}", fontSize = 11.sp, color = Muted)
    }
}

// ------------------------------------------------------------------
// Dialog
// ------------------------------------------------------------------

/**
 * Formulir anak: dipakai untuk "Tambah Anak" (orang tua & petugas) dan "Ubah Data Anak".
 * Mengembalikan (nama, tanggal lahir, jenis kelamin, orang tua, berat, tinggi, lingkar kepala).
 */
@Composable
fun ChildFormDialog(
    title: String = "Tambah Anak",
    existing: Child? = null,
    defaultParent: String = "",
    askInitialMeasure: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var birth by remember { mutableStateOf(existing?.birthDate ?: "") }
    var gender by remember { mutableStateOf(existing?.gender ?: "Perempuan") }
    var parent by remember { mutableStateOf(existing?.parent ?: defaultParent) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val liveEval = remember(birth, weight, height) {
        val wNum = weight.toNum()
        val hNum = height.toNum()
        if (birth.isNotBlank() && (wNum != null || hNum != null)) evaluateGrowth(birth, wNum, hNum) else null
    }

    FormDialog(
        title = title,
        subtitle = if (existing != null) "Perbarui data dasar anak" else "Lengkapi data dasar anak",
        icon = Icons.Default.ChildCare,
        onDismiss = onDismiss,
        onConfirm = {
            when {
                name.isBlank() -> error = "Nama anak wajib diisi."
                birth.isBlank() -> error = "Tanggal lahir wajib diisi."
                parent.isBlank() -> error = "Nama orang tua / wali wajib diisi."
                else -> onSave(name.trim(), normalizeIdDate(birth), gender, parent.trim(), weight.trim(), height.trim(), head.trim())
            }
        }
    ) {
        Field("Nama anak", name, { name = it; error = null }, "Nama lengkap", leading = Icons.Default.Person)
        DateField("Tanggal lahir", birth, { birth = it; error = null })
        Text("Jenis kelamin", fontSize = 12.sp, color = Muted)
        SegmentedTabs(
            listOf("Perempuan", "Laki-laki"),
            if (gender.startsWith("L", true)) 1 else 0,
            { gender = if (it == 1) "Laki-laki" else "Perempuan" }
        )
        Field("Orang tua / wali", parent, { parent = it; error = null }, "mis. Ibu Anisa", leading = Icons.Default.FamilyRestroom)
        if (askInitialMeasure) {
            Text("Pengukuran awal (opsional)", fontSize = 12.sp, color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it }, "11,2", keyboardType = KeyboardType.Decimal) }
                Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it }, "82,5", keyboardType = KeyboardType.Decimal) }
            }
            Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        }
        if (liveEval != null && !liveEval.isIdeal && liveEval.warningMessage != null) {
            HighlightBox(Icons.Default.Warning, liveEval.warningTitle ?: "Perhatian Tumbuh Kembang", liveEval.warningMessage, liveEval.tagColor)
        }
        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}

/** Formulir pencatatan hasil pemeriksaan oleh petugas. */
@Composable
fun ExamDialog(
    child: Child,
    role: UserRole,
    officer: String,
    onDismiss: () -> Unit,
    onSave: (Measure, Boolean, Boolean) -> Unit
) {
    var date by remember { mutableStateOf(todayId()) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var vitA by remember { mutableStateOf(false) }
    var pmt by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val isPosyandu = role == UserRole.POSYANDU

    val liveEval = remember(weight, height) {
        val wNum = weight.toNum()
        val hNum = height.toNum()
        if (wNum != null || hNum != null) evaluateGrowth(child.birthDate, wNum, hNum) else null
    }

    FormDialog(
        title = "Catat Pemeriksaan",
        subtitle = "${child.name} • ${ageText(child.birthDate)}",
        icon = Icons.Default.MedicalInformation,
        onDismiss = onDismiss,
        onConfirm = {
            if (weight.isBlank() || height.isBlank()) {
                error = "Berat dan tinggi badan wajib diisi."
            } else {
                val suffix = if (note.isBlank()) "" else " $note"
                onSave(
                    Measure(
                        normalizeIdDate(date), weight.trim(), height.trim(), head.trim(),
                        ("Dicatat oleh $officer.$suffix").trim(),
                        roleSource(role)
                    ),
                    vitA, pmt
                )
            }
        }
    ) {
        DateField("Tanggal pemeriksaan", date, { date = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it; error = null }, "11,2", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it; error = null }, "82,5", keyboardType = KeyboardType.Decimal) }
        }
        Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        if (isPosyandu) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Bg).padding(vertical = 4.dp)) {
                CheckRow("Mendapat vitamin A", vitA) { vitA = it }
                CheckRow("Mendapat PMT", pmt) { pmt = it }
            }
        }
        Field("Catatan petugas", note, { note = it }, "Opsional", singleLine = false, minLines = 2)
        if (liveEval != null && !liveEval.isIdeal && liveEval.warningMessage != null) {
            HighlightBox(Icons.Default.Warning, liveEval.warningTitle ?: "Perhatian Tumbuh Kembang", liveEval.warningMessage, liveEval.tagColor)
        }
        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}

/** Formulir penyesuaian gizi anak — khusus Badan Gizi Nasional. */
@Composable
fun NutritionPlanDialog(
    child: Child,
    current: NutritionPlan?,
    officer: String,
    suggestKcal: Int,
    suggestProtein: Int,
    onDismiss: () -> Unit,
    onSave: (NutritionPlan) -> Unit
) {
    var status by remember { mutableStateOf(current?.status ?: giziStatusOptions.first()) }
    var kcal by remember { mutableStateOf(current?.kcal?.toString() ?: suggestKcal.toString()) }
    var protein by remember { mutableStateOf(current?.protein?.toString() ?: suggestProtein.toString()) }
    var meal by remember { mutableStateOf(current?.mealPattern ?: "") }
    var life by remember { mutableStateOf(current?.lifePattern ?: "") }
    var avoid by remember { mutableStateOf(current?.avoid ?: "") }
    var note by remember { mutableStateOf(current?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    FormDialog(
        title = if (current == null) "Susun Rencana Gizi" else "Perbarui Rencana Gizi",
        subtitle = "${child.name} • ${ageText(child.birthDate)}",
        icon = Icons.Default.Restaurant,
        onDismiss = onDismiss,
        onConfirm = {
            val k = kcal.trim().toIntOrNull()
            val p = protein.trim().toIntOrNull()
            when {
                k == null || p == null -> error = "Energi dan protein harus berupa angka."
                meal.isBlank() -> error = "Isi pola makan yang perlu disiapkan orang tua."
                else -> onSave(NutritionPlan(todayId(), officer, status, k, p, meal.trim(), life.trim(), avoid.trim(), note.trim()))
            }
        }
    ) {
        Text("Status gizi anak", fontSize = 12.sp, color = Muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            giziStatusOptions.forEach { s -> PillChip(s, status == s, { status = s }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Energi (kkal/hari)", kcal, { kcal = it; error = null }, "$suggestKcal", keyboardType = KeyboardType.Number) }
            Box(Modifier.weight(1f)) { Field("Protein (g/hari)", protein, { protein = it; error = null }, "$suggestProtein", keyboardType = KeyboardType.Number) }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Pale)
                .clickable { kcal = suggestKcal.toString(); protein = suggestProtein.toString() }
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AutoFixHigh, null, tint = GreenDark, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Gunakan estimasi aplikasi ($suggestKcal kkal • $suggestProtein g)",
                fontSize = 12.sp, color = GreenDark, fontWeight = FontWeight.SemiBold
            )
        }
        Field(
            "Pola makan yang disiapkan orang tua", meal, { meal = it; error = null },
            "mis. 3x makan utama + 2x selingan; tambahkan telur/ikan tiap hari; buah 2 porsi",
            singleLine = false, minLines = 3
        )
        Field(
            "Pola hidup", life, { life = it },
            "mis. tidur 10–12 jam, main aktif 60 menit/hari, cuci tangan sebelum makan",
            singleLine = false, minLines = 3
        )
        Field("Dibatasi / dihindari", avoid, { avoid = it }, "mis. minuman manis kemasan, gorengan berlebih", singleLine = false, minLines = 2)
        Field("Catatan untuk orang tua", note, { note = it }, "Opsional", singleLine = false, minLines = 2)
        InfoNote("Rencana ini akan tampil pada akun orang tua anak sebagai panduan harian.")
        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}

// ------------------------------------------------------------------
// Profil akun petugas
// ------------------------------------------------------------------

@Composable
fun AdminAccountScreen(role: UserRole, name: String, childCount: Int, examCount: Int, onLogout: () -> Unit) {
    val accent = roleColor(role)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GradientHeader(overlap = 44.dp) {
                Text("Profil Petugas", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = .22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (role == UserRole.POSYANDU) Icons.Default.LocalHospital else Icons.Default.AccountBalance,
                            null, tint = Color.White, modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(role.label, color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(vertical = 16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$childCount", fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                            Text("Anak dibina", fontSize = 11.sp, color = Muted)
                        }
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$examCount", fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                            Text("Catatan tersimpan", fontSize = 11.sp, color = Muted)
                        }
                    }
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad)) {
                Text("Kewenangan akun", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                val rights = if (role == UserRole.POSYANDU) listOf(
                    "Mendaftarkan anak sebagai sasaran posyandu",
                    "Mencatat berat, tinggi, dan lingkar kepala saat pemeriksaan",
                    "Memperbarui status imunisasi, vitamin A, dan PMT",
                    "Mengatur jadwal kegiatan posyandu"
                ) else listOf(
                    "Mendaftarkan dan mencatat pemeriksaan anak penerima MBG",
                    "Menyesuaikan kebutuhan gizi tiap anak",
                    "Menyusun pola makan & pola hidup untuk disiapkan orang tua",
                    "Mengelola menu MBG mingguan"
                )
                rights.forEach { r ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.CheckCircle, null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(r, fontSize = 12.sp, color = Ink, lineHeight = 18.sp)
                    }
                }
            }
        }
        item {
            InfoNote(
                "Prototipe: semua data tersimpan lokal di perangkat ini dan tidak dikirim ke server mana pun.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
        item { SoftButton("Keluar dari akun", Modifier.padding(horizontal = ScreenPad), Icons.AutoMirrored.Filled.Logout, Red, onLogout) }
    }
}
