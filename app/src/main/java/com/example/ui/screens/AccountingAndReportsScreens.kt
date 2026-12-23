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

