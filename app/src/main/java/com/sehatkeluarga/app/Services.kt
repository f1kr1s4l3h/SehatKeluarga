package com.sehatkeluarga.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Registri modul layanan. Untuk menambah modul baru:
 * 1) tambahkan satu baris di sini (ready = true bila layarnya sudah ada),
 * 2) buat layar Compose-nya, 3) daftarkan di `when(servicePage)` pada MainActivity.
 */
data class ServiceModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val ready: Boolean,
    val color: Color = Green
)

val serviceModules = listOf(
    ServiceModule("Posyandu", "Posyandu", "Jadwal, kunjungan, vitamin A & PMT", Icons.Default.LocalHospital, true, Coral),
    ServiceModule("MBG", "Makan Bergizi Gratis", "Rencana gizi, menu, catatan makan", Icons.Default.Restaurant, true, Orange),
    ServiceModule("KIA", "Ibu Hamil (KIA)", "Pemeriksaan kehamilan & buku KIA digital", Icons.Default.PregnantWoman, false, Pink)
)

@Composable
fun ServiceHubScreen(onOpen: (String) -> Unit) {
    val ready = serviceModules.filter { it.ready }
    val soon = serviceModules.filterNot { it.ready }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GradientHeader {
                Text("Layanan", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text("Pilih layanan kesehatan untuk keluarga Anda", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .16f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.HealthAndSafety, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${ready.size} layanan aktif", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Modul baru akan ditambahkan di sini", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        item { SectionHeader("Tersedia", Modifier.padding(horizontal = ScreenPad)) }
        items(ready.chunked(2)) { row ->
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { m -> ServiceTile(m, Modifier.weight(1f).fillMaxHeight()) { onOpen(m.id) } }
                // isi kolom kosong bila jumlah modul ganjil
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (soon.isNotEmpty()) {
            item { SectionHeader("Segera hadir", Modifier.padding(horizontal = ScreenPad)) }
            items(soon) { m ->
                AppCard(Modifier.padding(horizontal = ScreenPad).alpha(.85f), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 4.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(m.icon, m.color)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.title, fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 15.sp)
                            Text(m.subtitle, fontSize = 12.sp, color = Muted)
                        }
                        Tag("Segera", Muted)
                    }
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), radius = 20.dp, padding = PaddingValues(14.dp), elevation = 4.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Default.AdminPanelSettings, Sky)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Akun petugas", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
                        Text(
                            "Kader Posyandu dan Badan Gizi Nasional memiliki tampilan sendiri — pilih peran saat masuk.",
                            fontSize = 11.sp, color = Muted, lineHeight = 16.sp
                        )
                    }
                }
            }
        }
        item {
            InfoNote(
                "Data layanan bersifat contoh dan tersimpan di perangkat. Konfirmasi ke Posyandu/Puskesmas setempat.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
    }
}

/** Ubin layanan besar (dipakai di hub Layanan). */
@Composable
private fun ServiceTile(m: ServiceModule, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick, radius = 24.dp, padding = PaddingValues(16.dp)) {
        IconBadge(m.icon, m.color, size = 50.dp, iconSize = 26.dp, radius = 16.dp, solid = true)
        Spacer(Modifier.height(14.dp))
        Text(m.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, maxLines = 2)
        Spacer(Modifier.height(2.dp))
        Text(m.subtitle, fontSize = 12.sp, color = Muted, maxLines = 2, lineHeight = 16.sp)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Buka", color = m.color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Icon(Icons.Default.ChevronRight, null, tint = m.color, modifier = Modifier.size(16.dp))
        }
    }
}

/** Ubin layanan cepat di Beranda. */
@Composable
fun QuickService(title: String, subtitle: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick, radius = 22.dp, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint, size = 42.dp, iconSize = 22.dp, radius = 14.dp, solid = true)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                Text(subtitle, fontSize = 11.sp, color = Muted, maxLines = 1)
            }
        }
    }
}

/**
 * Header modul layanan bergradien dengan tombol kembali. [tabs] (opsional) diletakkan
 * di bagian bawah header, misalnya [SegmentedTabs].
 */
@Composable
fun ServiceHeader(title: String, subtitle: String, onBack: () -> Unit, icon: ImageVector? = null, tabs: (@Composable () -> Unit)? = null) {
    GradientHeader(radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                Text(subtitle, color = Color.White.copy(alpha = .85f), fontSize = 12.sp, maxLines = 1)
            }
            if (icon != null) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (tabs != null) {
            tabs()
            Spacer(Modifier.height(18.dp))
        }
    }
}
