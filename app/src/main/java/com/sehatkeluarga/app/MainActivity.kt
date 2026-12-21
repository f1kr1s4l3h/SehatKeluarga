package com.sehatkeluarga.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Layar tampil penuh hingga ke bawah status bar agar header gradien terlihat menyatu.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent { SehatKeluargaApp(this) }
    }
}

private val parentNav = listOf(
    NavItem("Beranda", Icons.Default.Home, "Beranda"),
    NavItem("Pertumbuhan", Icons.AutoMirrored.Filled.ShowChart, "Tumbuh"),
    NavItem("Imunisasi", Icons.Default.Vaccines, "Imunisasi"),
    NavItem("Layanan", Icons.Default.GridView, "Layanan"),
    NavItem("Profil", Icons.Default.Person, "Profil")
)

/**
 * Titik masuk aplikasi. Setelah login, tampilan ditentukan oleh peran:
 * orang tua, pihak Posyandu, atau Badan Gizi Nasional.
 */
@Composable
fun SehatKeluargaApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("sehatkeluarga", Context.MODE_PRIVATE) }
    val store = remember { ServiceStore(prefs) }
    var session by remember { mutableStateOf(store.session) }

    val logout = {
        store.logout()
        session = session.copy(loggedIn = false)
    }

    SehatTheme {
        when {
            !session.loggedIn -> AuthScreen { role, name ->
                val s = Session(true, role, name)
                store.session = s
                session = s
            }
            session.role == UserRole.POSYANDU -> PosyanduAdminApp(store, session.name, logout)
            session.role == UserRole.BGN -> BgnAdminApp(store, session.name, logout)
            else -> ParentApp(store, session.name, logout)
        }
    }
}

// ==================================================================
// Aplikasi untuk orang tua
// ==================================================================

@Composable
private fun ParentApp(store: ServiceStore, parentName: String, onLogout: () -> Unit) {
    var page by remember { mutableStateOf("Beranda") }
    var servicePage by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddChild by remember { mutableStateOf(false) }
    var activeId by remember { mutableStateOf(store.activeChildId) }

    val children = remember(version, parentName) { store.childrenOf(parentName) }
    val child = children.firstOrNull { it.id == activeId } ?: children.firstOrNull()
    val measures = remember(version, child?.id) { child?.let { store.loadMeasures(it.id) } ?: emptyList() }
    val vaccines = remember(version, child?.id) { child?.let { store.loadVaccines(it.id) } ?: emptyList() }
    val plan = remember(version, child?.id) { child?.let { store.loadPlan(it.id) } }

    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(parentNav, page) { id ->
                page = id
                if (id == "Layanan") servicePage = null
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (child == null) {
                NoChildScreen(parentName, onAddChild = { showAddChild = true }, onLogout = onLogout)
            } else {
                AnimatedContent(
                    targetState = page to servicePage,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "page"
                ) { (current, service) ->
                    when (current) {
                        "Beranda" -> HomeScreen(
                            parentName, child, children, measures, vaccines, plan,
                            onAdd = { showAdd = true },
                            onPage = { page = it },
                            onService = { page = "Layanan"; servicePage = it },
                            onSwitchChild = { c -> activeId = c.id; store.activeChildId = c.id }
                        )
                        "Pertumbuhan" -> GrowthScreen(child, measures, onAdd = { showAdd = true })
                        "Imunisasi" -> VaccineScreen(vaccines) { idx, status ->
                            val list = vaccines.toMutableList()
                            list[idx] = list[idx].copy(
                                status = status,
                                date = if (list[idx].date.isBlank() || list[idx].date == "-") todayId() else list[idx].date
                            )
                            store.saveVaccines(child.id, list)
                            version++
                        }
                        "Layanan" -> when (service) {
                            "Posyandu" -> PosyanduScreen(
                                store, child,
                                onAddMeasure = { m -> store.addMeasure(child.id, m); version++ },
                                onBack = { servicePage = null }
                            )
                            "MBG" -> MbgScreen(store, child, plan, onBack = { servicePage = null })
                            else -> ServiceHubScreen(onOpen = { servicePage = it })
                        }
                        else -> ProfileScreen(
                            child, parentName, children, measures.size,
                            vaccines.count { it.status == "Sudah" }, vaccines.size, plan,
                            onPage = { page = it },
                            onService = { page = "Layanan"; servicePage = it },
                            onSwitchChild = { c -> activeId = c.id; store.activeChildId = c.id },
                            onAddChild = { showAddChild = true },
                            onLogout = onLogout
                        )
                    }
                }
            }
            StatusBarScrim()

            if (showAdd && child != null) {
                AddMeasurementDialog(child, onDismiss = { showAdd = false }, onSave = { m ->
                    store.addMeasure(child.id, m)
                    version++
                    showAdd = false
                })
            }
            if (showAddChild) {
                ChildFormDialog(
                    title = "Tambah Anak",
                    defaultParent = parentName,
                    onDismiss = { showAddChild = false },
                    onSave = { name, birth, gender, parent, w, h, head ->
                        val created = store.addChild(name, birth, gender, parent, store.posyanduInfo.name, w, h, head, Measure.SRC_PARENT)
                        activeId = created.id
                        store.activeChildId = created.id
                        version++
                        showAddChild = false
                    }
                )
            }
        }
    }
}

/** Ditampilkan bila akun orang tua belum memiliki data anak. */
@Composable
private fun NoChildScreen(parentName: String, onAddChild: () -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader {
            Text("Halo, $parentName", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("Mulai dengan menambahkan data anak Anda.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
            Spacer(Modifier.height(26.dp))
        }
        Spacer(Modifier.height(18.dp))
        EmptyState(
            Icons.Default.ChildCare, "Belum ada data anak",
            "Tambahkan nama, tanggal lahir, jenis kelamin, serta berat, tinggi, dan lingkar kepala anak " +
                "agar pemantauan tumbuh kembang bisa dimulai."
        )
        GradientButton("Tambah Anak", Modifier.padding(horizontal = ScreenPad), Icons.Default.Add, onAddChild)
        Spacer(Modifier.height(12.dp))
        SoftButton("Keluar dari akun", Modifier.padding(horizontal = ScreenPad), Icons.AutoMirrored.Filled.Logout, Red, onLogout)
    }
}

// ------------------------------------------------------------------
// Utilitas tampilan
// ------------------------------------------------------------------

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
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

private fun statusColor(status: String) = when (status) { "Sudah" -> Green; "Terlewat" -> Red; else -> Orange }

// ------------------------------------------------------------------
// Beranda
// ------------------------------------------------------------------

@Composable
fun HomeScreen(
    parent: String,
    child: Child,
    children: List<Child>,
    measures: List<Measure>,
    vaccines: List<Vaccine>,
    plan: NutritionPlan?,
    onAdd: () -> Unit,
    onPage: (String) -> Unit,
    onService: (String) -> Unit = {},
    onSwitchChild: (Child) -> Unit = {}
) {
    val latest = measures.firstOrNull()
    val nextVaccine = vaccines.firstOrNull { it.status != "Sudah" }
    val weights = measures.mapNotNull { it.weight.toNum() }.reversed()
    val eval = evaluateGrowth(child.birthDate, latest?.weight?.toNum(), latest?.height?.toNum())

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader(overlap = 64.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${greeting()},", color = Color.White.copy(alpha = .85f), fontSize = 14.sp)
                        Text(parent, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    }
                    HeaderIconButton(Icons.Default.NotificationsNone, "Notifikasi") {}
                }
                if (children.size > 1) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        children.forEach { c ->
                            val active = c.id == child.id
                            Text(
                                c.name,
                                color = if (active) GreenDark else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) Color.White else Color.White.copy(alpha = .18f))
                                    .clickable { onSwitchChild(c) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                // Kartu anak yang "mengambang" di atas header
                AppCard(onClick = { onPage("Profil") }, radius = 26.dp, padding = PaddingValues(18.dp), elevation = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFFD6C9), Color(0xFFFFB199)))),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ChildCare, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Anak yang dipantau", fontSize = 11.sp, color = Muted)
                            Text(child.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                            Text("${ageText(child.birthDate)} • ${child.gender}", fontSize = 12.sp, color = Muted)
                        }
                        Tag(plan?.status ?: "Terpantau", if (plan == null || plan.status == "Gizi baik") Green else Orange)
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
            Column(Modifier.padding(horizontal = ScreenPad)) {
                SectionHeader("Kondisi ${child.name} saat ini")
                Text("Pembaruan terakhir • ${latest?.date ?: "-"}", color = Muted, fontSize = 12.sp)
            }
        }

        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val wTrend = when (eval.weightStatus) {
                    MetricStatus.TOO_HIGH -> "Di atas ideal"
                    MetricStatus.TOO_LOW -> "Di bawah ideal"
                    MetricStatus.IDEAL -> delta(measures, { it.weight }, "kg")
                }
                val wColor = when (eval.weightStatus) {
                    MetricStatus.TOO_HIGH -> Coral
                    MetricStatus.TOO_LOW -> Orange
                    MetricStatus.IDEAL -> Green
                }
                MetricCard("Berat badan", latest?.weight ?: "-", "kg", wTrend, Icons.Default.MonitorWeight, wColor, Modifier.weight(1f).fillMaxHeight())

                val hTrend = when (eval.heightStatus) {
                    MetricStatus.TOO_HIGH -> "Di atas ideal"
                    MetricStatus.TOO_LOW -> "Di bawah ideal"
                    MetricStatus.IDEAL -> delta(measures, { it.height }, "cm")
                }
                val hColor = when (eval.heightStatus) {
                    MetricStatus.TOO_HIGH -> Sky
                    MetricStatus.TOO_LOW -> Orange
                    MetricStatus.IDEAL -> Sky
                }
                MetricCard("Tinggi badan", latest?.height ?: "-", "cm", hTrend, Icons.Default.Straighten, hColor, Modifier.weight(1f).fillMaxHeight())
            }
        }

        if (eval.warningMessage != null) {
            item {
                WarningBanner(
                    title = eval.warningTitle ?: "Peringatan Tumbuh Kembang",
                    message = eval.warningMessage,
                    color = eval.tagColor,
                    modifier = Modifier.padding(horizontal = ScreenPad)
                )
            }
        }

        item { StatusGiziCard(plan, eval, Modifier.padding(horizontal = ScreenPad)) { onService("MBG") } }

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
                            Text(nextVaccine.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarMonth, null, tint = Muted, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(nextVaccine.dose, fontSize = 12.sp, color = Muted)
                            }
                        }
                        Tag(nextVaccine.status, statusColor(nextVaccine.status))
                    }
                }
            }
        }

        item { SectionHeader("Layanan cepat", Modifier.padding(horizontal = ScreenPad), action = "Semua") { onPage("Layanan") } }
        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickService("Posyandu", "Jadwal & kunjungan", Icons.Default.LocalHospital, Coral, Modifier.weight(1f).fillMaxHeight()) { onService("Posyandu") }
                QuickService("MBG", "Menu & rencana gizi", Icons.Default.Restaurant, Orange, Modifier.weight(1f).fillMaxHeight()) { onService("MBG") }
            }
        }
        item { GradientButton("Tambah Pemeriksaan", Modifier.padding(horizontal = ScreenPad), icon = Icons.Default.Add, onClick = onAdd) }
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

/**
 * Kartu status gizi. Bila Badan Gizi Nasional sudah menyusun rencana, kartu
 * menampilkan status & target harian; bila belum, tampil skala ilustrasi.
 */
@Composable
private fun StatusGiziCard(plan: NutritionPlan?, eval: GrowthEvaluation, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    AppCard(modifier, onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                if (plan == null) (if (eval.isIdeal) Icons.Default.Favorite else Icons.Default.Warning) else Icons.Default.Restaurant,
                if (plan == null) eval.tagColor else (if (plan.status == "Gizi baik") Green else Orange),
                size = 38.dp, iconSize = 20.dp, radius = 12.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Status gizi", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Text(
                    if (plan == null) "Berat menurut umur (antropometri)" else "Ditetapkan ${plan.officer}",
                    fontSize = 11.sp, color = Muted, maxLines = 1
                )
            }
            Tag(plan?.status ?: eval.statusTag, if (plan == null) eval.tagColor else (if (plan.status == "Gizi baik") Green else Orange))
        }
        if (plan != null) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                StatBox("Energi / hari", "${plan.kcal} kkal", Modifier.weight(1f).fillMaxHeight(), Icons.Default.LocalFireDepartment, Coral)
                StatBox("Protein / hari", "${plan.protein} g", Modifier.weight(1f).fillMaxHeight(), Icons.Default.Egg, Green)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Lihat panduan pola makan & pola hidup", fontSize = 12.sp, color = Green, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.ChevronRight, null, tint = Green, modifier = Modifier.size(16.dp))
            }
        } else {
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp)) {
                Row(Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Orange.copy(alpha = .75f)))
                    Box(Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Green))
                    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Coral.copy(alpha = .75f)))
                }
                Box(
                    Modifier
                        .offset(x = this.maxWidth * eval.sliderPosition - 11.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(5.dp, eval.tagColor, CircleShape)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "Kurang",
                    fontSize = 11.sp,
                    color = if (eval.weightStatus == MetricStatus.TOO_LOW || eval.heightStatus == MetricStatus.TOO_LOW) Orange else Muted,
                    fontWeight = if (eval.weightStatus == MetricStatus.TOO_LOW || eval.heightStatus == MetricStatus.TOO_LOW) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Baik",
                    fontSize = 11.sp,
                    color = if (eval.isIdeal) GreenDark else Muted,
                    fontWeight = if (eval.isIdeal) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1.4f),
                    textAlign = TextAlign.Center
                )
                Text(
                    "Lebih",
                    fontSize = 11.sp,
                    color = if (eval.weightStatus == MetricStatus.TOO_HIGH) Coral else Muted,
                    fontWeight = if (eval.weightStatus == MetricStatus.TOO_HIGH) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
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
fun GrowthScreen(child: Child, measures: List<Measure>, onAdd: () -> Unit = {}) {
    var type by remember { mutableStateOf(0) } // 0 = berat, 1 = tinggi
    var period by remember { mutableStateOf("6 bulan") }
    val take = when (period) { "3 bulan" -> 3; "6 bulan" -> 6; else -> 12 }
    val shown = measures.take(take)
    val isWeight = type == 0
    val values = shown.mapNotNull { (if (isWeight) it.weight else it.height).toNum() }.reversed()
    val unit = if (isWeight) "kg" else "cm"
    val color = if (isWeight) Green else Sky
    val change = delta(measures, { if (isWeight) it.weight else it.height }, unit)
    val latest = measures.firstOrNull()
    val eval = evaluateGrowth(child.birthDate, latest?.weight?.toNum(), latest?.height?.toNum())

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Grafik Pertumbuhan", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text("Pantau berat & tinggi badan dari waktu ke waktu", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    HeaderIconButton(Icons.Default.Add, "Tambah pemeriksaan", onAdd)
                }
                Spacer(Modifier.height(18.dp))
                SegmentedTabs(listOf("Berat badan", "Tinggi badan"), type, { type = it }, onDark = true)
                Spacer(Modifier.height(24.dp))
            }
        }
        item {
            Row(Modifier.padding(horizontal = ScreenPad), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3 bulan", "6 bulan", "1 tahun").forEach { t -> PillChip(t, period == t, { period = t }) }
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
                GrowthChart(values, color = color, height = 190.dp)
                DateRange(shown)
            }
        }
        if (eval.warningMessage != null) {
            item {
                WarningBanner(
                    title = eval.warningTitle ?: "Peringatan Tumbuh Kembang",
                    message = eval.warningMessage,
                    color = eval.tagColor,
                    modifier = Modifier.padding(horizontal = ScreenPad)
                )
            }
        }
        item {
            InfoNote(
                "Grafik ilustrasi pemantauan. Interpretasi status pertumbuhan perlu standar WHO dan tenaga kesehatan.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
        item { SectionHeader("Riwayat pengukuran", Modifier.padding(horizontal = ScreenPad)) }
        if (measures.isEmpty()) {
            item {
                EmptyState(
                    Icons.Default.MonitorWeight, "Belum ada pengukuran",
                    "Tambahkan pemeriksaan pertama, atau tunggu hasil penimbangan dari Posyandu."
                )
            }
        }
        items(measures) { m -> MeasureRow(m, Modifier.padding(horizontal = ScreenPad)) }
    }
}

@Composable
private fun MeasureRow(m: Measure, modifier: Modifier = Modifier) {
    val parts = m.date.split(" ")
    val srcColor = when (m.source) {
        Measure.SRC_POSYANDU -> Coral
        Measure.SRC_BGN -> Sky
        else -> Green
    }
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
            }
            Tag(m.source, srcColor)
        }
    }
}

// ------------------------------------------------------------------
// Imunisasi
// ------------------------------------------------------------------

@Composable
fun VaccineScreen(vaccines: List<Vaccine>, onStatus: (Int, String) -> Unit) {
    var filter by remember { mutableStateOf("Semua") }
    val filtered = vaccines.withIndex().filter { filter == "Semua" || it.value.status == filter }
    val done = vaccines.count { it.status == "Sudah" }
    val progress = if (vaccines.isEmpty()) 0f else done.toFloat() / vaccines.size

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GradientHeader {
                Text("Imunisasi", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text("Jadwal & riwayat vaksin anak", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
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
        items(filtered) { indexed ->
            val i = indexed.index; val v = indexed.value
            val c = statusColor(v.status)
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        when (v.status) { "Sudah" -> Icons.Default.CheckCircle; "Terlewat" -> Icons.Default.ErrorOutline; else -> Icons.Default.Schedule },
                        c, size = 44.dp, iconSize = 22.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(v.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                        Text("${v.dose} • ${v.date}", fontSize = 12.sp, color = Muted)
                    }
                    Tag(v.status, c)
                }
                if (v.status != "Sudah") {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Pale)
                            .clickable { onStatus(i, "Sudah") }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, null, tint = GreenDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tandai sudah diimunisasi", fontSize = 12.sp, color = GreenDark, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text("Tidak ada imunisasi dengan status \"$filter\".", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
        }
        item {
            InfoNote("Jadwal pada aplikasi adalah contoh. Konfirmasi jadwal imunisasi dengan fasilitas kesehatan.", Modifier.padding(horizontal = ScreenPad))
        }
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
    child: Child,
    parent: String,
    children: List<Child>,
    count: Int,
    done: Int,
    total: Int,
    plan: NutritionPlan?,
    onPage: (String) -> Unit,
    onService: (String) -> Unit,
    onSwitchChild: (Child) -> Unit,
    onAddChild: () -> Unit,
    onLogout: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader(overlap = 44.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Profil Anak", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    HeaderIconButton(Icons.Default.PersonAdd, "Tambah anak", onAddChild)
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = .25f)).padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFFFD6C9), Color(0xFFFFB199)))),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.ChildCare, null, tint = Color.White, modifier = Modifier.size(50.dp)) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(child.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("${ageText(child.birthDate)} • ${child.gender}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(vertical = 16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniStat("Pemeriksaan", "$count", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Imunisasi", "$done/$total", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Usia", ageShort(child.birthDate), Modifier.weight(1f))
                    }
                }
            }
        }

        if (children.size > 1) {
            item { SectionHeader("Anak lain", Modifier.padding(horizontal = ScreenPad)) }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    children.forEach { c -> PillChip(c.name, c.id == child.id, { onSwitchChild(c) }) }
                }
            }
        }

        item {
            AppCard(Modifier.padding(horizontal = ScreenPad)) {
                Text("Informasi anak", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                InfoLine(Icons.Default.Cake, "Tanggal lahir", child.birthDate, Coral)
                InfoLine(Icons.Default.Face, "Jenis kelamin", child.gender, Pink)
                InfoLine(Icons.Default.Schedule, "Usia", ageText(child.birthDate), Green)
                InfoLine(Icons.Default.FamilyRestroom, "Orang tua / wali", parent, Sky)
                if (child.posyandu.isNotBlank()) InfoLine(Icons.Default.LocalHospital, "Posyandu", child.posyandu, Violet)
            }
        }

        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                ProfileRow(Icons.Default.MedicalInformation, "Riwayat pemeriksaan", "$count catatan pemeriksaan", Green) { onPage("Pertumbuhan") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.Default.Vaccines, "Riwayat imunisasi", "$done dari $total tercatat selesai", Violet) { onPage("Imunisasi") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.AutoMirrored.Filled.ShowChart, "Grafik pertumbuhan", "Pantau berat dan tinggi badan", Sky) { onPage("Pertumbuhan") }
                HorizontalDivider(color = Line)
                ProfileRow(
                    Icons.Default.Restaurant, "Rencana gizi",
                    plan?.let { "${it.status} • ${it.kcal} kkal/hari" } ?: "Belum disusun Badan Gizi Nasional",
                    Orange
                ) { onService("MBG") }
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
// Dialog pemeriksaan (sisi orang tua)
// ------------------------------------------------------------------

@Composable
fun AddMeasurementDialog(child: Child, onDismiss: () -> Unit, onSave: (Measure) -> Unit) {
    var date by remember { mutableStateOf(todayId()) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val liveEval = remember(weight, height) {
        val wNum = weight.toNum()
        val hNum = height.toNum()
        if (wNum != null || hNum != null) evaluateGrowth(child.birthDate, wNum, hNum) else null
    }

    FormDialog(
        title = "Tambah Pemeriksaan",
        subtitle = "${child.name} • ${ageText(child.birthDate)}",
        icon = Icons.Default.MonitorWeight,
        onDismiss = onDismiss,
        onConfirm = {
            if (weight.isBlank() || height.isBlank()) error = "Berat dan tinggi badan wajib diisi."
            else onSave(Measure(normalizeIdDate(date), weight.trim(), height.trim(), head.trim(), note.trim(), Measure.SRC_PARENT))
        }
    ) {
        DateField("Tanggal pemeriksaan", date, { date = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it; error = null }, "11,2", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it; error = null }, "82,5", keyboardType = KeyboardType.Decimal) }
        }
        Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        Field("Catatan pemeriksaan", note, { note = it }, "Opsional", singleLine = false, minLines = 2)

        if (liveEval != null && !liveEval.isIdeal && liveEval.warningMessage != null) {
            HighlightBox(Icons.Default.Warning, liveEval.warningTitle ?: "Perhatian Tumbuh Kembang", liveEval.warningMessage, liveEval.tagColor)
        }

        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}
