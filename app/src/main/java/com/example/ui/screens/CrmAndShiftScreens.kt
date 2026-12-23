package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.theme.*
import com.example.util.formatDateTime
import com.example.util.formatRupiah

@Composable
fun CrmScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var showAddMember by remember { mutableStateOf(false) }
    var showAddPromo by remember { mutableStateOf(false) }
    var showAddVoucher by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Member (${ui.state.members.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Promo & Voucher") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Paket (${ui.state.bundles.size})") })
        }

        when (tab) {
            0 -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CRM Member & Loyalty Poin", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { showAddMember = true }, colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Member")
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.members, key = { it.id }) { m ->
                        val tier = ui.state.memberTiers.firstOrNull { it.id == m.tierId }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${m.code} • ${tier?.name ?: "Member"} (${tier?.discountPercent?.toInt() ?: 0}%)", style = MaterialTheme.typography.labelSmall, color = Brand600)
                                    Text(m.name, fontWeight = FontWeight.ExtraBold)
                                    Text("${m.phone} • ${m.visitCount} kunjungan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Total Belanja: ${formatRupiah(m.totalSpend)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                                }
                                Surface(color = Cyan500.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                    Text("${m.points} pts", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black, color = Brand700)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { showAddPromo = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) { Text("+ Promo") }
                    OutlinedButton(onClick = { showAddVoucher = true }, modifier = Modifier.weight(1f)) { Text("+ Voucher") }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.seasonPromos, key = { it.id }) { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Amber500.copy(alpha = 0.45f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(p.code, style = MaterialTheme.typography.labelSmall, color = Amber600)
                                    Text(p.name, fontWeight = FontWeight.ExtraBold)
                                    Text("Min. belanja ${formatRupiah(p.minPurchase)} • Scope: ${p.scopeType}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${p.discountPercent.toInt()}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Amber600)
                            }
                        }
                    }
                    items(ui.state.vouchers, key = { it.id }) { v ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.45f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${v.code} • Kuota ${v.usedCount}/${v.quota}", style = MaterialTheme.typography.labelSmall, color = Emerald600)
                                    Text(v.name, fontWeight = FontWeight.ExtraBold)
                                    Text("Min. belanja ${formatRupiah(v.minPurchase)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    if (v.type == "PERCENT") "${v.value.toInt()}%" else formatRupiah(v.value),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Black,
                                    color = Emerald600
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.bundles, key = { it.id }) { b ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.name, fontWeight = FontWeight.ExtraBold)
                                    Text(b.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatRupiah(b.price), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black, color = Brand600)
                                }
                                Button(onClick = { viewModel.addBundleToCart(b) }) { Text("+ Kasir") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMember) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text("Daftar Member Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No. HP / WhatsApp") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addMember(name, phone)
                    showAddMember = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text("Batal") } }
        )
    }

    if (showAddPromo) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var pct by remember { mutableStateOf("10") }
        var min by remember { mutableStateOf("50000") }
        AlertDialog(
            onDismissRequest = { showAddPromo = false },
            title = { Text("Tambah Promo Season") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Promo") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Kode Promo") }, singleLine = true)
                    OutlinedTextField(value = pct, onValueChange = { pct = it.filter(Char::isDigit) }, label = { Text("Diskon (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = min, onValueChange = { min = it.filter(Char::isDigit) }, label = { Text("Min. Belanja (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addPromo(name, code, pct.toDoubleOrNull() ?: 10.0, min.toLongOrNull() ?: 0L)
                    showAddPromo = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddPromo = false }) { Text("Batal") } }
        )
    }

    if (showAddVoucher) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("15000") }
        AlertDialog(
            onDismissRequest = { showAddVoucher = false },
            title = { Text("Buat Voucher Diskon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Kode Voucher") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Judul Voucher") }, singleLine = true)
                    OutlinedTextField(value = value, onValueChange = { value = it.filter(Char::isDigit) }, label = { Text("Nominal Potongan (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addVoucher(code, name, "NOMINAL", value.toDoubleOrNull() ?: 10000.0, 30000L, 50)
                    showAddVoucher = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddVoucher = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun ShiftScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    val active = ui.state.shifts.firstOrNull { it.status == "OPEN" }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var cashMoveType by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (active == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Navy900),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SHIFT KASIR BELUM DIBUKA", style = MaterialTheme.typography.labelSmall, color = Amber400)
                    Text("Buka Shift untuk Mulai Transaksi", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Button(
                        onClick = { showOpenDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = Navy950),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Mulai Shift Baru", fontWeight = FontWeight.ExtraBold) }
                }
            }
        } else {
            val expected = viewModel.calculateExpectedCash(active)
            Card(
                colors = CardDefaults.cardColors(containerColor = Navy900),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SHIFT #${active.shiftNumber} AKTIF", style = MaterialTheme.typography.labelSmall, color = Emerald500)
                        Text(formatDateTime(active.openedAtMs), style = MaterialTheme.typography.bodySmall, color = Slate300)
                    }
                    Text(active.cashierName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Modal Awal", style = MaterialTheme.typography.bodySmall, color = Slate300)
                            Text(formatRupiah(active.openingCash), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Ekspektasi Kas Laci", style = MaterialTheme.typography.bodySmall, color = Slate300)
                            Text(formatRupiah(expected), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Cyan400)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { cashMoveType = "IN" }, modifier = Modifier.weight(1f)) {
                            Text("Kas Masuk", color = Emerald500)
                        }
                        OutlinedButton(onClick = { cashMoveType = "OUT" }, modifier = Modifier.weight(1f)) {
                            Text("Kas Keluar", color = Amber400)
                        }
                        Button(onClick = { showCloseDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Rose600)) {
                            Text("Tutup")
                        }
                    }
                }
            }
        }

        Text("Riwayat Shift & Z-Report", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(ui.state.shifts, key = { it.id }) { s ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shift #${s.shiftNumber} • ${s.cashierName}", fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background((if (s.status == "OPEN") Emerald500 else Slate500).copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(s.status, style = MaterialTheme.typography.labelSmall, color = if (s.status == "OPEN") Emerald600 else Slate500)
                            }
                        }
                        Text("Modal: ${formatRupiah(s.openingCash)} | Ekspektasi: ${formatRupiah(s.expectedCash)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                        if (s.status == "CLOSED") {
                            Text("Aktual: ${formatRupiah(s.actualCash ?: 0)} | Selisih: ${formatRupiah(s.difference)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = if (s.difference == 0L) Emerald600 else Rose600)
                            if (s.closingNote.isNotBlank()) Text("Catatan: ${s.closingNote}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showOpenDialog) {
        var modal by remember { mutableStateOf("200000") }
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Buka Shift Kasir") },
            text = {
                OutlinedTextField(value = modal, onValueChange = { modal = it.filter(Char::isDigit) }, label = { Text("Modal Awal Laci (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.openShift(modal.toLongOrNull() ?: 0L)
                    showOpenDialog = false
                }) { Text("Mulai Shift") }
            },
            dismissButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Batal") } }
        )
    }

    if (showCloseDialog && active != null) {
        val expected = viewModel.calculateExpectedCash(active)
        var actual by remember { mutableStateOf(expected.toString()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Tutup Shift #${active.shiftNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ekspektasi sistem: ${formatRupiah(expected)}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = actual, onValueChange = { actual = it.filter(Char::isDigit) }, label = { Text("Kas Fisik Aktual di Laci (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Berita Acara / Catatan Selisih") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.closeShift(actual.toLongOrNull() ?: 0L, note)
                    showCloseDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = Rose600)) { Text("Tutup Shift") }
            },
            dismissButton = { TextButton(onClick = { showCloseDialog = false }) { Text("Batal") } }
        )
    }

    cashMoveType?.let { type ->
        var amount by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cashMoveType = null },
            title = { Text(if (type == "IN") "Kas Masuk (Cash In)" else "Kas Keluar / Petty Cash") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Nominal (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Keterangan (mis. Beli es batu)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addCashMovement(type, amount.toLongOrNull() ?: 0L, reason)
                    cashMoveType = null
                }) { Text("Simpan & Jurnal") }
            },
            dismissButton = { TextButton(onClick = { cashMoveType = null }) { Text("Batal") } }
        )
    }
}
