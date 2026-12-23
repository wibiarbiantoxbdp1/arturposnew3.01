package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun AccountingScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var showSettlement by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mode Preset selector matching Hybrid/F&B/Retail
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("RETAIL" to "Ritel", "FNB" to "F&B", "HYBRID" to "Hybrid").forEach { (mode, label) ->
                    val active = ui.state.config.businessMode == mode
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.setBusinessMode(mode) },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { showSettlement = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                Text("Settlement QRIS/EDC", maxLines = 1, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { showManual = true }, modifier = Modifier.weight(1f)) {
                Text("+ Jurnal Manual", maxLines = 1, fontSize = 12.sp)
            }
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Jurnal (${ui.state.journalEntries.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Daftar COA (${ui.state.coaAccounts.size})") })
        }

        if (tab == 0) {
            if (ui.state.journalEntries.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Belum ada jurnal otomatis atau manual", color = Slate400)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.journalEntries, key = { it.id }) { j ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(j.ref, style = MaterialTheme.typography.labelSmall, color = Brand600)
                                    Text(formatDateTime(j.createdAtMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(j.description, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                HorizontalDivider()
                                j.entries.forEach { line ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${line.accountCode} ${line.accountName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        if (line.debit > 0) Text("D ${formatRupiah(line.debit)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = Emerald600)
                                        if (line.credit > 0) Text("K ${formatRupiah(line.credit)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = Brand600)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(ui.state.coaAccounts, key = { it.id }) { acc ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${acc.code} • ${acc.category}", style = MaterialTheme.typography.labelSmall, color = Brand600)
                                Text(acc.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(acc.normalBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showSettlement) {
        var source by remember { mutableStateOf("QRIS") }
        var gross by remember { mutableStateOf("") }
        var mdr by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showSettlement = false },
            title = { Text("Settlement QRIS / EDC") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = source == "QRIS", onClick = { source = "QRIS" }, label = { Text("QRIS") })
                        FilterChip(selected = source == "EDC", onClick = { source = "EDC" }, label = { Text("EDC") })
                    }
                    OutlinedTextField(value = gross, onValueChange = { gross = it.filter(Char::isDigit) }, label = { Text("Total Batch Kotor (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = mdr, onValueChange = { mdr = it.filter(Char::isDigit) }, label = { Text("Potongan MDR Bank (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.recordSettlement(source, gross.toLongOrNull() ?: 0L, mdr.toLongOrNull() ?: 0L, "")
                    showSettlement = false
                }) { Text("Posting Settlement") }
            },
            dismissButton = { TextButton(onClick = { showSettlement = false }) { Text("Batal") } }
        )
    }

    if (showManual) {
        var desc by remember { mutableStateOf("") }
        var debit by remember { mutableStateOf("6-6400") }
        var credit by remember { mutableStateOf("1-1010") }
        var amt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("Posting Jurnal Manual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Uraian Transaksi") }, singleLine = true)
                    OutlinedTextField(value = debit, onValueChange = { debit = it }, label = { Text("Kode Akun Debit") }, singleLine = true)
                    OutlinedTextField(value = credit, onValueChange = { credit = it }, label = { Text("Kode Akun Kredit") }, singleLine = true)
                    OutlinedTextField(value = amt, onValueChange = { amt = it.filter(Char::isDigit) }, label = { Text("Nominal (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addManualJournal(desc, debit, credit, amt.toLongOrNull() ?: 0L)
                    showManual = false
                }) { Text("Simpan Jurnal") }
            },
            dismissButton = { TextButton(onClick = { showManual = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun ReportsScreen(ui: PosUiState) {
    val completed = remember(ui.state.transactions) { ui.state.transactions.filter { it.status == "COMPLETED" } }
    val grossSales = completed.sumOf { it.subtotal }
    val totalDiscounts = completed.sumOf { it.totalItemDiscount + it.memberDiscount + it.txDiscount + it.pointsRedeemedDiscount }
    val netRevenue = completed.sumOf { it.grandTotal - it.taxFee - it.serviceFee }
    val totalCogs = completed.sumOf { it.totalCogs }
    val wasteCost = ui.state.wasteLogs.sumOf { it.totalCost }
    val grossProfit = netRevenue - totalCogs - wasteCost
    val stockAssetVal = ui.state.products.sumOf { it.stock * it.cost }

    val topItems = remember(completed) {
        completed.flatMap { it.items }
            .groupBy { it.name }
            .map { (name, items) ->
                Triple(name, items.sumOf { it.qty }, items.sumOf { (it.price - it.cost) * it.qty })
            }
            .sortedByDescending { it.third }
            .take(6)
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Report Center & Analitik", style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Omzet Bersih", formatRupiah(netRevenue), Cyan400, Navy900, Modifier.weight(1f))
                KpiCard("Laba Kotor", formatRupiah(grossProfit), Color.White, Emerald600, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Total Bill", "${completed.size} trx", Color.White, Brand700, Modifier.weight(1f))
                KpiCard("Valuasi Stok", formatRupiah(stockAssetVal), Color.White, Slate800, Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Laba Rugi Standar PSAK (Ringkas)", style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider()
                    PnlRow("Penjualan Kotor (Gross Sales)", grossSales)
                    PnlRow("Potongan & Diskon Penjualan", -totalDiscounts, Rose600)
                    PnlRow("Pendapatan Bersih (Net Sales)", netRevenue, Brand600, bold = true)
                    PnlRow("Harga Pokok Penjualan (HPP)", -totalCogs, Rose600)
                    PnlRow("Beban Waste / Spoilage (5205)", -wasteCost, Rose600)
                    HorizontalDivider()
                    PnlRow("LABA KOTOR (Gross Profit)", grossProfit, if (grossProfit >= 0) Emerald600 else Rose600, bold = true)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Menu Paling Menguntungkan", style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider()
                    if (topItems.isEmpty()) {
                        Text("Belum ada data penjualan. Lakukan transaksi di Kasir untuk melihat ranking.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        topItems.forEach { (name, qty, profit) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("$name (${qty}x)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(formatRupiah(profit), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Emerald600)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, valueColor: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = Slate200)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black, fontSize = 16.sp, color = valueColor)
        }
    }
}

@Composable
private fun PnlRow(label: String, amount: Long, color: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal)
        Text(formatRupiah(amount), style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, fontWeight = if (bold) FontWeight.Black else FontWeight.Bold, color = color)
    }
}
