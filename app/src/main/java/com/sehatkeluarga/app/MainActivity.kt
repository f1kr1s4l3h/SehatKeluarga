package com.sehatkeluarga.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        Who.reader = { name ->
            assets.open("who/$name").bufferedReader().use { it.readText() }
        }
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

@Composable
private fun ParentApp(store: ServiceStore, parentName: String, onLogout: () -> Unit) {
    var page by remember { mutableStateOf("Beranda") }
    var servicePage by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddChild by remember { mutableStateOf(false) }
    var editingChild by remember { mutableStateOf<Child?>(null) }
    var activeId by remember { mutableStateOf(store.activeChildId) }

    val children = remember(version, parentName) { store.childrenOf(parentName) }
    val child = children.firstOrNull { it.id == activeId } ?: children.firstOrNull()
    val measures = remember(version, child?.id) { child?.let { store.loadMeasures(it.id) } ?: emptyList() }
    val status = remember(child, measures) { if (child != null && measures.isNotEmpty()) Growth.assess(child, measures.first()) else null }
    val given = remember(version, child?.id) { child?.let { store.loadVaccineDates(it.id) } ?: emptyMap() }
    val vaccines = remember(child, given) { if (child != null) Immunization.build(child, given, Day.today()) else emptyList() }
    val allMeasures = remember(children, version) { children.flatMap { store.loadMeasures(it.id) } }
    val alerts = remember(children, allMeasures, given, version) { Alerts.build(children, allMeasures, given, Day.today()) }
    val plan = remember(version, child?.id) { child?.let { store.loadPlan(it.id) } }

    if (editingChild != null) {
        BackHandler { editingChild = null }
    } else if (showAddChild) {
        BackHandler { showAddChild = false }
    } else if (showAdd) {
        BackHandler { showAdd = false }
    } else if (servicePage != null) {
        BackHandler { servicePage = null }
    } else if (page != "Beranda") {
        BackHandler { page = "Beranda" }
    }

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
                            parentName, children, child, measures, status, vaccines, alerts.size,
                            onSwitchChild = { id -> activeId = id; store.activeChildId = id },
                            onAddChild = { showAddChild = true },
                            onAdd = { showAdd = true },
                            onPage = { page = it },
                            onService = { page = "Layanan"; servicePage = it }
                        )
                        "Pertumbuhan" -> GrowthScreen(
                            child, measures, status,
                            onAdd = { showAdd = true },
                            onDelete = { m -> store.deleteMeasure(child.id, m); version++ }
                        )
                        "Imunisasi" -> VaccineScreen(child, vaccines) { key, date ->
                            store.markVaccine(child.id, key, date)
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
                        "Notifikasi" -> {
                            val context = androidx.compose.ui.platform.LocalContext.current
                            var canNotify by remember { mutableStateOf(Reminders.canNotify(context)) }
                            NotificationsScreen(
                                children = children,
                                measures = measures,
                                given = given,
                                events = store.events,
                                remindersOn = store.remindersOn,
                                canNotify = canNotify,
                                onRemindersOn = { store.remindersOn = it },
                                onRequestPermission = {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                        (context as? android.app.Activity)?.requestPermissions(
                                            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101
                                        )
                                    }
                                    canNotify = Reminders.canNotify(context)
                                },
                                onBack = { page = "Beranda" }
                            )
                        }
                        else -> ProfileScreen(
                            children, child, parentName, measures.size,
                            vaccines.count { it.status == "Sudah" }, vaccines.size,
                            onPage = { page = it },
                            onSwitchChild = { id -> activeId = id; store.activeChildId = id },
                            onEditChild = { editingChild = it },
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
                    initial = null,
                    canDelete = false,
                    onDismiss = { showAddChild = false },
                    onSave = { name, dob, gender, bw, bl ->
                        val created = store.addChild(name, dob, gender, bw, bl)
                        activeId = created.id
                        store.activeChildId = created.id
                        version++
                        showAddChild = false
                    }
                )
            }
            editingChild?.let { c ->
                ChildFormDialog(
                    initial = c,
                    canDelete = children.size > 1,
                    onDismiss = { editingChild = null },
                    onSave = { name, dob, gender, bw, bl ->
                        store.updateChild(c.id, name, dob, gender, bw, bl)
                        version++
                        editingChild = null
                    },
                    onDelete = {
                        store.deleteChild(c.id)
                        activeId = children.firstOrNull { it.id != c.id }?.id ?: ""
                        store.activeChildId = activeId
                        version++
                        editingChild = null
                    }
                )
            }
        }
    }
}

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
