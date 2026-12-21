package com.sehatkeluarga.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Satu pengingat terjadwal. [label] mis. "H-3", "Besok", "Hari ini". */
data class ReminderItem(
    val key: String,
    val whenMs: Long,
    val day: Day,
    val label: String,
    val title: String,
    val text: String
)

/** Menyusun daftar pengingat (murni, tanpa Android) agar mudah diuji. */
object ReminderPlanner {
    const val HORIZON_DAYS = 45
    private const val NOTIFY_HOUR = 8

    fun plan(
        children: List<Child>,
        given: Map<String, String>,
        events: List<PosyanduEvent>,
        today: Day,
        nowMs: Long
    ): List<ReminderItem> {
        val out = ArrayList<ReminderItem>()
        val horizon = today.plusDays(HORIZON_DAYS)

        fun add(key: String, day: Day, hour: Int, min: Int, label: String, title: String, text: String) {
            val at = day.atMillis(hour, min)
            if (at > nowMs && day <= horizon) out += ReminderItem(key, at, day, label, title, text)
        }

        // Imunisasi: H-3, H-1, dan hari-H pukul 08.00. Jika sudah jatuh tempo tapi belum terlewat: ingatkan sekali.
        children.forEach { c ->
            Immunization.build(c, given, today).filter { it.status == "Belum" }.forEach { v ->
                val base = "vac|${c.id}|${v.key}"
                val title = "Imunisasi ${c.name}"
                if (v.daysToDue >= 0) {
                    add("$base|-3", v.due.plusDays(-3), NOTIFY_HOUR, 0, "H-3", title, "${v.def.name} dijadwalkan 3 hari lagi (${v.due.str()}).")
                    add("$base|-1", v.due.plusDays(-1), NOTIFY_HOUR, 0, "Besok", title, "${v.def.name} dijadwalkan besok (${v.due.str()}).")
                    add("$base|0", v.due, NOTIFY_HOUR, 0, "Hari ini", title, "${v.def.name} dijadwalkan hari ini.")
                } else {
                    add("$base|late0", today, NOTIFY_HOUR, 0, "Jatuh tempo", title, "${v.def.name} sudah jatuh tempo ${-v.daysToDue} hari. Segera ke Posyandu/Puskesmas.")
                    add("$base|late1", today.plusDays(1), NOTIFY_HOUR, 0, "Jatuh tempo", title, "${v.def.name} sudah jatuh tempo. Segera ke Posyandu/Puskesmas.")
                }
            }
        }

        // Kegiatan Posyandu yang diberi tanda pengingat.
        events.filter { it.remind }.forEach { e ->
            val day = Day.parse(e.date) ?: return@forEach
            val (h, m) = parseTime(e.time) ?: (NOTIFY_HOUR to 0)
            val base = "evt|${e.title}|${e.date}"
            add("$base|-1", day.plusDays(-1), NOTIFY_HOUR, 0, "Besok", "Posyandu besok", "${e.title} • ${e.time} di ${e.place}.")
            val start = day.atMillis(h, m) - 60 * 60 * 1000L
            if (start > nowMs && day <= horizon) {
                out += ReminderItem("$base|0", start, day, "1 jam lagi", "Posyandu 1 jam lagi", "${e.title} • ${e.time} di ${e.place}.")
            }
        }

        // Bulan vitamin A (Februari & Agustus) untuk anak 6–59 bulan: pengingat tanggal 1 pukul 08.00.
        listOf(today.y, today.y + 1).forEach { y ->
            listOf(2, 8).forEach { mo ->
                val d = Day(y, mo, 1)
                children.forEach { c ->
                    val dob = Day.parse(c.dob) ?: return@forEach
                    val age = dob.ageMonthsAt(d)
                    if (age in 6..59) add("vita|${c.id}|${d.str()}", d, NOTIFY_HOUR, 0, "Bulan vitamin A", "Vitamin A untuk ${c.name}", "Bulan pemberian vitamin A. Datang ke Posyandu untuk kapsul vitamin A.")
                }
            }
        }
        return out.sortedBy { it.whenMs }
    }
}

object Reminders {
    const val CHANNEL = "sehat_reminder"
    private const val ACTION = "com.sehatkeluarga.app.REMINDER"
    private const val KEYS = "alarm_keys"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Pengingat kesehatan", NotificationManager.IMPORTANCE_HIGH)
                        .apply { description = "Imunisasi, kegiatan Posyandu, dan vitamin A" }
                )
            }
        }
    }

    fun canNotify(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    /** Menampilkan notifikasi sekarang juga (dipakai receiver dan tombol uji). */
    @SuppressLint("MissingPermission")
    fun show(ctx: Context, id: Int, title: String, text: String) {
        ensureChannel(ctx)
        if (!canNotify(ctx)) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sehat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(id, n) } catch (_: SecurityException) { }
    }

    private fun pending(ctx: Context, key: String, title: String?, text: String?, create: Boolean): PendingIntent? {
        val intent = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION)
        if (title != null) intent.putExtra("title", title).putExtra("text", text).putExtra("id", key.hashCode())
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(ctx, key.hashCode(), intent, flags)
    }

    private fun scheduleAt(ctx: Context, key: String, whenMs: Long, title: String, text: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, key, title, text, create = true) ?: return
        // Alarm tidak-presisi yang tetap berbunyi saat Doze: tidak butuh izin alarm tepat.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
    }

    private fun cancelAll(ctx: Context) {
        val prefs = ctx.getSharedPreferences("sehatkeluarga", Context.MODE_PRIVATE)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        prefs.getStringSet(KEYS, emptySet())?.forEach { key ->
            pending(ctx, key, null, null, create = false)?.let { am.cancel(it); it.cancel() }
        }
        prefs.edit().putStringSet(KEYS, emptySet()).apply()
    }

    /** Menjadwalkan ulang semua alarm dari data tersimpan. Aman dipanggil berulang. */
    fun rescheduleAll(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences("sehatkeluarga", Context.MODE_PRIVATE)
        cancelAll(app)
        val repo = AppRepo(prefs)
        if (!repo.remindersOn) return
        val children = repo.loadChildren()
        val items = ReminderPlanner.plan(children, repo.loadGiven(), ServiceStore(prefs).loadEvents(), Day.today(), System.currentTimeMillis())
        val keys = HashSet<String>()
        items.forEach { scheduleAt(app, it.key, it.whenMs, it.title, it.text); keys += it.key }
        prefs.edit().putStringSet(KEYS, keys).apply()
    }

    /** Alarm uji: berbunyi [seconds] detik lagi lewat jalur alarm yang sama dengan pengingat asli. */
    fun scheduleTest(ctx: Context, seconds: Int) {
        scheduleAt(ctx.applicationContext, "test|alarm", System.currentTimeMillis() + seconds * 1000L,
            "Notifikasi uji (alarm)", "Jalur alarm pengingat SehatKeluarga berfungsi.")
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        Reminders.show(context, intent.getIntExtra("id", 0), title, intent.getStringExtra("text") ?: "")
    }
}

/** Setelah HP restart, alarm hilang, jadi dijadwalkan ulang. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.rescheduleAll(context)
    }
}
