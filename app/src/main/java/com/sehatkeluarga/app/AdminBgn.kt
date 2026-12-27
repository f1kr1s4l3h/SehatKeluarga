package com.sehatkeluarga.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

private val bgnNav = listOf(
    NavItem("Beranda", Icons.Default.Home, "Beranda"),
    NavItem("Penerima", Icons.Default.Groups, "Penerima"),
    NavItem("Menu", Icons.Default.RestaurantMenu, "Menu MBG"),
    NavItem("Profil", Icons.Default.Person, "Profil")
)

/**
 * Dashboard Badan Gizi Nasional. Memiliki kemampuan yang sama dengan Posyandu
 * (mendata anak & mencatat hasil pemeriksaan), ditambah kewenangan khusus:
 * menyesuaikan kebutuhan gizi tiap anak serta menyusun pola makan dan pola hidup
 * yang akan disiapkan orang tua di rumah.
 */
@Composable
fun BgnAdminApp(store: ServiceStore, officer: String, onLogout: () -> Unit) {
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
        bottomBar = { AppBottomBar(bgnNav, page) { page = it; openChild = null } }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = page to openChild?.id,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "bgnPage"
            ) { (current, childId) ->
                val child = childId?.let { id -> children.firstOrNull { it.id == id } }
                when {
                    child != null -> ChildDetailScreen(
                        store, child, UserRole.BGN, officer,
                        onBack = { openChild = null },
                        onChanged = { version++ }
                    )
                    current == "Penerima" -> ChildListScreen(
                        store, children, UserRole.BGN,
                        "Penerima MBG", "Atur gizi tiap anak penerima manfaat",
                        onOpen = { openChild = it },
                        onAdd = { showAddChild = true }
                    )
                    current == "Menu" -> MbgMenuManagerScreen(store)
                    current == "Profil" -> AdminAccountScreen(
                        UserRole.BGN, officer, children.size,
                        children.count { store.loadPlan(it.id) != null },
                        onLogout
                    )
                    else -> BgnHomeScreen(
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
            title = "Daftarkan Penerima",
            onDismiss = { showAddChild = false },
            onSave = { name, birth, gender, parent, w, h, head ->
                store.addChild(name, birth, gender, parent, store.posyanduInfo.name, w, h, head, Measure.SRC_BGN)
                version++
                showAddChild = false
            }
        )
    }
}

// ------------------------------------------------------------------
// Beranda BGN
// ------------------------------------------------------------------

@Composable
private fun BgnHomeScreen(
    store: ServiceStore,
    officer: String,
    children: List<Child>,
    onOpenChild: (Child) -> Unit,
    onPage: (String) -> Unit,
    onAddChild: () -> Unit
) {
    val plans = children.mapNotNull { c -> store.loadPlan(c.id)?.let { c to it } }
    val withoutPlan = children.filter { store.loadPlan(it.id) == null }
    val menus = store.loadMenus()
    val avgKcal = if (menus.isEmpty()) 0 else menus.sumOf { it.kcal } / menus.size

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GradientHeader(overlap = 40.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mode Badan Gizi Nasional", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                        Text(officer, color = Color.White, style = MaterialTheme.typography.headlineMedium, maxLines = 2)
                        Text("Program Makan Bergizi Gratis", color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                    }
                    HeaderIconButton(Icons.Default.PersonAdd, "Daftarkan penerima", onAddChild)
                }
                Spacer(Modifier.height(18.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${children.size}", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
                            Text("Penerima", fontSize = 11.sp, color = Muted)
                        }
                        Box(Modifier.width(1.dp).height(30.dp).background(Line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${plans.size}", fontWeight = FontWeight.Bold, color = Sky, fontSize = 18.sp)
                            Text("Ada rencana gizi", fontSize = 11.sp, color = Muted)
                        }
                        Box(Modifier.width(1.dp).height(30.dp).background(Line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$avgKcal", fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
                            Text("Rata-rata kkal menu", fontSize = 11.sp, color = Muted)
                        }
                    }
                }
            }
        }

        item { SectionHeader("Sebaran status gizi", Modifier.padding(horizontal = ScreenPad)) }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 22.dp) {
                val total = children.size.coerceAtLeast(1)
                giziStatusOptions.forEach { s ->
                    val n = plans.count { it.second.status == s }
                    val color = when (s) {
                        "Gizi baik" -> Green
                        "Gizi lebih" -> Orange
                        "Berisiko stunting" -> Red
                        else -> Coral
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                        Text(s, fontSize = 12.sp, color = Ink, modifier = Modifier.width(120.dp))
                        Box(Modifier.weight(1f)) { SoftProgress(n.toFloat() / total, color) }
                        Spacer(Modifier.width(10.dp))
                        Text("$n", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
                    }
                }
                if (withoutPlan.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("${withoutPlan.size} anak belum dinilai", fontSize = 11.sp, color = Muted)
                }
            }
        }

        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickService("Susun Rencana Gizi", "Pilih anak penerima", Icons.Default.EditNote, Sky, Modifier.weight(1f).fillMaxHeight()) { onPage("Penerima") }
                QuickService("Kelola Menu MBG", "${menus.size} menu aktif", Icons.Default.RestaurantMenu, Orange, Modifier.weight(1f).fillMaxHeight()) { onPage("Menu") }
            }
        }

        if (withoutPlan.isNotEmpty()) {
            item { SectionHeader("Belum punya rencana gizi", Modifier.padding(horizontal = ScreenPad), action = "Semua") { onPage("Penerima") } }
            items(withoutPlan.take(3)) { c ->
                val latest = store.loadMeasures(c.id).firstOrNull()
                AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onOpenChild(c) }, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChildAvatar(c.name, c.gender, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                            Text(
                                "${ageText(c.birthDate)} • ${latest?.let { "${it.weight} kg" } ?: "belum ditimbang"}",
                                fontSize = 11.sp, color = Muted
                            )
                        }
                        Tag("Susun", Sky)
                    }
                }
            }
        }

        if (plans.isNotEmpty()) {
            item { SectionHeader("Rencana gizi terbaru", Modifier.padding(horizontal = ScreenPad)) }
            items(plans.take(4)) { pair ->
                val c = pair.first
                val p = pair.second
                val color = if (p.status == "Gizi baik") Green else Orange
                AppCard(Modifier.padding(horizontal = ScreenPad), onClick = { onOpenChild(c) }, radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChildAvatar(c.name, c.gender, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                            Text("${p.kcal} kkal • ${p.protein} g protein • ${p.date}", fontSize = 11.sp, color = Muted)
                        }
                        Tag(p.status, color)
                    }
                }
            }
        }

        item {
            InfoNote(
                "Penyesuaian gizi di sini menjadi panduan harian yang tampil pada akun orang tua. " +
                    "Angka acuan wajib diverifikasi dengan AKG Kemenkes dan ahli gizi.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }
}

// ------------------------------------------------------------------
// Kelola menu MBG
// ------------------------------------------------------------------

@Composable
private fun MbgMenuManagerScreen(store: ServiceStore) {
    var menus by remember { mutableStateOf(store.loadMenus()) }
    var targetIdx by remember { mutableStateOf(store.mbgTarget) }
    var showAdd by remember { mutableStateOf(false) }
    val target = store.giziTargets[targetIdx]
    val share = 0.30f

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Menu MBG", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text("Menu yang dibagikan ke penerima manfaat", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                    }
                    HeaderIconButton(Icons.Default.Add, "Tambah menu") { showAdd = true }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        item { SectionHeader("Kelompok sasaran acuan", Modifier.padding(horizontal = ScreenPad)) }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                store.giziTargets.forEachIndexed { i, t ->
                    PillChip(t.label, targetIdx == i, { targetIdx = i; store.mbgTarget = i }, color = Sky)
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 22.dp) {
                Text("Target satu porsi untuk ${target.label}", fontSize = 12.sp, color = Muted)
                Spacer(Modifier.height(6.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("${(target.kcal * share).toInt()} kkal", fontWeight = FontWeight.Bold, color = Ink, fontSize = 20.sp)
                        Text("≈30% dari ${target.kcal} kkal/hari", fontSize = 11.sp, color = Muted)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("${(target.protein * share).toInt()} g", fontWeight = FontWeight.Bold, color = Ink, fontSize = 20.sp)
                        Text("protein dari ${target.protein} g/hari", fontSize = 11.sp, color = Muted)
                    }
                }
            }
        }
        item { SectionHeader("Daftar menu", Modifier.padding(horizontal = ScreenPad)) }
        itemsIndexed(menus) { idx, m ->
            val kPct = m.kcal / (target.kcal * share)
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Orange.copy(alpha = .13f)),
                        contentAlignment = Alignment.Center
                    ) { Text(m.day.take(3), color = Orange, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.day, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                        Text(m.items, fontSize = 12.sp, color = Muted, lineHeight = 17.sp)
                    }
                    IconButton(onClick = {
                        menus = menus.toMutableList().also { it.removeAt(idx) }
                        store.saveMenus(menus)
                    }) { Icon(Icons.Default.DeleteOutline, "Hapus menu", tint = Muted) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag("🔥 ${m.kcal} kkal", Coral)
                    Tag("💪 ${m.protein} g protein", Green)
                    Tag("${(kPct * 100).toInt()}% target", if (kPct >= 0.8f) Green else Orange)
                }
            }
        }
        if (menus.isEmpty()) {
            item {
                EmptyState(Icons.Default.RestaurantMenu, "Belum ada menu", "Tambahkan menu mingguan program MBG.", tint = Orange)
            }
        }
        item { SoftButton("Tambah Menu", Modifier.padding(horizontal = ScreenPad), Icons.Default.Add, Sky) { showAdd = true } }
        item {
            InfoNote(
                "Menu ini tampil pada halaman MBG milik orang tua, lengkap dengan peringatan alergi.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }

    if (showAdd) {
        AddMbgMenuDialog(onDismiss = { showAdd = false }, onSave = { m ->
            menus = menus + m
            store.saveMenus(menus)
            showAdd = false
        })
    }
}

@Composable
private fun AddMbgMenuDialog(onDismiss: () -> Unit, onSave: (MbgMenu) -> Unit) {
    var day by remember { mutableStateOf("") }
    var items by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(
        title = "Tambah Menu MBG",
        icon = Icons.Default.RestaurantMenu,
        onDismiss = onDismiss,
        onConfirm = {
            val k = kcal.trim().toIntOrNull()
            val p = protein.trim().toIntOrNull()
            when {
                day.isBlank() || items.isBlank() -> error = "Hari dan komponen menu wajib diisi."
                k == null || p == null -> error = "Energi dan protein harus berupa angka."
                else -> onSave(MbgMenu(day.trim(), items.trim(), k, p))
            }
        }
    ) {
        Field("Hari / tanggal", day, { day = it; error = null }, "Senin", leading = Icons.Default.CalendarMonth)
        Field("Komponen menu", items, { items = it; error = null }, "Nasi, ayam, sayur, buah", singleLine = false, minLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Kkal", kcal, { kcal = it; error = null }, "550", keyboardType = KeyboardType.Number) }
            Box(Modifier.weight(1f)) { Field("Protein (g)", protein, { protein = it; error = null }, "20", keyboardType = KeyboardType.Number) }
        }
        if (error != null) HighlightBox(Icons.Default.ErrorOutline, "Lengkapi data", error!!, Red)
    }
}
