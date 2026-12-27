package com.sehatkeluarga.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private val posyanduNav = listOf(
    NavItem("Beranda", Icons.Default.Home, "Beranda"),
    NavItem("Sasaran", Icons.Default.Groups, "Sasaran"),
    NavItem("Kegiatan", Icons.AutoMirrored.Filled.EventNote, "Kegiatan"),
    NavItem("Profil", Icons.Default.Person, "Profil")
)

/**
 * Dashboard untuk pihak Posyandu: mendata sasaran, mencatat hasil pemeriksaan
 * anak saat kunjungan, memperbarui imunisasi, dan mengatur jadwal kegiatan.
 */
@Composable
fun PosyanduAdminApp(store: ServiceStore, officer: String, onLogout: () -> Unit) {
    var page by remember { mutableStateOf("Beranda") }
    var version by remember { mutableStateOf(0) }
    var openChild by remember { mutableStateOf<Child?>(null) }
    var showAddChild by remember { mutableStateOf(false) }
    val children = remember(version) { store.loadChildren() }

    if (showAddChild) {
        BackHandler { showAddChild = false }
    } else if (openChild != null) {
        BackHandler { openChild = null }
    } else if (page != "Beranda") {
        BackHandler { page = "Beranda" }
    }

    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { AppBottomBar(posyanduNav, page) { page = it; openChild = null } }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = page to openChild?.id,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "posyanduPage"
            ) { (current, childId) ->
                val child = childId?.let { id -> children.firstOrNull { it.id == id } }
                when {
                    child != null -> ChildDetailScreen(
                        store, child, UserRole.POSYANDU, officer,
                        onBack = { openChild = null },
                        onChanged = { version++ }
                    )
                    current == "Sasaran" -> ChildListScreen(
                        store, children, UserRole.POSYANDU,
                        "Data Anak", "Sasaran ${store.posyanduInfo.name}",
                        onOpen = { openChild = it },
                        onAdd = { showAddChild = true }
                    )
                    current == "Kegiatan" -> PosyanduEventsScreen(store)
                    current == "Profil" -> AdminAccountScreen(
                        UserRole.POSYANDU, officer, children.size,
                        children.sumOf { store.loadMeasures(it.id).size },
                        onLogout
                    )
                    else -> PosyanduHomeScreen(
                        store, officer, children,
                        onOpenChild = { openChild = it },
                        onPage = { page = it },
                        onAddChild = { showAddChild = true }
                    )
                }
            }
            StatusBarScrim()
        }
    }

    if (showAddChild) {
        ChildFormDialog(
            title = "Daftarkan Anak",
            onDismiss = { showAddChild = false },
            onSave = { name, birth, gender, parent, w, h, head ->
                store.addChild(name, birth, gender, parent, store.posyanduInfo.name, w, h, head, Measure.SRC_POSYANDU)
                version++
                showAddChild = false
            }
        )
    }
}

// ------------------------------------------------------------------
// Beranda petugas
// ------------------------------------------------------------------

@Composable
private fun PosyanduHomeScreen(
    store: ServiceStore,
    officer: String,
    children: List<Child>,
    onOpenChild: (Child) -> Unit,
    onPage: (String) -> Unit,
    onAddChild: () -> Unit
) {
    val info = store.posyanduInfo
    val thisMonth = children.sumOf { c -> store.loadMeasures(c.id).count { inCurrentMonth(it.date) } }
    val attention = children.filter { needsAttention(store, it) }
    val incomplete = children.count { c -> store.loadVaccines(c.id).any { it.status != "Sudah" } }
    val recent = children
        .flatMap { c -> store.loadMeasures(c.id).map { c to it } }
        .sortedByDescending { parseIdDate(it.second.date)?.timeInMillis ?: 0L }
        .take(5)
    val nextEvent = store.loadEvents().firstOrNull()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GradientHeader(overlap = 40.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mode Posyandu", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                        Text(officer, color = Color.White, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                        Text(info.name, color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                    }
                    HeaderIconButton(Icons.Default.PersonAdd, "Daftarkan anak", onAddChild)
                }
                Spacer(Modifier.height(18.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${children.size}", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
                            Text("Sasaran", fontSize = 11.sp, color = Muted)
                        }
                        Box(Modifier.width(1.dp).height(30.dp).background(Line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$thisMonth", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
                            Text("Diperiksa bln ini", fontSize = 11.sp, color = Muted)
                        }
                        Box(Modifier.width(1.dp).height(30.dp).background(Line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${attention.size}", fontWeight = FontWeight.Bold, color = if (attention.isEmpty()) Ink else Orange, fontSize = 18.sp)
                            Text("Perlu perhatian", fontSize = 11.sp, color = Muted)
                        }
                    }
                }
            }
        }

        if (nextEvent != null) {
            item {
                AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onPage("Kegiatan") }, radius = 22.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.EventAvailable, Coral)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Kegiatan berikutnya", fontSize = 11.sp, color = Muted)
                            Text(nextEvent.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, maxLines = 2)
                            Text("${nextEvent.date} • ${nextEvent.time} • ${nextEvent.place}", fontSize = 11.sp, color = Muted)
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickService("Catat Pemeriksaan", "Pilih anak lalu ukur", Icons.Default.MedicalInformation, Coral, Modifier.weight(1f).fillMaxHeight()) { onPage("Sasaran") }
                QuickService("Imunisasi", "$incomplete anak belum lengkap", Icons.Default.Vaccines, Violet, Modifier.weight(1f).fillMaxHeight()) { onPage("Sasaran") }
            }
        }

        if (attention.isNotEmpty()) {
            item { SectionHeader("Perlu perhatian", Modifier.padding(horizontal = ScreenPad), action = "Lihat semua") { onPage("Sasaran") } }
            items(attention.take(3)) { c ->
                val m = store.loadMeasures(c.id)
                val trend = weightTrend(m)
                AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onOpenChild(c) }, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChildAvatar(c.name, c.gender, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                            Text(
                                when {
                                    trend == null -> "Data pengukuran belum cukup"
                                    trend < 0f -> "Berat turun ${kotlin.math.abs(trend).fmt1()} kg dari bulan lalu"
                                    trend == 0f -> "Berat tidak naik dari bulan lalu"
                                    else -> store.loadPlan(c.id)?.status ?: "Perlu ditinjau"
                                },
                                fontSize = 11.sp, color = Orange
                            )
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Muted)
                    }
                }
            }
        }

        item { SectionHeader("Pemeriksaan terbaru", Modifier.padding(horizontal = ScreenPad)) }
        if (recent.isEmpty()) {
            item {
                EmptyState(
                    Icons.Default.MonitorWeight, "Belum ada pemeriksaan",
                    "Mulai dengan memilih anak pada tab Sasaran.", tint = Coral
                )
            }
        }
        items(recent) { pair ->
            val c = pair.first
            val m = pair.second
            AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onOpenChild(c) }, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChildAvatar(c.name, c.gender, size = 42.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text("${m.weight} kg • ${m.height} cm • ${m.date}", fontSize = 11.sp, color = Muted)
                    }
                    Tag(m.source, if (m.source == Measure.SRC_PARENT) Green else Coral)
                }
            }
        }

        item {
            InfoNote(
                "Hasil yang dicatat di sini langsung tampil pada akun orang tua anak tersebut.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }
}

/** True bila tanggal berada pada bulan & tahun berjalan. */
private fun inCurrentMonth(date: String): Boolean {
    val c = parseIdDate(date) ?: return false
    val now = Calendar.getInstance()
    return c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.MONTH) == now.get(Calendar.MONTH)
}

// ------------------------------------------------------------------
// Kegiatan posyandu
// ------------------------------------------------------------------

@Composable
private fun PosyanduEventsScreen(store: ServiceStore) {
    var events by remember { mutableStateOf(store.loadEvents()) }
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Kegiatan", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text("Jadwal layanan ${store.posyanduInfo.name}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    HeaderIconButton(Icons.Default.Add, "Tambah kegiatan") { showAdd = true }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        itemsIndexed(events) { idx, e ->
            val parts = e.date.split(" ")
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (idx == 0) BrandGradient else Brush.linearGradient(listOf(Pale, Pale))),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val col = if (idx == 0) Color.White else GreenDark
                        Text(parts.getOrElse(0) { "-" }, color = col, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(parts.getOrElse(1) { "" }, color = col, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text("${e.time} • ${e.place}", fontSize = 11.sp, color = Muted)
                    }
                    IconButton(onClick = {
                        events = events.toMutableList().also { it.removeAt(idx) }
                        store.saveEvents(events)
                    }) { Icon(Icons.Default.DeleteOutline, "Hapus kegiatan", tint = Muted) }
                }
            }
        }
        item { SoftButton("Tambah Kegiatan", Modifier.padding(horizontal = ScreenPad), Icons.Default.Add, Coral) { showAdd = true } }
        item {
            InfoNote(
                "Jadwal ini tampil pada halaman Posyandu milik orang tua.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }

    if (showAdd) {
        AddEventDialog(
            place = store.posyanduInfo.area,
            onDismiss = { showAdd = false },
            onSave = { e ->
                events = events + e
                store.saveEvents(events)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddEventDialog(place: String, onDismiss: () -> Unit, onSave: (PosyanduEvent) -> Unit) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayId()) }
    var time by remember { mutableStateOf("08.00") }
    var where by remember { mutableStateOf(place) }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(
        title = "Tambah Kegiatan",
        icon = Icons.Default.EventNote,
        onDismiss = onDismiss,
        onConfirm = {
            if (title.isBlank()) error = "Nama kegiatan wajib diisi."
            else onSave(PosyanduEvent(title.trim(), normalizeIdDate(date), time.trim(), where.trim(), false))
        }
    ) {
        Field("Nama kegiatan", title, { title = it; error = null }, "mis. Penimbangan bulanan", leading = Icons.Default.EventNote)
        DateField("Tanggal", date, { date = it })
        Field("Jam", time, { time = it }, "08.00", leading = Icons.Default.Schedule)
        Field("Tempat", where, { where = it }, "Balai RW", leading = Icons.Default.Place)
        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}
