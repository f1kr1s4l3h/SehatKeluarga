package com.sehatkeluarga.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

/** Asumsi: satu porsi MBG memenuhi ± 30% kebutuhan harian. CONTOH, sesuaikan dengan pedoman resmi. */
private const val MBG_SHARE = 0.30f

@Composable
fun MbgScreen(store: ServiceStore, onBack: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var menus by remember { mutableStateOf(store.loadMenus()) }
    var logs by remember { mutableStateOf(store.loadMbgLogs()) }
    var targetIdx by remember { mutableStateOf(store.mbgTarget) }
    var allergy by remember { mutableStateOf(store.allergy) }
    var showMenu by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    val target = store.giziTargets[targetIdx]
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize()) {
        ServiceHeader("Makan Bergizi Gratis", "Menu, catatan makan, dan gizi", onBack, icon = Icons.Default.Restaurant) {
            SegmentedTabs(listOf("Menu", "Catatan", "Gizi"), tab, { tab = it }, onDark = true)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPad, end = ScreenPad, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    item {
                        AppCard(radius = 22.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Default.NoFood, Red, size = 36.dp, iconSize = 18.dp, radius = 12.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Catatan alergi", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                                    Text("Menu yang mengandung alergen akan ditandai", fontSize = 11.sp, color = Muted)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Field("Alergi makanan (pisahkan dengan koma)", allergy, { allergy = it; store.allergy = it }, "mis. udang, telur")
                        }
                    }
                    item { SectionHeader("Menu minggu ini") }
                    items(menus) { m ->
                        val hit = allergenIn(m.items, allergy)
                        AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Orange.copy(alpha = .13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(m.day.take(3), color = Orange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.day, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                                    Text(m.items, fontSize = 12.sp, color = Muted, lineHeight = 17.sp)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Tag("🔥 ${m.kcal} kkal", Coral)
                                Tag("💪 ${m.protein} g protein", Green)
                            }
                            if (hit != null) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Red.copy(alpha = .08f)).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, null, tint = Red, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mengandung \"$hit\" — sesuai catatan alergi", fontSize = 11.sp, color = Red, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    item { SoftButton("Tambah Menu", icon = Icons.Default.Add) { showMenu = true } }
                }
                1 -> {
                    val avg = if (logs.isEmpty()) 0.0 else logs.map { it.rating }.average()
                    item {
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatBox("Hari tercatat", "${logs.size}", Modifier.weight(1f).fillMaxHeight(), Icons.Default.EventAvailable, Green)
                            StatBox("Rata-rata rating", if (logs.isEmpty()) "-" else "%.1f".format(avg), Modifier.weight(1f).fillMaxHeight(), Icons.Default.Star, Orange)
                            StatBox("Keluhan", "${logs.count { it.complaint.isNotBlank() }}", Modifier.weight(1f).fillMaxHeight(), Icons.Default.ReportProblem, Red)
                        }
                    }
                    item { GradientButton("Catat Makan Hari Ini", icon = Icons.Default.Add) { showLog = true } }
                    item { SectionHeader("Riwayat makan") }
                    items(logs) { l ->
                        val c = when (l.eaten) { "Habis" -> Green; "Sebagian" -> Orange; else -> Red }
                        AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Default.RestaurantMenu, c, size = 42.dp, iconSize = 20.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Menu ${l.menu}", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                                    Text(l.date, fontSize = 12.sp, color = Muted)
                                }
                                Tag(l.eaten, c)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row { repeat(5) { i -> Icon(if (i < l.rating) Icons.Default.Star else Icons.Default.StarBorder, null, tint = Orange, modifier = Modifier.size(18.dp)) } }
                            if (l.complaint.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Red.copy(alpha = .08f)).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ReportProblem, null, tint = Red, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(l.complaint, fontSize = 12.sp, color = Red)
                                }
                            }
                        }
                    }
                }
                else -> {
                    item { SectionHeader("Kelompok sasaran") }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            store.giziTargets.forEachIndexed { i, t ->
                                PillChip(t.label, targetIdx == i, { targetIdx = i; store.mbgTarget = i })
                            }
                        }
                    }
                    item {
                        run {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(BrandGradient).padding(18.dp)
                            ) {
                                Text(target.label, color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                                Text("Target satu porsi MBG", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Spacer(Modifier.height(12.dp))
                                Row {
                                    Column(Modifier.weight(1f)) {
                                        Text("${(target.kcal * MBG_SHARE).toInt()} kkal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                        Text("dari ${target.kcal} kkal/hari", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("${"%.1f".format(target.protein * MBG_SHARE)} g", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                        Text("protein dari ${target.protein} g/hari", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    item { SectionHeader("Pemenuhan per menu") }
                    items(menus) { m ->
                        val kPct = m.kcal / (target.kcal * MBG_SHARE)
                        val pPct = m.protein / (target.protein * MBG_SHARE)
                        AppCard(radius = 20.dp, padding = PaddingValues(16.dp), elevation = 6.dp) {
                            Text(m.day, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                            Spacer(Modifier.height(10.dp))
                            CoverageBar("Energi", kPct)
                            Spacer(Modifier.height(10.dp))
                            CoverageBar("Protein", pPct)
                        }
                    }
                    item { InfoNote("Angka kebutuhan dan porsi hanyalah contoh. Verifikasi dengan AKG Kemenkes, pedoman Badan Gizi Nasional, atau ahli gizi.") }
                }
            }
        }
    }

    if (showMenu) AddMenuDialog(onDismiss = { showMenu = false }, onSave = { m ->
        menus = menus + m; store.saveMenus(menus); showMenu = false
    })
    if (showLog) AddMbgLogDialog(defaultMenu = menus.firstOrNull()?.day ?: "", onDismiss = { showLog = false }, onSave = { l ->
        logs = listOf(l) + logs; store.saveMbgLogs(logs); showLog = false
    })
}

private fun allergenIn(items: String, allergy: String): String? =
    allergy.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        .firstOrNull { items.contains(it, ignoreCase = true) }

@Composable
private fun CoverageBar(label: String, pct: Float) {
    val ok = pct >= 0.8f
    val color = if (ok) Green else Orange
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text("${(pct * 100).toInt()}%", fontSize = 13.sp, color = color, fontWeight = FontWeight.Bold)
            Text(" dari target", fontSize = 11.sp, color = Muted)
        }
        Spacer(Modifier.height(6.dp))
        SoftProgress(pct, color, height = 10.dp)
    }
}

@Composable
private fun AddMenuDialog(onDismiss: () -> Unit, onSave: (MbgMenu) -> Unit) {
    var day by remember { mutableStateOf("") }
    var items by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    FormDialog(
        title = "Tambah Menu",
        icon = Icons.Default.RestaurantMenu,
        onDismiss = onDismiss,
        onConfirm = {
            val k = kcal.toIntOrNull(); val p = protein.toIntOrNull()
            if (day.isNotBlank() && items.isNotBlank() && k != null && p != null) onSave(MbgMenu(day, items, k, p))
        }
    ) {
        Field("Hari / tanggal", day, { day = it }, "Senin", leading = Icons.Default.CalendarMonth)
        Field("Komponen menu", items, { items = it }, "Nasi, ayam, sayur, buah", singleLine = false, minLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Kkal", kcal, { kcal = it }, "550", keyboardType = KeyboardType.Number) }
            Box(Modifier.weight(1f)) { Field("Protein (g)", protein, { protein = it }, "20", keyboardType = KeyboardType.Number) }
        }
    }
}

@Composable
private fun AddMbgLogDialog(defaultMenu: String, onDismiss: () -> Unit, onSave: (MbgLog) -> Unit) {
    var date by remember { mutableStateOf("13 Des 2026") }
    var menu by remember { mutableStateOf(defaultMenu) }
    var eaten by remember { mutableStateOf("Habis") }
    var rating by remember { mutableStateOf(4) }
    var complaint by remember { mutableStateOf("") }
    FormDialog(
        title = "Catat Makan MBG",
        icon = Icons.Default.Restaurant,
        onDismiss = onDismiss,
        onConfirm = { if (date.isNotBlank() && menu.isNotBlank()) onSave(MbgLog(date, menu, eaten, rating, complaint)) }
    ) {
        Field("Tanggal", date, { date = it }, "Tanggal", leading = Icons.Default.CalendarMonth)
        Field("Menu (hari)", menu, { menu = it }, "Senin")
        Text("Porsi dihabiskan", fontSize = 12.sp, color = Muted)
        SegmentedTabs(listOf("Habis", "Sebagian", "Tidak"), listOf("Habis", "Sebagian", "Tidak").indexOf(eaten), { eaten = listOf("Habis", "Sebagian", "Tidak")[it] })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rating", fontSize = 12.sp, color = Muted)
            Spacer(Modifier.width(8.dp))
            (1..5).forEach { i ->
                Icon(
                    if (i <= rating) Icons.Default.Star else Icons.Default.StarBorder, "Bintang $i", tint = Orange,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(50)).clickable { rating = i }.padding(4.dp)
                )
            }
        }
        Field("Keluhan / catatan keamanan pangan", complaint, { complaint = it }, "Opsional", singleLine = false, minLines = 2)
    }
}
