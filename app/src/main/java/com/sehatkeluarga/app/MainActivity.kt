package com.sehatkeluarga.app

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Layar tampil penuh hingga ke bawah status bar agar header gradien terlihat menyatu.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        // Tabel standar WHO dibaca dari assets/who/*.csv
        Who.reader = { name -> assets.open("who/$name").bufferedReader().use { it.readText() } }
        Reminders.ensureChannel(this)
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
    val repo = remember { AppRepo(prefs) }
    val store = remember { ServiceStore(prefs) }

    var loggedIn by remember { mutableStateOf(prefs.getBoolean("logged", false)) }
    var page by remember { mutableStateOf("Beranda") }
    var parentName by remember { mutableStateOf(prefs.getString("parent", "Ibu Anisa") ?: "Ibu Anisa") }
    var children by remember { mutableStateOf(repo.loadChildren()) }
    var activeId by remember { mutableStateOf(repo.activeChildId(children)) }
    var allMeasures by remember { mutableStateOf(repo.loadMeasures(children.first().id)) }
    var given by remember { mutableStateOf(repo.loadGiven()) }
    var remindersOn by remember { mutableStateOf(repo.remindersOn) }
    var showAdd by remember { mutableStateOf(false) }
    var childDialog by remember { mutableStateOf<Child?>(null) }   // anak yang sedang diubah
    var showAddChild by remember { mutableStateOf(false) }
    var servicePage by remember { mutableStateOf<String?>(null) }

    // Izin notifikasi (Android 13+)
    var notifTick by remember { mutableStateOf(0) }
    var permDenied by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permDenied = !granted
        notifTick++
        if (granted) Reminders.rescheduleAll(context)
    }
    val canNotify = remember(notifTick, page) { Reminders.canNotify(context) }
    val requestPermission = {
        if (Build.VERSION.SDK_INT >= 33 && !permDenied) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else openNotificationSettings(context)
    }
    LaunchedEffect(loggedIn) {
        if (loggedIn && Build.VERSION.SDK_INT >= 33 && !canNotify && !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Jadwalkan ulang alarm setiap data yang mempengaruhi pengingat berubah.
    LaunchedEffect(loggedIn, children, given, remindersOn) {
        if (loggedIn) Reminders.rescheduleAll(context)
    }

    val child = children.firstOrNull { it.id == activeId } ?: children.first()
    val measures = remember(allMeasures, child.id) { allMeasures.filter { it.childId == child.id }.newestFirst() }
    val today = Day.today()
    val vaccines = remember(child, given, today) { Immunization.build(child, given, today) }
    val status = remember(child, measures) { measures.firstOrNull()?.let { Growth.assess(child, it) } }
    val alerts = remember(children, allMeasures, given, today) { Alerts.build(children, allMeasures, given, today) }

    fun addMeasure(m: Measure) {
        allMeasures = allMeasures + m.copy(childId = child.id)
        repo.saveMeasures(allMeasures)
    }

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
                                parentName, children, child, measures, status, vaccines, alerts.size,
                                onSwitchChild = { activeId = it; repo.setActiveChild(it) },
                                onAddChild = { showAddChild = true },
                                onAdd = { showAdd = true },
                                onPage = { page = it },
                                onService = { page = "Layanan"; servicePage = it }
                            )
                            "Pertumbuhan" -> GrowthScreen(child, measures, status, onAdd = { showAdd = true }, onDelete = { m ->
                                allMeasures = allMeasures - m
                                repo.saveMeasures(allMeasures)
                            })
                            "Imunisasi" -> VaccineScreen(child, vaccines) { key, date ->
                                val k = Immunization.givenKey(child.id, key)
                                given = if (date == null) given - k else given + (k to date)
                                repo.saveGiven(given)
                            }
                            "Notifikasi" -> NotificationsScreen(
                                children, allMeasures, given, store.loadEvents(), remindersOn, canNotify,
                                onRemindersOn = { remindersOn = it; repo.remindersOn = it },
                                onRequestPermission = requestPermission,
                                onBack = { page = "Beranda" }
                            )
                            "Layanan" -> when (service) {
                                "Posyandu" -> PosyanduScreen(store, child, onAddMeasure = { m -> addMeasure(m) }, onBack = { servicePage = null })
                                "MBG" -> MbgScreen(store, onBack = { servicePage = null })
                                else -> ServiceHubScreen(onOpen = { servicePage = it })
                            }
                            else -> ProfileScreen(
                                children, child, parentName, measures.size,
                                vaccines.count { it.status == "Sudah" }, vaccines.size,
                                onPage = { page = it },
                                onSwitchChild = { activeId = it; repo.setActiveChild(it) },
                                onEditChild = { childDialog = it },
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
                        AddMeasurementDialog(child, onDismiss = { showAdd = false }, onSave = { m ->
                            addMeasure(m)
                            showAdd = false
                        })
                    }
                    if (showAddChild) {
                        ChildFormDialog(null, canDelete = false, onDismiss = { showAddChild = false },
                            onSave = { name, dob, gender, bw, bl ->
                                val c = Child(repo.newChildId(), name, dob, gender, bw, bl)
                                children = children + c
                                repo.saveChildren(children)
                                activeId = c.id
                                repo.setActiveChild(c.id)
                                showAddChild = false
                            })
                    }
                    childDialog?.let { editing ->
                        ChildFormDialog(editing, canDelete = children.size > 1, onDismiss = { childDialog = null },
                            onSave = { name, dob, gender, bw, bl ->
                                children = children.map { if (it.id == editing.id) it.copy(name = name, dob = dob, gender = gender, birthWeight = bw, birthLength = bl) else it }
                                repo.saveChildren(children)
                                childDialog = null
                            },
                            onDelete = {
                                children = children.filterNot { it.id == editing.id }
                                allMeasures = allMeasures.filterNot { it.childId == editing.id }
                                given = given.filterKeys { !it.startsWith(editing.id + "|") }
                                repo.saveChildren(children); repo.saveMeasures(allMeasures); repo.saveGiven(given)
                                if (activeId == editing.id) { activeId = children.first().id; repo.setActiveChild(activeId) }
                                childDialog = null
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
