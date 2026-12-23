package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CartItem
import com.example.data.DiningTable
import com.example.data.StoreConfig
import com.example.ui.PosUiState
import com.example.ui.components.ProductImageBox
import com.example.ui.theme.*
import com.example.util.MediaAndQrHelper
import com.example.util.ThermalPrinterHelper
import com.example.util.formatRupiah

@Composable
fun TableQrCodeDialog(
    table: DiningTable,
    config: StoreConfig,
    onOpenSelfOrderPreview: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = remember(config.selfOrderBaseUrl, config.storeName, table.id, table.tableNumber, table.areaName) {
        MediaAndQrHelper.buildTableQrPayload(config, table)
    }
    val qrBitmap = remember(qrPayload) {
        MediaAndQrHelper.generateQrBitmap(qrPayload, 520)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("QR Self-Order", style = MaterialTheme.typography.labelMedium, color = Brand600)
                        Text("Meja ${table.tableNumber}", style = MaterialTheme.typography.headlineSmall)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup QR")
                    }
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(2.dp, Navy900),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(config.storeName, fontWeight = FontWeight.Black, color = Navy900, textAlign = TextAlign.Center)
                        Surface(color = Navy900, shape = RoundedCornerShape(50)) {
                            Text(
                                "MEJA ${table.tableNumber} • ${table.areaName}",
                                color = Cyan400,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QR Code Meja ${table.tableNumber}",
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(6.dp)
                            )
                        }
                        Text(
                            "Scan untuk lihat menu & pesan langsung ke dapur",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            qrPayload,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onOpenSelfOrderPreview,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_self_order_preview_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                ) {
                    Icon(Icons.Filled.Smartphone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Simulasi Menu Self-Order", fontWeight = FontWeight.ExtraBold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val html = MediaAndQrHelper.buildTableQrTentCardHtml(config, table, qrBitmap, qrPayload)
                            ThermalPrinterHelper.printHtmlDocument(context, "QR-Meja-${table.tableNumber}", html)
                            onToast("Membuka print kartu meja ${table.tableNumber}")
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("qr_print_tent_card_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cetak / PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            ThermalPrinterHelper.shareText(
                                context,
                                "QR Self-Order Meja ${table.tableNumber}",
                                "QR Self-Order ${config.storeName} - Meja ${table.tableNumber} (${table.areaName}):\n$qrPayload"
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun QrSelfOrderCustomerDialog(
    table: DiningTable,
    ui: PosUiState,
    onSubmitOrder: (customerName: String, items: List<CartItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var customerName by remember { mutableStateOf("Tamu Meja ${table.tableNumber}") }
    var selectedClassId by remember { mutableStateOf("ALL") }
    var qtyMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var noteMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val availableProducts = remember(ui.state.products, selectedClassId) {
        ui.state.products.filter {
            it.active && (selectedClassId == "ALL" || it.classId == selectedClassId)
        }
    }

    val totalItems = qtyMap.values.sum()
    val totalPrice = remember(qtyMap, ui.state.products) {
        qtyMap.entries.sumOf { (pid, qty) ->
            val p = ui.state.products.firstOrNull { it.id == pid } ?: return@sumOf 0L
            p.price * qty
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Branded customer header
                Surface(color = Navy900, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("MENU DIGITAL • SELF ORDER", style = MaterialTheme.typography.labelSmall, color = Cyan400)
                                Text(
                                    ui.state.config.storeName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Meja ${table.tableNumber} • ${table.areaName}",
                                    color = Slate300,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup menu self-order", tint = Slate300)
                            }
                        }
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Nama Pemesan", color = Slate300) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Cyan400,
                                unfocusedBorderColor = Slate700
                            )
                        )
                    }
                }

                // Category filter chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedClassId == "ALL",
                            onClick = { selectedClassId = "ALL" },
                            label = { Text("Semua Menu") }
                        )
                    }
                    items(ui.state.classes) { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id,
                            onClick = { selectedClassId = cls.id },
                            label = { Text(cls.name) }
                        )
                    }
                }

                // Menu items with images
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(availableProducts, key = { it.id }) { prod ->
                        val qty = qtyMap[prod.id] ?: 0
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (qty > 0) Cyan500 else MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (ui.state.config.showMenuImages && prod.showImage) {
                                        ProductImageBox(
                                            product = prod,
                                            showMenuImagesGlobal = true,
                                            compact = true,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(prod.name, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(prod.division, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            formatRupiah(prod.price),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Black,
                                            color = Brand600
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (qty > 0) {
                                            IconButton(onClick = {
                                                val next = qty - 1
                                                qtyMap = if (next <= 0) qtyMap - prod.id else qtyMap + (prod.id to next)
                                            }) {
                                                Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Kurangi ${prod.name}")
                                            }
                                            Text(
                                                "$qty",
                                                fontWeight = FontWeight.Black,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 15.sp
                                            )
                                        }
                                        IconButton(onClick = { qtyMap = qtyMap + (prod.id to (qty + 1)) }) {
                                            Icon(Icons.Filled.AddCircle, contentDescription = "Tambah ${prod.name}", tint = Brand600)
                                        }
                                    }
                                }
                                if (qty > 0) {
                                    OutlinedTextField(
                                        value = noteMap[prod.id] ?: "",
                                        onValueChange = { noteMap = noteMap + (prod.id to it) },
                                        placeholder = { Text("Catatan (mis. less sugar, pedas sedang)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom submit bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("$totalItems item dipilih", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatRupiah(totalPrice),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = {
                                val cartItems = qtyMap.entries.mapNotNull { (pid, qty) ->
                                    if (qty <= 0) return@mapNotNull null
                                    val p = ui.state.products.firstOrNull { it.id == pid } ?: return@mapNotNull null
                                    CartItem(
                                        productId = p.id,
                                        sku = p.sku,
                                        name = p.name,
                                        price = p.price,
                                        cost = p.cost,
                                        qty = qty,
                                        promoPercent = p.promoPercent,
                                        note = noteMap[pid].orEmpty().trim(),
                                        division = p.division,
                                        isTaxable = p.isTaxable
                                    )
                                }
                                if (cartItems.isNotEmpty()) {
                                    onSubmitOrder(customerName.ifBlank { "Tamu Meja ${table.tableNumber}" }, cartItems)
                                }
                            },
                            enabled = totalItems > 0,
                            modifier = Modifier.height(50.dp).testTag("qr_self_order_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pesan Sekarang", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
