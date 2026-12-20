package com.sehatkeluarga.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Meja(val no: Int, val title: String, val desc: String)

private val limaMeja = listOf(
    Meja(1, "Pendaftaran", "Kader mencatat kehadiran balita, ibu hamil, dan ibu menyusui."),
    Meja(2, "Penimbangan & pengukuran", "Berat badan, tinggi/panjang badan, dan lingkar kepala/lengan diukur."),
    Meja(3, "Pencatatan", "Hasil ukur dicatat di buku KIA/KMS dan di aplikasi ini."),
    Meja(4, "Penyuluhan & konseling", "Kader memberi edukasi gizi, ASI, MP-ASI, dan pola asuh."),
    Meja(5, "Pelayanan kesehatan", "Imunisasi, vitamin A, PMT, dan rujukan ke Puskesmas bila perlu.")
)

@Composable
fun PosyanduScreen(store: ServiceStore, child: Child, onAddMeasure: (Measure) -> Unit, onBack: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var events by remember { mutableStateOf(store.loadEvents()) }
    var visits by remember { mutableStateOf(store.loadVisits(child.id)) }
    var showAdd by remember { mutableStateOf(false) }
    val info = store.posyanduInfo
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize()) {
        ServiceHeader("Posyandu", "${info.name} • ${child.name}", onBack, icon = Icons.Default.LocalHospital) {
            SegmentedTabs(listOf("Jadwal", "Kunjungan", "5 Meja"), tab, { tab = it }, onDark = true)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPad, end = ScreenPad, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    item {
                        AppCard(radius = 24.dp, padding = PaddingValues(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Default.Place, Coral, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(info.name, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                                    Text(info.area, fontSize = 12.sp, color = Muted)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Bg).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, null, tint = Green, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(info.kader, fontSize = 13.sp, color = Ink, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.Phone, null, tint = Green, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(info.phone, fontSize = 12.sp, color = Muted)
                            }
                        }
                    }
                    item { SectionHeader("Kegiatan terdekat") }
                    itemsIndexed(events) { idx, e ->
                        val parts = e.date.split(" ")
                        AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(
                                    Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (idx == 0) BrandGradient else Brush.linearGradient(listOf(Pale, Pale))),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val c = if (idx == 0) Color.White else GreenDark
                                    Text(parts.getOrElse(0) { "-" }, color = c, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(parts.getOrElse(1) { "" }, color = c, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(e.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Schedule, null, tint = Muted, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${e.time} • ${e.place}", fontSize = 11.sp, color = Muted)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Switch(
                                        checked = e.remind,
                                        onCheckedChange = { on ->
                                            events = events.toMutableList().also { it[idx] = it[idx].copy(remind = on) }
                                            store.saveEvents(events)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = Green,
                                            uncheckedTrackColor = Bg,
                                            uncheckedBorderColor = Line,
                                            uncheckedThumbColor = Color(0xFFB8C6C1)
                                        )
                                    )
                                    Text(if (e.remind) "Diingatkan" else "Ingatkan", fontSize = 9.sp, color = if (e.remind) Green else Muted)
                                }
                            }
                        }
                    }
                    item { InfoNote("Pengingat saat ini hanya disimpan sebagai penanda. Notifikasi otomatis dapat ditambahkan dengan WorkManager.") }
                }
                1 -> {
                    item {
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatBox("Total kunjungan", "${visits.size}", Modifier.weight(1f).fillMaxHeight(), Icons.Default.EventAvailable, Green)
                            StatBox("Vitamin A terakhir", visits.firstOrNull { it.vitA }?.date ?: "-", Modifier.weight(1f).fillMaxHeight(), Icons.Default.Medication, Coral)
                        }
                    }
                    item { GradientButton("Catat Kunjungan Posyandu", icon = Icons.Default.Add) { showAdd = true } }
                    item { SectionHeader("Riwayat kunjungan") }
                    items(visits) { v ->
                        AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(Icons.Default.MonitorWeight, Green, size = 42.dp, iconSize = 20.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("${v.weight} kg  •  ${v.height} cm", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                                    Text(
                                        listOfNotNull(v.date, v.head.takeIf { it.isNotBlank() }?.let { "LK $it cm" }).joinToString(" • "),
                                        fontSize = 12.sp, color = Muted
                                    )
                                }
                            }
                            if (v.vitA || v.pmt) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (v.vitA) Tag("Vitamin A", Coral)
                                    if (v.pmt) Tag("PMT", Orange)
                                }
                            }
                            if (v.note.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(v.note, fontSize = 12.sp, color = Muted)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("Alur layanan Posyandu (sistem 5 meja)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                    }
                    itemsIndexed(limaMeja) { i, m ->
                        // Tampilan linimasa: nomor bulat + garis penghubung
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            Column(Modifier.width(40.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape).background(BrandGradient),
                                    contentAlignment = Alignment.Center
                                ) { Text("${m.no}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                                if (i < limaMeja.lastIndex) {
                                    Box(Modifier.width(2.dp).weight(1f).background(Green.copy(alpha = .25f)))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            AppCard(Modifier.weight(1f).padding(bottom = 4.dp), radius = 18.dp, padding = PaddingValues(14.dp), elevation = 4.dp) {
                                Text("Meja ${m.no} · ${m.title}", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(m.desc, fontSize = 12.sp, color = Muted, lineHeight = 17.sp)
                            }
                        }
                    }
                    item { InfoNote("Konfirmasi alur dan jadwal dengan kader atau Puskesmas setempat.") }
                }
            }
        }
    }

    if (showAdd) {
        AddVisitDialog(
            child = child,
            onDismiss = { showAdd = false },
            onSave = { v, sync ->
                visits = listOf(v) + visits
                store.saveVisits(child.id, visits)
                if (sync) onAddMeasure(
                    Measure(v.date, v.weight, v.height, v.head, "Dari kunjungan Posyandu. ${v.note}".trim(), Measure.SRC_PARENT)
                )
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddVisitDialog(child: Child, onDismiss: () -> Unit, onSave: (PosyanduVisit, Boolean) -> Unit) {
    var date by remember { mutableStateOf(todayId()) }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var vitA by remember { mutableStateOf(false) }
    var pmt by remember { mutableStateOf(false) }
    var sync by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    FormDialog(
        title = "Catat Kunjungan",
        subtitle = "${child.name} • ${ageText(child.birthDate)}",
        icon = Icons.Default.LocalHospital,
        onDismiss = onDismiss,
        onConfirm = {
            if (weight.isNotBlank() && height.isNotBlank())
                onSave(PosyanduVisit(normalizeIdDate(date), weight.trim(), height.trim(), head.trim(), vitA, pmt, note.trim()), sync)
        }
    ) {
        DateField("Tanggal", date, { date = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it }, "12,1", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it }, "86,0", keyboardType = KeyboardType.Decimal) }
        }
        Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Bg).padding(vertical = 4.dp)) {
            CheckRow("Mendapat vitamin A", vitA) { vitA = it }
            CheckRow("Mendapat PMT", pmt) { pmt = it }
            CheckRow("Simpan juga ke grafik pertumbuhan", sync) { sync = it }
        }
        Field("Catatan kader", note, { note = it }, "Opsional", singleLine = false, minLines = 2)
    }
}
