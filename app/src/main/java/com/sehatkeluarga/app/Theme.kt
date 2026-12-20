package com.sehatkeluarga.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- Palet utama ----------
// Nama lama (Green, Pale, Bg, dst.) dipertahankan agar seluruh kode tetap kompatibel.
internal val Green = Color(0xFF0FA47A)       // primer: hijau zamrud segar
internal val GreenDark = Color(0xFF0A7A5C)
internal val GreenDeep = Color(0xFF075A47)
internal val Mint = Color(0xFF34D6A4)
internal val Pale = Color(0xFFE3F7EF)        // latar lembut untuk ikon/chip
internal val Bg = Color(0xFFF3F6F5)          // latar aplikasi
internal val Ink = Color(0xFF0F2A22)         // teks utama
internal val Muted = Color(0xFF6B7F78)       // teks sekunder
internal val Line = Color(0xFFE6ECEA)        // garis/pemisah
internal val Orange = Color(0xFFF59E0B)
internal val Red = Color(0xFFEF5350)
internal val Coral = Color(0xFFFF7A59)
internal val Sky = Color(0xFF3B82F6)
internal val Violet = Color(0xFF8B5CF6)
internal val Pink = Color(0xFFEC4899)

/** Gradien khas aplikasi untuk header & tombol utama. */
internal val BrandGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF14B88A), Color(0xFF0A8F72), Color(0xFF07705A)),
    start = Offset(0f, 0f),
    end = Offset(1200f, 900f)
)
internal val ButtonGradient = Brush.horizontalGradient(listOf(Color(0xFF17C08F), Color(0xFF0A8F72)))

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.1.sp)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SehatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green,
            onPrimary = Color.White,
            primaryContainer = Pale,
            onPrimaryContainer = GreenDeep,
            secondary = GreenDark,
            background = Bg,
            surface = Color.White,
            surfaceContainerHigh = Color.White,
            onSurface = Ink,
            onSurfaceVariant = Muted,
            outline = Color(0xFFD5DFDB),
            outlineVariant = Line,
            error = Red
        ),
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
