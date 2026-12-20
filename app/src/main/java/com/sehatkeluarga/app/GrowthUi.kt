package com.sehatkeluarga.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Level.color(): Color = when (this) {
    Level.GOOD -> Green
    Level.WARN -> Orange
    Level.BAD -> Red
    Level.NA -> Muted
}

/**
 * Grafik pertumbuhan dengan kurva standar WHO di belakang titik-titik anak.
 * [indicator] "wfa" (berat menurut umur) atau "lhfa" (panjang/tinggi menurut umur).
 * [points] = (usia dalam bulan, nilai) berurutan dari lama ke baru.
 */
@Composable
fun WhoChart(
    sex: String,
    indicator: String,
    points: List<Pair<Float, Float>>,
    color: Color,
    startMonth: Float,
    endMonth: Float,
    modifier: Modifier = Modifier,
    height: Dp = 240.dp
) {
    val tm = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 9.sp, color = Muted)
    val zs = listOf(3.0 to Red, 2.0 to Orange, 0.0 to Green, -2.0 to Orange, -3.0 to Red)
    val curves = remember(sex, indicator, startMonth, endMonth) {
        zs.map { (z, _) -> Growth.curve(indicator, sex, z, startMonth, endMonth, 0.5f) }
    }
    val visible = points.filter { it.first in startMonth..endMonth }

    Canvas(modifier.fillMaxWidth().height(height)) {
        val padL = 8.dp.toPx(); val padR = 30.dp.toPx(); val padT = 10.dp.toPx(); val padB = 20.dp.toPx()
        val w = size.width - padL - padR; val h = size.height - padT - padB
        if (curves.any { it.isEmpty() }) return@Canvas
        val all = curves.flatten().map { it.second } + visible.map { it.second }
        val lo0 = all.min(); val hi0 = all.max()
        val pad = (hi0 - lo0) * .04f
        val lo = lo0 - pad; val hi = hi0 + pad
        val span = (endMonth - startMonth).coerceAtLeast(1f)
        fun fx(mo: Float) = padL + w * (mo - startMonth) / span
        fun fy(v: Float) = padT + h * (1f - (v - lo) / (hi - lo))

        // pita normal (-2 SD .. +2 SD)
        val upper = curves[1]; val lower = curves[3]
        val band = Path().apply {
            moveTo(fx(upper.first().first), fy(upper.first().second))
            upper.drop(1).forEach { lineTo(fx(it.first), fy(it.second)) }
            lower.reversed().forEach { lineTo(fx(it.first), fy(it.second)) }
            close()
        }
        drawPath(band, Green.copy(alpha = .10f))

        // sumbu waktu
        val tick = when { span <= 14f -> 2; span <= 30f -> 6; else -> 12 }
        var t = (Math.ceil((startMonth / tick).toDouble()) * tick).toInt()
        while (t <= endMonth) {
            val x = fx(t.toFloat())
            drawLine(Line, Offset(x, padT), Offset(x, padT + h), 1.5f)
            val txt = tm.measure("$t", labelStyle)
            drawText(txt, topLeft = Offset(x - txt.size.width / 2f, padT + h + 4.dp.toPx()))
            t += tick
        }
        val unit = tm.measure("bulan", labelStyle)
        drawText(unit, topLeft = Offset(size.width - unit.size.width, padT + h + 4.dp.toPx()))

        // kurva WHO
        val names = listOf("+3", "+2", "0", "−2", "−3")
        curves.forEachIndexed { i, c ->
            val col = zs[i].second
            val path = Path().apply {
                c.forEachIndexed { j, p -> if (j == 0) moveTo(fx(p.first), fy(p.second)) else lineTo(fx(p.first), fy(p.second)) }
            }
            val isMedian = zs[i].first == 0.0
            drawPath(
                path, col.copy(alpha = if (isMedian) .9f else .7f),
                style = Stroke(
                    width = (if (isMedian) 1.8f else 1.2f).dp.toPx(),
                    pathEffect = if (zs[i].first.let { kotlin.math.abs(it) == 3.0 }) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                )
            )
            val end = c.last()
            val lab = tm.measure(names[i], TextStyle(fontSize = 9.sp, color = col, fontWeight = FontWeight.Bold))
            drawText(lab, topLeft = Offset(fx(end.first) + 4.dp.toPx(), fy(end.second) - lab.size.height / 2f))
        }

        // data anak
        if (visible.isNotEmpty()) {
            val pts = visible.map { Offset(fx(it.first), fy(it.second)) }
            if (pts.size > 1) {
                val line = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
            pts.forEachIndexed { i, p ->
                val last = i == pts.lastIndex
                if (last) drawCircle(color.copy(alpha = .2f), 11.dp.toPx(), p)
                drawCircle(Color.White, (if (last) 6.5f else 5f).dp.toPx(), p)
                drawCircle(color, (if (last) 4.5f else 3.2f).dp.toPx(), p)
            }
        }
    }
}

@Composable
fun ChartLegend(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendDot(Green, "Median WHO")
        LegendDot(Orange, "±2 SD")
        LegendDot(Red, "±3 SD")
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 10.sp, color = Muted)
    }
}

/** Kotak status gizi untuk satu indikator: judul, z-score, dan kategori berwarna. */
@Composable
fun IndicatorRow(r: IndicatorResult) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(r.level.color()))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, fontSize = 11.sp, color = Muted)
            Text(r.category, fontSize = 13.sp, color = Ink, fontWeight = FontWeight.SemiBold)
        }
        if (r.z != null) Tag("z = ${fmtZ(r.z)}", r.level.color())
    }
}

fun fmtZ(z: Double): String {
    val s = String.format(java.util.Locale.US, "%.2f", z).replace('.', ',')
    return if (z > 0) "+$s" else s.replace("-", "−")
}

/** Kolom tanggal dengan pemilih kalender. Nilai berformat "18 Jun 2025". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, maxToday: Boolean = true) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(Icons.Default.CalendarMonth, null, tint = Green) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Green, unfocusedBorderColor = Line, focusedLabelColor = Green,
                focusedContainerColor = Color.White, unfocusedContainerColor = Color(0xFFF8FAF9)
            )
        )
        // lapisan transparan agar seluruh kolom bisa diketuk
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(16.dp)).clickable { open = true })
    }
    if (open) {
        val initial = (Day.parse(value) ?: Day.today()).epoch() * 86_400_000L
        val todayMs = Day.today().epoch() * 86_400_000L
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !maxToday || utcTimeMillis <= todayMs
            }
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Day.fromEpoch(Math.floorDiv(it, 86_400_000L)).str()) }
                    open = false
                }) { Text("Pilih", color = Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Batal", color = Muted) } },
            colors = DatePickerDefaults.colors(containerColor = Color.White)
        ) { DatePicker(state = state, colors = DatePickerDefaults.colors(containerColor = Color.White, selectedDayContainerColor = Green, todayContentColor = Green, todayDateBorderColor = Green)) }
    }
}
