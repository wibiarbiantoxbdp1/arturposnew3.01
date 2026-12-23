package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.DiningTable
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.theme.*
import com.example.util.MediaAndQrHelper
import com.example.util.ThermalPrinterHelper
import com.example.util.formatRupiah
import com.example.util.minutesSince

@Composable
fun TablesScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    val areas = remember(ui.state.tables) {
        listOf("ALL") + ui.state.tables.map { it.areaName }.distinct()
    }
    val context = LocalContext.current
    var selectedArea by remember { mutableStateOf("ALL") }
    var selectedTable by remember { mutableStateOf<DiningTable?>(null) }
    var qrTable by remember { mutableStateOf<DiningTable?>(null) }
    var selfOrderTable by remember { mutableStateOf<DiningTable?>(null) }
    var showAddTable by remember { mutableStateOf(false) }
    var showReserveDialog by remember { mutableStateOf<DiningTable?>(null) }
    var moveFromTable by remember { mutableStateOf<DiningTable?>(null) }

    val visibleTables = ui.state.tables.filter { selectedArea == "ALL" || it.areaName == selectedArea }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Denah Meja F&B", style = MaterialTheme.typography.headlineSmall)
                val occupied = ui.state.tables.count { it.status != "KOSONG" }
                Text("$occupied dari ${ui.state.tables.size} meja aktif / booking", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        val html = MediaAndQrHelper.buildAllTablesQrSheetHtml(ui.state.config, ui.state.tables)
                        ThermalPrinterHelper.printHtmlDocument(context, "Semua-QR-Meja", html)
                        viewModel.showToast("Membuka print lembar QR semua meja")
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(48.dp).testTag("tables_print_all_qr_button")
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = "Cetak semua QR meja", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = { showAddTable = true },
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Meja")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(areas) { area ->
                FilterChip(
                    selected = selectedArea == area,
                    onClick = { selectedArea = area },
                    label = { Text(if (area == "ALL") "Semua Area" else area) }
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(visibleTables, key = { it.id }) { tbl ->
                val statusColor = when (tbl.status) {
                    "KOSONG" -> Emerald600
                    "TERISI" -> Amber600
                    "BOOKED" -> Indigo500
                    else -> Rose600
                }
                val openBill = tbl.activeBillId?.let { bid -> ui.state.openBills.firstOrNull { it.id == bid } }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedTable = tbl },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, statusColor.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Meja ${tbl.tableNumber}", fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(tbl.status, color = statusColor, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text("${tbl.areaName} • ${tbl.capacity} kursi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (tbl.status == "BOOKED" && tbl.reservationName.isNotBlank()) {
                            Text("Booking: ${tbl.reservationName} (${tbl.reservationTime})", style = MaterialTheme.typography.bodySmall, color = Indigo500, fontWeight = FontWeight.Bold)
                        }
                        if (openBill != null) {
                            val est = openBill.items.sumOf { it.price * it.qty }
                            Text(formatRupiah(est), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.ExtraBold, color = Amber600)
                            if (openBill.source == "QR_SELF_ORDER") {
                                Text("Sumber: QR Self-Order", style = MaterialTheme.typography.labelSmall, color = Brand600)
                            }
                        }
                        OutlinedButton(
                            onClick = { qrTable = tbl },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("table_qr_button_${tbl.tableNumber}"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("QR Order", maxLines = 1, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    selectedTable?.let { tbl ->
        AlertDialog(
            onDismissRequest = { selectedTable = null },
            title = { Text("Aksi Meja ${tbl.tableNumber} (${tbl.status})", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.commitCartToTable(tbl.id)
                            selectedTable = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                    ) { Text(if (tbl.activeBillId != null) "Buka Bill di Kasir" else "Input Pesanan di Kasir") }
                    OutlinedButton(
                        onClick = {
                            selectedTable = null
                            qrTable = tbl
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("QR Self-Order & Cetak")
                    }
                    OutlinedButton(
                        onClick = {
                            selectedTable = null
                            showReserveDialog = tbl
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Reservasi / Booking Meja") }
                    if (tbl.activeBillId != null) {
                        OutlinedButton(
                            onClick = {
                                viewModel.markTableWaitingBill(tbl.id)
                                selectedTable = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Tandai Menunggu Bill") }
                        OutlinedButton(
                            onClick = {
                                selectedTable = null
                                moveFromTable = tbl
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Pindah ke Meja Lain") }
                    }
                    if (tbl.status != "KOSONG") {
                        TextButton(
                            onClick = {
                                viewModel.clearTableStatus(tbl.id)
                                selectedTable = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Kosongkan Meja", color = Rose600) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedTable = null }) { Text("Tutup") } }
        )
    }

    if (showAddTable) {
        var num by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("Indoor AC") }
        var cap by remember { mutableStateOf("4") }
        AlertDialog(
            onDismissRequest = { showAddTable = false },
            title = { Text("Tambah Meja Baru", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("Nomor Meja (mis. 07)") }, singleLine = true)
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area (Indoor / Outdoor / VIP)") }, singleLine = true)
                    OutlinedTextField(
                        value = cap, onValueChange = { cap = it.filter(Char::isDigit) },
                        label = { Text("Kapasitas Kursi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addTable(num, area, cap.toIntOrNull() ?: 4)
                    showAddTable = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddTable = false }) { Text("Batal") } }
        )
    }

    showReserveDialog?.let { tbl ->
        var name by remember { mutableStateOf(tbl.reservationName) }
        var time by remember { mutableStateOf(tbl.reservationTime.ifBlank { "19:00" }) }
        var phone by remember { mutableStateOf(tbl.reservationPhone) }
        AlertDialog(
            onDismissRequest = { showReserveDialog = null },
            title = { Text("Reservasi Meja ${tbl.tableNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Tamu") }, singleLine = true)
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Jam Kedatangan") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No. WhatsApp") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.reserveTable(tbl.id, name, time, phone)
                    showReserveDialog = null
                }) { Text("Simpan Booking") }
            },
            dismissButton = { TextButton(onClick = { showReserveDialog = null }) { Text("Batal") } }
        )
    }

    moveFromTable?.let { from ->
        val emptyTables = ui.state.tables.filter { it.status == "KOSONG" && it.id != from.id }
        AlertDialog(
            onDismissRequest = { moveFromTable = null },
            title = { Text("Pindah dari Meja ${from.tableNumber}") },
            text = {
                if (emptyTables.isEmpty()) Text("Tidak ada meja kosong tersedia.")
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    emptyTables.forEach { target ->
                        Button(onClick = {
                            viewModel.moveTable(from.id, target.id)
                            moveFromTable = null
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Ke Meja ${target.tableNumber} (${target.areaName})")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveFromTable = null }) { Text("Batal") } }
        )
    }

    qrTable?.let { tbl ->
        TableQrCodeDialog(
            table = tbl,
            config = ui.state.config,
            onOpenSelfOrderPreview = {
                qrTable = null
                selfOrderTable = tbl
            },
            onToast = { viewModel.showToast(it) },
            onDismiss = { qrTable = null }
        )
    }

    selfOrderTable?.let { tbl ->
        QrSelfOrderCustomerDialog(
            table = tbl,
            ui = ui,
            onSubmitOrder = { guestName, items ->
                viewModel.submitQrSelfOrder(tbl.id, guestName, items)
                selfOrderTable = null
            },
            onDismiss = { selfOrderTable = null }
        )
    }
}

@Composable
fun KdsScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    val activeOrders = ui.state.kdsOrders.filter { it.status != "SELESAI" }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("KDS Dapur & Bar", style = MaterialTheme.typography.headlineSmall)
                Text("${activeOrders.size} tiket pesanan aktif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (activeOrders.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Kitchen, contentDescription = null, modifier = Modifier.size(56.dp), tint = Slate400)
                    Spacer(Modifier.height(8.dp))
                    Text("Belum ada tiket pesanan dapur aktif", color = Slate400)
                    Text("Kirim pesanan F&B dari Kasir atau Meja untuk tampil di sini", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(activeOrders, key = { it.id }) { order ->
                    val badgeColor = when (order.status) {
                        "ANTRI" -> Amber500
                        "DIMASAK" -> Cyan500
                        else -> Emerald500
                    }
                    val nextLabel = when (order.status) {
                        "ANTRI" -> "Mulai Masak"
                        "DIMASAK" -> "Tandai Siap Saji"
                        else -> "Selesai / Diantar"
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(2.dp, badgeColor.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Meja / Antrian: ${order.tableNumber}", fontWeight = FontWeight.Black, fontSize = 16.sp)
                                    Text("${order.customerName} • ${minutesSince(order.createdAtMs)} mnt lalu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(badgeColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(order.status, color = badgeColor, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            HorizontalDivider()
                            order.items.forEach { it ->
                                Text("• ${it.qty}x ${it.name}" + if (it.note.isNotBlank()) " (${it.note})" else "", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { viewModel.advanceKdsStatus(order.id) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = badgeColor, contentColor = Navy950)
                            ) {
                                Text(nextLabel, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
