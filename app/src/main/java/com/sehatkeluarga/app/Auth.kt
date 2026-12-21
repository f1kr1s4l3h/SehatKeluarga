package com.sehatkeluarga.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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

/**
 * Layar masuk / daftar dengan pemilihan peran:
 * Orang Tua, Pihak Posyandu, dan Badan Gizi Nasional.
 *
 * Prototipe: kredensial tidak diverifikasi ke server. Untuk peran petugas
 * (Posyandu/BGN) diminta "kode petugas" sebagai simulasi akun dinas.
 */
@Composable
fun AuthScreen(onLogin: (UserRole, String) -> Unit) {
    var role by remember { mutableStateOf(UserRole.PARENT) }
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("0812 3456 7890") }
    var pass by remember { mutableStateOf("sehat123") }
    var code by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val isOfficer = role != UserRole.PARENT
    // Nama bawaan tiap peran agar prototipe langsung bisa dicoba.
    val defaultName = when (role) {
        UserRole.PARENT -> "Ibu Anisa"
        UserRole.POSYANDU -> "Bu Sri (Kader Posyandu)"
        UserRole.BGN -> "Petugas Badan Gizi Nasional"
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
        ) {
            GradientHeader(overlap = 0.dp, radius = 40.dp) {
                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier.size(62.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = .2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Favorite, null, tint = Green, modifier = Modifier.size(26.dp)) }
                }
                Spacer(Modifier.height(18.dp))
                Text("SehatKeluarga", color = Color.White.copy(alpha = .85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (register) "Buat akun baru" else "Selamat datang kembali 👋",
                    color = Color.White, style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Satu aplikasi untuk orang tua, Posyandu, dan Badan Gizi Nasional.",
                    color = Color.White.copy(alpha = .85f), fontSize = 13.sp
                )
                Spacer(Modifier.height(56.dp))
            }

            AppCard(
                Modifier.padding(horizontal = ScreenPad).offset(y = (-36).dp),
                radius = 28.dp,
                padding = PaddingValues(20.dp)
            ) {
                Text("Masuk sebagai", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                    RoleCard(UserRole.PARENT, Icons.Default.FamilyRestroom, Green, role == UserRole.PARENT, Modifier.weight(1f).fillMaxHeight()) {
                        role = UserRole.PARENT; error = null
                    }
                    RoleCard(UserRole.POSYANDU, Icons.Default.LocalHospital, Coral, role == UserRole.POSYANDU, Modifier.weight(1f).fillMaxHeight()) {
                        role = UserRole.POSYANDU; register = false; error = null
                    }
                    RoleCard(UserRole.BGN, Icons.Default.AccountBalance, Sky, role == UserRole.BGN, Modifier.weight(1f).fillMaxHeight()) {
                        role = UserRole.BGN; register = false; error = null
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(role.desc, fontSize = 11.sp, color = Muted, lineHeight = 16.sp)
                Spacer(Modifier.height(16.dp))

                if (role == UserRole.PARENT) {
                    SegmentedTabs(listOf("Masuk", "Daftar"), if (register) 1 else 0, { register = it == 1; error = null })
                    Spacer(Modifier.height(16.dp))
                }

                if (register || isOfficer) {
                    Field(
                        if (isOfficer) "Nama petugas" else "Nama orang tua",
                        name, { name = it; error = null },
                        if (isOfficer) defaultName else "Nama lengkap",
                        leading = Icons.Default.Person
                    )
                    Spacer(Modifier.height(12.dp))
                }
                Field(
                    if (isOfficer) "Email dinas atau nomor HP" else "Email atau nomor HP",
                    email, { email = it; error = null }, "Email atau nomor HP",
                    leading = Icons.Default.Email
                )
                Spacer(Modifier.height(12.dp))
                Field(
                    "Kata sandi", pass, { pass = it; error = null }, "Minimal 6 karakter",
                    leading = Icons.Default.Lock,
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Tampilkan sandi", tint = Muted)
                        }
                    }
                )
                if (isOfficer) {
                    Spacer(Modifier.height(12.dp))
                    Field(
                        "Kode petugas", code, { code = it; error = null },
                        if (role == UserRole.POSYANDU) "mis. PSY-0501" else "mis. BGN-1177",
                        leading = Icons.Default.Badge
                    )
                    Spacer(Modifier.height(10.dp))
                    HighlightBox(
                        Icons.Default.VerifiedUser,
                        "Akun petugas",
                        "Akun kader Posyandu dan Badan Gizi Nasional seharusnya diterbitkan dinas terkait. " +
                            "Pada prototipe ini kode apa pun diterima.",
                        if (role == UserRole.POSYANDU) Coral else Sky
                    )
                } else if (!register) {
                    Text(
                        "Lupa kata sandi?", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.End).padding(top = 10.dp)
                    )
                }

                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    HighlightBox(Icons.Default.ErrorOutline, "Belum bisa masuk", error!!, Red)
                }

                Spacer(Modifier.height(18.dp))
                GradientButton(
                    when {
                        register -> "Daftar sekarang"
                        isOfficer -> "Masuk sebagai ${role.short}"
                        else -> "Masuk"
                    },
                    icon = if (register) Icons.Default.PersonAdd else Icons.AutoMirrored.Filled.Login
                ) {
                    val finalName = name.trim().ifBlank { defaultName }
                    when {
                        email.isBlank() || pass.isBlank() ->
                            error = "Email/nomor HP dan kata sandi wajib diisi."
                        isOfficer && code.isBlank() ->
                            error = "Masukkan kode petugas yang diberikan dinas."
                        register && name.isBlank() ->
                            error = "Nama orang tua wajib diisi saat mendaftar."
                        else -> onLogin(role, finalName)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = ScreenPad).offset(y = (-14).dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuthFeature(Icons.AutoMirrored.Filled.ShowChart, "Grafik tumbuh", Green, Modifier.weight(1f))
                AuthFeature(Icons.Default.Vaccines, "Jadwal imunisasi", Violet, Modifier.weight(1f))
                AuthFeature(Icons.Default.Restaurant, "Gizi & MBG", Orange, Modifier.weight(1f))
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

/** Kartu pilihan peran pada layar masuk. */
@Composable
private fun RoleCard(
    role: UserRole,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) tint.copy(alpha = .12f) else Color(0xFFF6F9F8))
            .border(if (selected) 2.dp else 1.dp, if (selected) tint else Line, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(icon, tint, size = 36.dp, iconSize = 19.dp, radius = 12.dp, solid = selected)
        Spacer(Modifier.height(7.dp))
        Text(
            role.short,
            fontSize = 11.sp,
            color = if (selected) tint else Muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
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
