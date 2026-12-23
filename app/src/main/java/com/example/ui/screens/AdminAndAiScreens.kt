package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.theme.*
import com.example.util.formatDateTime

@Composable
fun AttendanceScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var note by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Absensi Karyawan", style = MaterialTheme.typography.titleMedium)
                Text("Akun aktif: ${ui.currentUser?.name ?: "-"} (${ui.currentUser?.role ?: "-"})", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan Shift / Lokasi (opsional)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.clockAttendance("CLOCK_IN", note); note = "" },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                    ) { Text("Clock In", fontWeight = FontWeight.ExtraBold) }
                    Button(
                        onClick = { viewModel.clockAttendance("CLOCK_OUT", note); note = "" },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose600)
                    ) { Text("Clock Out", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
        Text("Riwayat Kehadiran (${ui.state.attendanceLogs.size})", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(ui.state.attendanceLogs, key = { it.id }) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${log.userName} (${log.role})", fontWeight = FontWeight.Bold)
                            Text(formatDateTime(log.timestampMs) + if (log.note.isNotBlank()) " • ${log.note}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background((if (log.type == "CLOCK_IN") Emerald500 else Rose500).copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(if (log.type == "CLOCK_IN") "MASUK" else "PULANG", style = MaterialTheme.typography.labelSmall, color = if (log.type == "CLOCK_IN") Emerald600 else Rose600)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UsersRbacScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var selectedRole by remember { mutableStateOf("Cashier") }
    var showAddUser by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Users (${ui.state.users.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Matriks RBAC") })
        }

        if (tab == 0) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Daftar Akun Kasir & Staff", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { showAddUser = true }, colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("User")
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(ui.state.users, key = { it.id }) { u ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(u.name, fontWeight = FontWeight.ExtraBold)
                                Text("@${u.username} • Role: ${u.role}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = Brand600)
                            }
                            Switch(checked = u.active, onCheckedChange = { viewModel.toggleUserActive(u.id) }, enabled = u.username != "owner")
                        }
                    }
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Owner", "Manager", "Supervisor", "Cashier")) { role ->
                    FilterChip(selected = selectedRole == role, onClick = { selectedRole = role }, label = { Text(role) })
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(SeedData.defaultPermissionKeys) { (key, label) ->
                    val enabled = if (selectedRole == "Owner") true else (ui.state.permissions[selectedRole]?.get(key) ?: false)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Checkbox(
                                checked = enabled,
                                onCheckedChange = { viewModel.toggleRolePermission(selectedRole, key) },
                                enabled = selectedRole != "Owner"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddUser) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("1234") }
        var role by remember { mutableStateOf("Cashier") }
        AlertDialog(
            onDismissRequest = { showAddUser = false },
            title = { Text("Tambah User Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN / Password") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Manager", "Supervisor", "Cashier").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addUser(name, username, pin, role)
                    showAddUser = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddUser = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun SettingsScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    val cfg = ui.state.config
    var tab by remember { mutableIntStateOf(0) }
    var storeName by remember(cfg.storeName) { mutableStateOf(cfg.storeName) }
    var storeAddress by remember(cfg.storeAddress) { mutableStateOf(cfg.storeAddress) }
    var storePhone by remember(cfg.storePhone) { mutableStateOf(cfg.storePhone) }
    var taxPct by remember(cfg.defaultTaxPercent) { mutableStateOf(cfg.defaultTaxPercent.toInt().toString()) }
    var servicePct by remember(cfg.defaultServicePercent) { mutableStateOf(cfg.defaultServicePercent.toInt().toString()) }
    var selfOrderUrl by remember(cfg.selfOrderBaseUrl) { mutableStateOf(cfg.selfOrderBaseUrl) }
    var showMenuImages by remember(cfg.showMenuImages) { mutableStateOf(cfg.showMenuImages) }
    var licenseInput by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Toko", maxLines = 1) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Printer", maxLines = 1) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Struk", maxLines = 1) })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Lisensi", maxLines = 1) })
        }

        when (tab) {
            0 -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Profil Outlet, Gambar Menu & QR", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("Nama Toko / Outlet") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = storeAddress, onValueChange = { storeAddress = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = storePhone, onValueChange = { storePhone = it }, label = { Text("Telepon") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = taxPct, onValueChange = { taxPct = it.filter(Char::isDigit) }, label = { Text("Pajak PB1/PPN %") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = servicePct, onValueChange = { servicePct = it.filter(Char::isDigit) }, label = { Text("Service Charge %") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(
                            value = selfOrderUrl,
                            onValueChange = { selfOrderUrl = it },
                            label = { Text("URL Dasar QR Self-Order Meja") },
                            supportingText = { Text("Dipakai sebagai tautan QR code di setiap meja", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tampilkan Gambar Menu", fontWeight = FontWeight.Bold)
                                Text("Aktifkan foto produk di layar Kasir & Menu QR Self-Order", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = showMenuImages, onCheckedChange = { showMenuImages = it })
                        }
                        Button(
                            onClick = {
                                viewModel.updateConfig {
                                    it.copy(
                                        storeName = storeName,
                                        storeAddress = storeAddress,
                                        storePhone = storePhone,
                                        defaultTaxPercent = taxPct.toDoubleOrNull() ?: it.defaultTaxPercent,
                                        defaultServicePercent = servicePct.toDoubleOrNull() ?: it.defaultServicePercent,
                                        selfOrderBaseUrl = selfOrderUrl.trim().ifBlank { "https://order.arturpos.id" },
                                        showMenuImages = showMenuImages
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                        ) { Text("Simpan Profil Outlet") }
                    }
                }
            }
            1 -> PrinterConnectionSetupTab(config = cfg, viewModel = viewModel)
            2 -> ReceiptDesignerTab(config = cfg, viewModel = viewModel)
            3 -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Lisensi Artur POS", style = MaterialTheme.typography.titleMedium)
                        Text("Aktif: ${ui.state.license.code} (${ui.state.license.plan} • ${ui.state.license.status})", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                        OutlinedTextField(value = licenseInput, onValueChange = { licenseInput = it.uppercase() }, placeholder = { Text("ARTUR-PRO-XXXX-XXXX") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { viewModel.activateLicense(licenseInput); licenseInput = "" }, modifier = Modifier.fillMaxWidth()) {
                            Text("Aktivasi Kode Lisensi")
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose600)
                ) { Text("Reset Data ke Default Awal") }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Semua Data?") },
            text = { Text("Tindakan ini akan mengembalikan katalog, transaksi, shift, dan jurnal ke data awal Artur POS.") },
            confirmButton = {
                Button(onClick = { viewModel.resetAllData(); showResetConfirm = false }, colors = ButtonDefaults.buttonColors(containerColor = Rose600)) {
                    Text("Ya, Reset")
                }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(ui: PosUiState, viewModel: ArturPosViewModel) {
    var input by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = { viewModel.toggleAiSheet(false) },
        containerColor = Navy950
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 16.dp).navigationBarsPadding()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Panduan Kasir & Owner AI", color = Color.White, fontWeight = FontWeight.Black)
                    Text("Mode: Panduan Lokal + Data Toko Aktif", color = Cyan400, style = MaterialTheme.typography.labelSmall)
                }
                Row {
                    TextButton(onClick = { viewModel.resetAiChat() }) { Text("Reset", color = Slate300) }
                    IconButton(onClick = { viewModel.toggleAiSheet(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Slate300)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                items(
                    listOf(
                        "Ringkasan omzet hari ini?",
                        "Bagaimana cara tutup shift selisih?",
                        "Cara catat petty cash?",
                        "Cara settlement QRIS/EDC?"
                    )
                ) { prompt ->
                    SuggestionChip(
                        onClick = { viewModel.askAiAssistant(prompt) },
                        label = { Text(prompt, color = Cyan400, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(ui.chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isUser) Cyan500 else Slate800,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(
                                text = msg.text,
                                color = if (msg.isUser) Navy950 else Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Tanya panduan kasir / omzet...", color = Slate400) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Cyan500,
                        unfocusedBorderColor = Slate700
                    )
                )
                IconButton(
                    onClick = {
                        viewModel.askAiAssistant(input)
                        input = ""
                    },
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Cyan500)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = Navy950)
                }
            }
        }
    }
}
