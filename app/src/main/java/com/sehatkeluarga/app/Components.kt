package com.sehatkeluarga.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Jarak tepi standar untuk isi layar. */
internal val ScreenPad = 20.dp

/**
 * Header bergradien dengan sudut bawah membulat dan ornamen lingkaran.
 * [overlap] = tinggi bagian bawah konten yang "menumpang" keluar dari gradien
 * (misalnya kartu yang setengah berada di atas header).
 */
@Composable
fun GradientHeader(
    modifier: Modifier = Modifier,
    overlap: Dp = 0.dp,
    radius: Dp = 32.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val topInset = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val r = radius.toPx()
                val h = size.height - overlap.toPx()
                val shape = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f, top = -r, right = size.width, bottom = h,
                            cornerRadius = CornerRadius(r, r)
                        )
                    )
                }
                clipPath(shape) {
                    drawRect(BrandGradient, size = Size(size.width, h))
                }
                // ornamen lembut (tidak masuk ke area status bar agar menyatu dengan StatusBarScrim)
                clipPath(shape) { clipRect(top = topInset) {
                    drawCircle(Color.White.copy(alpha = .09f), radius = size.width * .42f, center = Offset(size.width * .95f, h * .05f))
                    drawCircle(Color.White.copy(alpha = .06f), radius = size.width * .28f, center = Offset(size.width * .08f, h * .98f))
                    drawCircle(Mint.copy(alpha = .18f), radius = size.width * .12f, center = Offset(size.width * .78f, h * .78f))
                } }
            }
            .statusBarsPadding()
            .padding(horizontal = ScreenPad)
            .padding(top = 12.dp),
        content = content
    )
}

/**
 * Latar status bar bergradien. Diletakkan paling atas agar ikon status bar (putih)
 * tetap terbaca saat konten digulir ke atas.
 */
@Composable
fun BoxScope.StatusBarScrim() {
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(BrandGradient)
    )
}

/** Tombol ikon bulat transparan untuk dipakai di atas header gradien. */
@Composable
fun HeaderIconButton(icon: ImageVector, description: String?, onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = .18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = Color.White, modifier = Modifier.size(22.dp)) }
}

/** Kartu putih dengan bayangan lembut berwarna. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Color.White,
    radius: Dp = 22.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    elevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .shadow(elevation, shape, ambientColor = GreenDeep.copy(alpha = .10f), spotColor = GreenDeep.copy(alpha = .14f))
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** Ikon dalam kotak membulat berwarna lembut. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color = Green, size: Dp = 44.dp, iconSize: Dp = 22.dp, radius: Dp = 14.dp, solid: Boolean = false) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(if (solid) tint else tint.copy(alpha = .13f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = if (solid) Color.White else tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action, color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/** Tombol utama bergradien. */
@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(14.dp, shape, ambientColor = Green.copy(alpha = .35f), spotColor = Green.copy(alpha = .45f))
            .clip(shape)
            .background(ButtonGradient)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Tombol sekunder bergaris. */
@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Green, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(color.copy(alpha = .08f))
            .border(1.dp, color.copy(alpha = .25f), shape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/**
 * Kontrol segmen berbentuk pil. [onDark] = true bila diletakkan di atas header gradien.
 */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val track = if (onDark) Color.White.copy(alpha = .16f) else Color(0xFFE9EFED)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(track)
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            val bg by animateColorAsState(if (active) Color.White else Color.Transparent, tween(220), label = "segBg")
            val fg by animateColorAsState(
                when {
                    active -> GreenDark
                    onDark -> Color.White.copy(alpha = .9f)
                    else -> Muted
                }, tween(220), label = "segFg"
            )
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = fg, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Chip pil sederhana untuk filter. */
@Composable
fun PillChip(text: String, selected: Boolean, onClick: () -> Unit, color: Color = Green) {
    val bg by animateColorAsState(if (selected) color else Color.White, tween(200), label = "chipBg")
    val fg by animateColorAsState(if (selected) Color.White else Muted, tween(200), label = "chipFg")
    Text(
        text,
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) Color.Transparent else Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    )
}

/** Label status kecil. */
@Composable
fun Tag(text: String, color: Color) {
    Text(
        text, fontSize = 10.sp, color = color, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = .12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier, icon: ImageVector? = null, tint: Color = Green) {
    AppCard(modifier, padding = PaddingValues(14.dp), radius = 20.dp, elevation = 6.dp) {
        if (icon != null) { IconBadge(icon, tint, size = 34.dp, iconSize = 18.dp, radius = 11.dp); Spacer(Modifier.height(10.dp)) }
        Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, fontSize = 11.sp, color = Muted, maxLines = 2)
    }
}

/** Catatan/penafian kecil dengan ikon info. */
@Composable
fun InfoNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFEAF1EF))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Default.Info, null, tint = Muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 11.sp, color = Muted, lineHeight = 16.sp)
    }
}

/** Kolom isian dengan gaya seragam. */
@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    readOnly: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        readOnly = readOnly,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Muted.copy(alpha = .6f)) },
        leadingIcon = if (leading != null) { { Icon(leading, null, tint = Green) } } else null,
        trailingIcon = trailing,
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Green,
            unfocusedBorderColor = Line,
            focusedLabelColor = Green,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color(0xFFF8FAF9),
            cursorColor = Green
        )
    )
}

@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange, colors = CheckboxDefaults.colors(checkedColor = Green, uncheckedColor = Color(0xFFB8C6C1)))
        Text(label, fontSize = 13.sp, color = Ink)
    }
}

/** Dialog formulir modern dengan ikon di atas judul. */
@Composable
fun FormDialog(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    confirmText: String = "Simpan",
    onConfirm: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        icon = { IconBadge(icon, Green, size = 52.dp, iconSize = 26.dp, radius = 18.dp) },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 20.sp)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = Green, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
            ) { Text(confirmText, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Muted) } }
    )
}

/** Batang progres membulat. */
@Composable
fun SoftProgress(progress: Float, color: Color, modifier: Modifier = Modifier, track: Color = color.copy(alpha = .14f), height: Dp = 8.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "progress")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(color.copy(alpha = .75f), color))))
    }
}

/** Cincin progres untuk ringkasan (mis. kelengkapan imunisasi). */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, size: Dp = 84.dp, stroke: Dp = 9.dp, color: Color = Color.White, track: Color = Color.White.copy(alpha = .22f), center: @Composable () -> Unit = {}) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, 0f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw))
            drawArc(color, -90f, 360f * p, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        }
        center()
    }
}

/**
 * Grafik garis halus dengan area gradien. [values] berurutan dari lama ke baru.
 */
@Composable
fun GrowthChart(values: List<Float>, modifier: Modifier = Modifier, color: Color = Green, height: Dp = 170.dp) {
    val data = if (values.size >= 2) values else listOf(10.4f, 10.6f, 10.7f, 10.9f, 11.0f, 11.2f)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val padTop = 14.dp.toPx(); val padBottom = 10.dp.toPx(); val padX = 8.dp.toPx()
        val w = size.width - padX * 2
        val h = size.height - padTop - padBottom
        val min = data.min(); val max = data.max()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val lo = min - span * .25f; val hi = max + span * .25f

        // garis grid putus-putus
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
        for (i in 0..3) {
            val y = padTop + h * i / 3f
            drawLine(Line, Offset(padX, y), Offset(size.width - padX, y), 2f, pathEffect = dash)
        }

        val pts = data.mapIndexed { i, v ->
            Offset(padX + w * i / (data.size - 1), padTop + h * (1f - (v - lo) / (hi - lo)))
        }
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]; val p1 = pts[i]
                val cx = (p0.x + p1.x) / 2
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .28f), color.copy(alpha = 0f)), startY = padTop, endY = size.height))
        drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        pts.forEachIndexed { i, p ->
            val last = i == pts.lastIndex
            if (last) drawCircle(color.copy(alpha = .18f), 11.dp.toPx(), p)
            drawCircle(Color.White, (if (last) 6f else 4.5f).dp.toPx(), p)
            drawCircle(color, (if (last) 4f else 2.8f).dp.toPx(), p)
        }
    }
}

/** Ubah "11,2" menjadi 11.2f. */
internal fun String.toNum(): Float? = replace(',', '.').trim().toFloatOrNull()

/** Format angka dengan koma desimal Indonesia. */
internal fun Float.fmt1(): String = String.format(java.util.Locale.US, "%.1f", this).replace('.', ',')

// ==================================================================
// Komponen tambahan (versi 3)
// ==================================================================

/**
 * Kolom tanggal yang membuka kalender Material3 saat disentuh.
 * Nilai disimpan dalam format aplikasi, mis. "12 Mei 2023".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "Pilih tanggal",
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Field(
            label, value, {}, placeholder,
            leading = Icons.Default.CalendarMonth,
            readOnly = true,
            trailing = { Icon(Icons.Default.EditCalendar, "Pilih tanggal", tint = Green) }
        )
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable { open = true }
        )
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = idDateToMillis(value) ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(millisToIdDate(it)) }
                    open = false
                }) { Text("Pilih", color = Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Batal", color = Muted) } },
            colors = DatePickerDefaults.colors(containerColor = Color.White)
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = Color.White,
                    selectedDayContainerColor = Green,
                    todayDateBorderColor = Green
                )
            )
        }
    }
}

/** Avatar bulat berisi inisial nama anak; warna mengikuti jenis kelamin. */
@Composable
fun ChildAvatar(name: String, gender: String, size: Dp = 46.dp) {
    val colors = if (gender.startsWith("L", ignoreCase = true))
        listOf(Color(0xFFBBDDFF), Color(0xFF7FB6F2)) else listOf(Color(0xFFFFD6C9), Color(0xFFFFB199))
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase(),
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value / 2.6f).sp
        )
    }
}

/** Tampilan saat daftar kosong. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tint: Color = Green
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(icon, tint, size = 64.dp, iconSize = 32.dp, radius = 22.dp)
        Spacer(Modifier.height(12.dp))
        Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = 12.sp, color = Muted, textAlign = TextAlign.Center, lineHeight = 18.sp)
    }
}

/** Baris "label — nilai" untuk layar rincian. */
@Composable
fun KeyValue(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 12.sp, color = Muted, modifier = Modifier.width(118.dp))
        Text(
            value.ifBlank { "-" }, fontSize = 13.sp, color = Ink,
            fontWeight = FontWeight.Medium, lineHeight = 19.sp, modifier = Modifier.weight(1f)
        )
    }
}

/** Kotak informasi berwarna dengan ikon, dipakai untuk sorotan di layar rincian. */
@Composable
fun HighlightBox(icon: ImageVector, title: String, body: String, tint: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = .09f))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint)
            if (body.isNotBlank()) Text(body, fontSize = 12.sp, color = Ink, lineHeight = 18.sp)
        }
    }
}

/** Card peringatan ketika TB atau BB anak tidak ideal. */
@Composable
fun WarningBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    color: Color = Coral
) {
    AppCard(
        modifier = modifier,
        color = color.copy(alpha = .08f),
        radius = 20.dp,
        padding = PaddingValues(16.dp),
        elevation = 0.dp
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(Icons.Default.Warning, color, size = 38.dp, iconSize = 22.dp, radius = 12.dp, solid = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(message, fontSize = 12.sp, color = Ink.copy(alpha = .85f), lineHeight = 17.sp)
            }
        }
    }
}

/** Satu tujuan pada navigasi bawah. */
data class NavItem(val id: String, val icon: ImageVector, val label: String)

/** Navigasi bawah dengan indikator pil beranimasi. */
@Composable
fun AppBottomBar(items: List<NavItem>, current: String, onSelect: (String) -> Unit) {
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
            items.forEach { item ->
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
                    Text(
                        item.label, fontSize = 11.sp, color = tint,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1
                    )
                }
            }
        }
    }
}
