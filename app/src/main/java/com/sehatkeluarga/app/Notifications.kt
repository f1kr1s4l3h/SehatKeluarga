package com.sehatkeluarga.app

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pusat notifikasi: pengaturan pengingat, uji notifikasi, peringatan aktif, dan daftar pengingat terjadwal. */
@Composable
fun NotificationsScreen(
    children: List<Child>,
    measures: List<Measure>,
    given: Map<String, String>,
    events: List<PosyanduEvent>,
    remindersOn: Boolean,
    canNotify: Boolean,
    onRemindersOn: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val today = Day.today()
    val alerts = remember(children, measures, given, today) { Alerts.build(children, measures, given, today) }
    val planned = remember(children, given, events, remindersOn, today) {
        if (remindersOn) ReminderPlanner.plan(children, given, events, today, System.currentTimeMillis()) else emptyList()
    }
    var testInfo by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize()) {
        ServiceHeader("Notifikasi", "Pengingat & peringatan", onBack, icon = Icons.Default.Notifications)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPad, end = ScreenPad, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard(radius = 22.dp, padding = PaddingValues(16.dp), elevation = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.NotificationsActive, Green, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Pengingat otomatis", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                            Text("Imunisasi H-3, H-1 & hari-H, kegiatan Posyandu, vitamin A", fontSize = 11.sp, color = Muted, lineHeight = 15.sp)
                        }
                        Switch(
                            checked = remindersOn, onCheckedChange = onRemindersOn,
                            colors = SwitchDefaults.colors(checkedTrackColor = Green, uncheckedTrackColor = Bg, uncheckedBorderColor = Line, uncheckedThumbColor = Color(0xFFB8C6C1))
                        )
                    }
                    if (!canNotify) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth().background(Orange.copy(alpha = .10f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.NotificationsOff, null, tint = Orange, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Izin notifikasi belum aktif, pengingat tidak akan muncul.", fontSize = 12.sp, color = Ink, modifier = Modifier.weight(1f))
                            TextButton(onClick = onRequestPermission) { Text("Izinkan", color = Orange, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            item {
                AppCard(radius = 22.dp, padding = PaddingValues(16.dp), elevation = 6.dp) {
                    Text("Uji notifikasi", fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                    Text("Pastikan notifikasi sampai di perangkat Anda.", fontSize = 12.sp, color = Muted)
                    Spacer(Modifier.height(12.dp))
                    SoftButton("Kirim notifikasi uji sekarang", icon = Icons.Default.Send) {
                        if (canNotify) {
                            Reminders.show(context, 7001, "Notifikasi uji", "Pengingat SehatKeluarga berfungsi dengan baik.")
                            testInfo = "Notifikasi dikirim. Turunkan bilah notifikasi untuk melihatnya."
                        } else testInfo = "Izin notifikasi belum aktif. Ketuk \"Izinkan\" di atas."
                    }
                    Spacer(Modifier.height(8.dp))
                    SoftButton("Jadwalkan notifikasi uji (1 menit)", icon = Icons.Default.Alarm) {
                        Reminders.ensureChannel(context)
                        Reminders.scheduleTest(context, 60)
                        testInfo = "Alarm dijadwalkan. Tutup aplikasi dan tunggu sekitar 1 menit (bisa tertunda beberapa menit saat HP hemat daya)."
                    }
                    if (testInfo != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(testInfo!!, fontSize = 12.sp, color = GreenDark)
                    }
                }
            }

            item { SectionHeader("Perlu perhatian (${alerts.size})") }
            if (alerts.isEmpty()) {
                item { InfoNote("Tidak ada peringatan. Imunisasi dan status gizi anak dalam kondisi baik.") }
            }
            items(alerts) { a ->
                AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 6.dp) {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBadge(if (a.level == Level.BAD) Icons.Default.ErrorOutline else Icons.Default.WarningAmber, a.level.color(), size = 40.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.childName, fontSize = 11.sp, color = Muted)
                            Text(a.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                            Text(a.detail, fontSize = 12.sp, color = Muted, lineHeight = 16.sp)
                        }
                    }
                }
            }

            item { SectionHeader("Pengingat terjadwal (${planned.size})") }
            if (planned.isEmpty()) {
                item { InfoNote(if (remindersOn) "Tidak ada pengingat dalam ${ReminderPlanner.HORIZON_DAYS} hari ke depan." else "Pengingat otomatis sedang dimatikan.") }
            }
            items(planned.take(30)) { r ->
                AppCard(radius = 20.dp, padding = PaddingValues(14.dp), elevation = 4.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.Schedule, Violet, size = 40.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                            Text(r.text, fontSize = 12.sp, color = Muted, lineHeight = 16.sp)
                            Text(
                                java.text.SimpleDateFormat("dd MMM yyyy, HH.mm", java.util.Locale("id", "ID")).format(java.util.Date(r.whenMs)),
                                fontSize = 11.sp, color = Green, fontWeight = FontWeight.SemiBold
                            )
                        }
                        Tag(r.label, Violet)
                    }
                }
            }
        }
    }
}

/** Membuka layar pengaturan notifikasi aplikasi. */
fun openNotificationSettings(context: android.content.Context) {
    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(i) } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
