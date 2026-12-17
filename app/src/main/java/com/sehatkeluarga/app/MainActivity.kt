package com.sehatkeluarga.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Measure(val date:String, val weight:String, val height:String, val head:String, val note:String)
data class Vaccine(val name:String, val dose:String, val date:String, val status:String)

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

private data class NavItem(val id: String, val icon: ImageVector, val label: String)

private val navItems = listOf(
    NavItem("Beranda", Icons.Default.Home, "Beranda"),
    NavItem("Pertumbuhan", Icons.Default.ShowChart, "Tumbuh"),
    NavItem("Imunisasi", Icons.Default.Vaccines, "Imunisasi"),
    NavItem("Layanan", Icons.Default.GridView, "Layanan"),
    NavItem("Profil", Icons.Default.Person, "Profil")
)

@Composable
fun SehatKeluargaApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("sehatkeluarga", Context.MODE_PRIVATE) }
    var loggedIn by remember { mutableStateOf(prefs.getBoolean("logged", false)) }
    var page by remember { mutableStateOf("Beranda") }
    var childName by remember { mutableStateOf(prefs.getString("child", "Naya Putri") ?: "Naya Putri") }
    var parentName by remember { mutableStateOf(prefs.getString("parent", "Ibu Anisa") ?: "Ibu Anisa") }
    var measurements by remember { mutableStateOf(loadMeasures(prefs)) }
    var vaccines by remember { mutableStateOf(loadVaccines(prefs)) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddChild by remember { mutableStateOf(false) }
    var servicePage by remember { mutableStateOf<String?>(null) }
    val store = remember { ServiceStore(prefs) }

    SehatTheme {
        if (!loggedIn) {
            AuthScreen(
                onLogin = { email, pass ->
                    if (email.isNotBlank() && pass.isNotBlank()) {
                        loggedIn = true
                        prefs.edit().putBoolean("logged", true).apply()
                    }
                },
                onRegister = { name, email, pass ->
                    if (name.isNotBlank() && email.isNotBlank() && pass.isNotBlank()) {
                        parentName = name
                        prefs.edit().putString("parent", name).putBoolean("logged", true).apply()
                        loggedIn = true
                    }
                }
            )
        } else {
            Scaffold(
                containerColor = Bg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    BottomBar(page) { id -> page = id; if (id == "Layanan") servicePage = null }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    AnimatedContent(
                        targetState = page to servicePage,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                        label = "page"
                    ) { (current, service) ->
                        when (current) {
                            "Beranda" -> HomeScreen(
                                parentName, childName, measurements, vaccines,
                                onAdd = { showAdd = true },
                                onPage = { page = it },
                                onService = { page = "Layanan"; servicePage = it }
                            )
                            "Pertumbuhan" -> GrowthScreen(measurements, onAdd = { showAdd = true })
                            "Imunisasi" -> VaccineScreen(vaccines) { idx, status ->
                                vaccines = vaccines.toMutableList().also { it[idx] = it[idx].copy(status = status) }
                                saveVaccines(prefs, vaccines)
                            }
                            "Layanan" -> when (service) {
                                "Posyandu" -> PosyanduScreen(store, childName, onAddMeasure = { m ->
                                    measurements = listOf(m) + measurements
                                    saveMeasures(prefs, measurements)
                                }, onBack = { servicePage = null })
                                "MBG" -> MbgScreen(store, onBack = { servicePage = null })
                                else -> ServiceHubScreen(onOpen = { servicePage = it })
                            }
                            else -> ProfileScreen(
                                childName, parentName, measurements.size,
                                vaccines.count { it.status == "Sudah" }, vaccines.size,
                                onPage = { page = it },
                                onAddChild = { showAddChild = true },
                                onLogout = {
                                    loggedIn = false
                                    page = "Beranda"
                                    prefs.edit().putBoolean("logged", false).apply()
                                }
                            )
                        }
                    }
                    StatusBarScrim()
                    if (showAdd) {
                        AddMeasurementDialog(childName, onDismiss = { showAdd = false }, onSave = { m ->
                            measurements = listOf(m) + measurements
                            saveMeasures(prefs, measurements)
                            showAdd = false
                        })
                    }
                    if (showAddChild) {
                        AddChildDialog(childName, onDismiss = { showAddChild = false }, onSave = {
                            childName = it
                            prefs.edit().putString("child", it).apply()
                            showAddChild = false
                        })
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Navigasi bawah
// ------------------------------------------------------------------

@Composable
private fun BottomBar(current: String, onSelect: (String) -> Unit) {
    Surface(
        color = Color.White,
        shadowElevation = 18.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            navItems.forEach { item ->
                val selected = current == item.id
                val pill by animateColorAsState(if (selected) Pale else Color.Transparent, tween(250), label = "navPill")
                val tint by animateColorAsState(if (selected) GreenDark else Color(0xFF9AA9A3), tween(250), label = "navTint")
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(item.id) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.width(56.dp).height(32.dp).clip(RoundedCornerShape(50)).background(pill),
                        contentAlignment = Alignment.Center
                    ) { Icon(item.icon, item.label, tint = tint, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.height(4.dp))
                    Text(item.label, fontSize = 11.sp, color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Penyimpanan (tidak berubah)
// ------------------------------------------------------------------

private fun loadMeasures(prefs: android.content.SharedPreferences): List<Measure> {
    val raw = prefs.getString("measures", null) ?: return listOf(
        Measure("18 Jun 2025", "11,2", "82,5", "47,1", "Anak aktif, nafsu makan baik."),
        Measure("16 Mei 2025", "10,9", "81,8", "46,8", ""),
        Measure("18 Apr 2025", "10,7", "81,0", "46,5", "")
    )
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Measure(o.optString("date"), o.optString("weight"), o.optString("height"), o.optString("head"), o.optString("note"))
        }
    } catch (_: Exception) { emptyList() }
}
private fun saveMeasures(prefs: android.content.SharedPreferences, list: List<Measure>) {
    val arr = JSONArray()
    list.forEach { m -> arr.put(JSONObject().put("date",m.date).put("weight",m.weight).put("height",m.height).put("head",m.head).put("note",m.note)) }
    prefs.edit().putString("measures", arr.toString()).apply()
}

private fun loadVaccines(prefs: android.content.SharedPreferences): List<Vaccine> {
    val defaults = listOf(
        Vaccine("Hepatitis B", "Saat lahir", "12 Mei 2023", "Sudah"),
        Vaccine("BCG & Polio 1", "Usia 1 bulan", "14 Jun 2023", "Sudah"),
        Vaccine("DPT-HB-Hib 1", "Usia 2 bulan", "15 Jul 2023", "Sudah"),
        Vaccine("Campak Rubela", "Usia 9 bulan", "16 Feb 2024", "Sudah"),
        Vaccine("PCV dosis 3", "Usia 12 bulan", "27 Jun 2025", "Belum"),
        Vaccine("DPT-HB-Hib lanjutan", "Usia 18 bulan", "12 Mei 2026", "Terlewat")
    )
    val raw = prefs.getString("vaccines", null) ?: return defaults
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Vaccine(o.optString("name"), o.optString("dose"), o.optString("date"), o.optString("status"))
        }
    } catch (_: Exception) { defaults }
}
private fun saveVaccines(prefs: android.content.SharedPreferences, list: List<Vaccine>) {
    val arr = JSONArray()
    list.forEach { v -> arr.put(JSONObject().put("name",v.name).put("dose",v.dose).put("date",v.date).put("status",v.status)) }
    prefs.edit().putString("vaccines", arr.toString()).apply()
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
// Login / daftar
// ------------------------------------------------------------------

@Composable
fun AuthScreen(onLogin:(String,String)->Unit, onRegister:(String,String,String)->Unit) {
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("0812 3456 7890") }
    var pass by remember { mutableStateOf("sehat123") }
    var showPass by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Bg)) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
    ) {
        GradientHeader(overlap = 0.dp, radius = 40.dp) {
            Spacer(Modifier.height(28.dp))
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = .2f)),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Favorite, null, tint = Green, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("SehatKeluarga", color = Color.White.copy(alpha = .85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (register) "Buat akun baru" else "Selamat datang kembali 👋",
                color = Color.White, style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(6.dp))
            Text("Pantau tumbuh kembang & imunisasi anak dalam satu genggaman.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
            Spacer(Modifier.height(56.dp))
        }

        AppCard(
            Modifier.padding(horizontal = ScreenPad).offset(y = (-36).dp),
            radius = 28.dp,
            padding = PaddingValues(20.dp)
        ) {
            SegmentedTabs(listOf("Masuk", "Daftar"), if (register) 1 else 0, { register = it == 1 })
            Spacer(Modifier.height(18.dp))
            if (register) {
                Field("Nama orang tua", name, { name = it }, "Nama lengkap", leading = Icons.Default.Person)
                Spacer(Modifier.height(12.dp))
            }
            Field("Email atau nomor HP", email, { email = it }, "Email atau nomor HP", leading = Icons.Default.Email)
            Spacer(Modifier.height(12.dp))
            Field(
                "Kata sandi", pass, { pass = it }, "Minimal 6 karakter",
                leading = Icons.Default.Lock,
                keyboardType = KeyboardType.Password,
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Tampilkan sandi", tint = Muted)
                    }
                }
            )
            if (!register) {
                Text(
                    "Lupa kata sandi?", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.End).padding(top = 10.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            GradientButton(
                if (register) "Daftar sekarang" else "Masuk",
                icon = if (register) Icons.Default.PersonAdd else Icons.Default.Login
            ) { if (register) onRegister(name, email, pass) else onLogin(email, pass) }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = ScreenPad).offset(y = (-14).dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuthFeature(Icons.Default.ShowChart, "Grafik tumbuh", Green, Modifier.weight(1f))
            AuthFeature(Icons.Default.Vaccines, "Jadwal imunisasi", Violet, Modifier.weight(1f))
            AuthFeature(Icons.Default.LocalHospital, "Posyandu", Coral, Modifier.weight(1f))
        }
        Text(
            "Dengan melanjutkan, Anda menyetujui Syarat Layanan dan Kebijakan Privasi.",
            color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp)
        )
    }
    StatusBarScrim()
    }
}

@Composable
private fun AuthFeature(icon: ImageVector, label: String, tint: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(icon, tint, size = 36.dp, iconSize = 18.dp, radius = 12.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = Ink, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1)
    }
}

// ------------------------------------------------------------------
// Beranda
// ------------------------------------------------------------------

@Composable
fun HomeScreen(
    parent: String,
    child: String,
    measures: List<Measure>,
    vaccines: List<Vaccine>,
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
                    HeaderIconButton(Icons.Default.NotificationsNone, "Notifikasi") {}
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
                            Text(child, fontWeight = FontWeight.Bold, color = Ink, fontSize = 17.sp)
                            Text("2 tahun • Perempuan", fontSize = 12.sp, color = Muted)
                        }
                        Tag("Sehat", Green)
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
                SectionHeader("Kondisi $child saat ini")
                Text("Pembaruan terakhir • ${latest?.date ?: "-"}", color = Muted, fontSize = 12.sp)
            }
        }

        item {
            Row(Modifier.padding(horizontal = ScreenPad).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Berat badan", latest?.weight ?: "-", "kg", delta(measures, { it.weight }, "kg"), Icons.Default.MonitorWeight, Green, Modifier.weight(1f).fillMaxHeight())
                MetricCard("Tinggi badan", latest?.height ?: "-", "cm", delta(measures, { it.height }, "cm"), Icons.Default.Straighten, Sky, Modifier.weight(1f).fillMaxHeight())
            }
        }

        item { NutritionCard(Modifier.padding(horizontal = ScreenPad)) }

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
                                Text(nextVaccine.date, fontSize = 12.sp, color = Muted)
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
                QuickService("MBG", "Menu & catatan gizi", Icons.Default.Restaurant, Orange, Modifier.weight(1f).fillMaxHeight()) { onService("MBG") }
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

@Composable
private fun NutritionCard(modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Default.Favorite, Pink, size = 38.dp, iconSize = 20.dp, radius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Status gizi", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Text("Berat menurut umur (ilustrasi)", fontSize = 11.sp, color = Muted)
            }
            Tag("Sesuai usia", Green)
        }
        Spacer(Modifier.height(16.dp))
        // Skala tiga zona dengan penanda posisi anak
        BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp)) {
            Row(Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Orange.copy(alpha = .75f)))
                Box(Modifier.weight(1.4f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Green))
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(Coral.copy(alpha = .75f)))
            }
            Box(
                Modifier
                    .offset(x = maxWidth * 0.5f - 11.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(5.dp, GreenDark, CircleShape)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("Kurang", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
            Text("Baik", fontSize = 11.sp, color = GreenDark, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
            Text("Lebih", fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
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
fun GrowthScreen(measures: List<Measure>, onAdd: () -> Unit = {}) {
    var type by remember { mutableStateOf(0) } // 0 = berat, 1 = tinggi
    var period by remember { mutableStateOf("6 bulan") }
    val take = when (period) { "3 bulan" -> 3; "6 bulan" -> 6; else -> 12 }
    val shown = measures.take(take)
    val isWeight = type == 0
    val values = shown.mapNotNull { (if (isWeight) it.weight else it.height).toNum() }.reversed()
    val unit = if (isWeight) "kg" else "cm"
    val color = if (isWeight) Green else Sky
    val change = delta(measures, { if (isWeight) it.weight else it.height }, unit)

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
        item {
            InfoNote(
                "Grafik ilustrasi pemantauan. Interpretasi status pertumbuhan perlu standar WHO dan tenaga kesehatan.",
                Modifier.padding(horizontal = ScreenPad)
            )
        }
        item { SectionHeader("Riwayat pengukuran", Modifier.padding(horizontal = ScreenPad)) }
        items(measures) { m -> MeasureRow(m, Modifier.padding(horizontal = ScreenPad)) }
    }
}

@Composable
private fun MeasureRow(m: Measure, modifier: Modifier = Modifier) {
    val parts = m.date.split(" ")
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
            Icon(Icons.Default.CheckCircle, "Tercatat", tint = Green, modifier = Modifier.size(20.dp))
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
    child: String, parent: String, count: Int, done: Int, total: Int,
    onPage: (String) -> Unit, onAddChild: () -> Unit, onLogout: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            GradientHeader(overlap = 44.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Profil Anak", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    HeaderIconButton(Icons.Default.Edit, "Ubah profil") {}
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
                    Text(child, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text("2 tahun 1 bulan • Perempuan", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                AppCard(radius = 24.dp, padding = PaddingValues(vertical = 16.dp), elevation = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniStat("Pemeriksaan", "$count", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Imunisasi", "$done/$total", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(32.dp).background(Line))
                        MiniStat("Usia", "25 bln", Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad)) {
                Text("Informasi anak", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                InfoLine(Icons.Default.Cake, "Tanggal lahir", "12 Mei 2023", Coral)
                InfoLine(Icons.Default.Face, "Jenis kelamin", "Perempuan", Pink)
                InfoLine(Icons.Default.FamilyRestroom, "Orang tua / wali", parent, Sky)
            }
        }
        item {
            AppCard(Modifier.padding(horizontal = ScreenPad), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                ProfileRow(Icons.Default.MedicalInformation, "Riwayat pemeriksaan", "$count catatan pemeriksaan", Green) { onPage("Pertumbuhan") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.Default.Vaccines, "Riwayat imunisasi", "$done dari $total tercatat selesai", Violet) { onPage("Imunisasi") }
                HorizontalDivider(color = Line)
                ProfileRow(Icons.Default.ShowChart, "Grafik pertumbuhan", "Pantau berat dan tinggi badan", Sky) { onPage("Pertumbuhan") }
            }
        }
        item { SoftButton("Tambah Anak", Modifier.padding(horizontal = ScreenPad), icon = Icons.Default.Add, onClick = onAddChild) }
        item { SoftButton("Keluar dari akun", Modifier.padding(horizontal = ScreenPad), icon = Icons.Default.Logout, color = Red, onClick = onLogout) }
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
fun AddMeasurementDialog(child: String, onDismiss: () -> Unit, onSave: (Measure) -> Unit) {
    var date by remember { mutableStateOf("09 Des 2026") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var head by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    FormDialog(
        title = "Tambah Pemeriksaan",
        subtitle = child,
        icon = Icons.Default.MonitorWeight,
        onDismiss = onDismiss,
        onConfirm = { if (weight.isNotBlank() && height.isNotBlank()) onSave(Measure(date, weight, height, head, note)) }
    ) {
        Field("Tanggal pemeriksaan", date, { date = it }, "Tanggal", leading = Icons.Default.CalendarMonth)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Field("Berat (kg)", weight, { weight = it }, "11,2", keyboardType = KeyboardType.Decimal) }
            Box(Modifier.weight(1f)) { Field("Tinggi (cm)", height, { height = it }, "82,5", keyboardType = KeyboardType.Decimal) }
        }
        Field("Lingkar kepala (cm)", head, { head = it }, "47,1", keyboardType = KeyboardType.Decimal)
        Field("Catatan pemeriksaan", note, { note = it }, "Opsional", singleLine = false, minLines = 2)
    }
}

@Composable
fun AddChildDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    FormDialog(
        title = "Tambah Anak",
        subtitle = "Saat ini: $current",
        icon = Icons.Default.ChildCare,
        onDismiss = onDismiss,
        onConfirm = { if (name.isNotBlank()) onSave(name) }
    ) {
        Field("Nama anak", name, { name = it }, "Nama lengkap", leading = Icons.Default.Person)
    }
}
