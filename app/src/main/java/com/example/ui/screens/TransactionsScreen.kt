package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Transaction
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.theme.*
import com.example.util.formatDateTime
import com.example.util.formatRupiah

@Composable
fun TransactionsScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var voidTarget by remember { mutableStateOf<Transaction?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Transaksi (${ui.state.transactions.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Hold Bill (${ui.state.heldBills.size})") })
        }

        if (tab == 0) {
            if (ui.state.transactions.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(52.dp), tint = Slate400)
                        Spacer(Modifier.height(8.dp))
                        Text("Belum ada transaksi tersimpan", color = Slate400)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.transactions, key = { it.id }) { tx ->
                        val isVoid = tx.status == "VOIDED"
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${tx.billNumber} • ${tx.queueNumber}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Black)
                                        Text("${formatDateTime(tx.createdAtMs)} • ${tx.cashierName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background((if (isVoid) Rose500 else Emerald500).copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(tx.status, style = MaterialTheme.typography.labelSmall, color = if (isVoid) Rose600 else Emerald600)
                                    }
                                }
                                Text("${tx.customerName} • ${tx.items.sumOf { it.qty }} item • ${tx.payments.joinToString { it.methodName }}", style = MaterialTheme.typography.bodySmall)
                                if (tx.voidReason.isNotBlank()) {
                                    Text("Alasan void: ${tx.voidReason}", style = MaterialTheme.typography.bodySmall, color = Rose600)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(formatRupiah(tx.grandTotal), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { viewModel.previewReceipt(tx) }) {
                                            Text("Struk")
                                        }
                                        if (!isVoid) {
                                            TextButton(onClick = { voidTarget = tx }) {
                                                Text("Void", color = Rose600)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (ui.state.heldBills.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Tidak ada bill yang sedang ditahan (Hold)", color = Slate400)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.heldBills, key = { it.id }) { held ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(held.label, fontWeight = FontWeight.ExtraBold)
                                    Text("${held.customerName} • ${held.items.sumOf { it.qty }} item • ${formatDateTime(held.createdAtMs)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatRupiah(held.items.sumOf { it.price * it.qty }), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Button(onClick = { viewModel.recallHeldBill(held.id) }) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Recall")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    voidTarget?.let { tx ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { voidTarget = null },
            title = { Text("Void Transaksi ${tx.billNumber}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan Void / Pembatalan") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.voidTransaction(tx.id, reason)
                        voidTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose600)
                ) { Text("Konfirmasi Void") }
            },
            dismissButton = { TextButton(onClick = { voidTarget = null }) { Text("Batal") } }
        )
    }
}
