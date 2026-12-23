package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ArturPosViewModel
import com.example.ui.theme.*
import com.example.util.PairedPrinterDevice
import com.example.util.ThermalPrinterHelper
import com.example.util.buildThermalReceiptText
import kotlinx.coroutines.launch

@Composable
fun PrinterConnectionSetupTab(
    config: StoreConfig,
    viewModel: ArturPosViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember(config.printerMode) { mutableStateOf(config.printerMode) }
    var paperSize by remember(config.paperSize) { mutableStateOf(config.paperSize) }
    var tcpHost by remember(config.printerTcpHost) { mutableStateOf(config.printerTcpHost) }
    var tcpPort by remember(config.printerTcpPort) { mutableStateOf(config.printerTcpPort) }
    var btName by remember(config.printerBluetoothName) { mutableStateOf(config.printerBluetoothName) }
    var btAddr by remember(config.printerBluetoothAddress) { mutableStateOf(config.printerBluetoothAddress) }
    var autoCut by remember(config.autoCut) { mutableStateOf(config.autoCut) }
    var drawerKick by remember(config.drawerKick) { mutableStateOf(config.drawerKick) }
    var autoPrint by remember(config.printerAutoPrintOnCheckout) { mutableStateOf(config.printerAutoPrintOnCheckout) }
    var feedLines by remember(config.printerFeedLines) { mutableIntStateOf(config.printerFeedLines) }
    var copies by remember(config.printerCopies) { mutableIntStateOf(config.printerCopies) }

    var pairedDevices by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }
    var btPermissionGranted by remember { mutableStateOf(ThermalPrinterHelper.hasBluetoothPermission(context)) }
    var isTesting by remember { mutableStateOf(false) }

    val btPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        btPermissionGranted = granted
        if (granted) {
            pairedDevices = ThermalPrinterHelper.listPairedPrinters(context)
            viewModel.showToast("Ditemukan ${pairedDevices.size} perangkat Bluetooth ter-pair")
        } else {
            viewModel.showToast("Izin Bluetooth ditolak")
        }
    }

    LaunchedEffect(mode, btPermissionGranted) {
        if (mode == "bluetooth" && btPermissionGranted) {
            pairedDevices = ThermalPrinterHelper.listPairedPrinters(context)
        }
    }

    fun currentEditedConfig(): StoreConfig = config.copy(
        printerMode = mode,
        paperSize = paperSize,
        printerTcpHost = tcpHost.trim(),
        printerTcpPort = tcpPort.trim().ifBlank { "9100" },
        printerBluetoothName = btName,
        printerBluetoothAddress = btAddr,
        autoCut = autoCut,
        drawerKick = drawerKick,
        printerAutoPrintOnCheckout = autoPrint,
        printerFeedLines = feedLines,
        printerCopies = copies
    )

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Connection mode card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Metode Koneksi Printer Bill", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "bluetooth" to "Bluetooth",
                        "tcp" to "Wi-Fi / LAN",
                        "system" to "Sistem/PDF"
                    ).forEach { (id, lbl) ->
                        FilterChip(
                            selected = mode == id,
                            onClick = { mode = id },
                            label = { Text(lbl, maxLines = 1, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (mode) {
                    "bluetooth" -> {
                        Surface(
                            color = Navy900.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (btName.isNotBlank()) "Terpilih: $btName" else "Belum ada printer dipilih",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        if (btAddr.isNotBlank()) {
                                            Text(btAddr, style = MaterialTheme.typography.labelSmall, color = Brand600)
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !btPermissionGranted) {
                                            btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                        } else {
                                            pairedDevices = ThermalPrinterHelper.listPairedPrinters(context)
                                            viewModel.showToast("Refresh: ${pairedDevices.size} perangkat ter-pair")
                                        }
                                    }) {
                                        Icon(Icons.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (!btPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Izin BT" else "Scan")
                                    }
                                }

                                if (pairedDevices.isEmpty()) {
                                    Text(
                                        "Pastikan Bluetooth HP aktif & printer thermal sudah di-pair di Pengaturan Bluetooth Android.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    pairedDevices.forEach { dev ->
                                        val isPicked = btAddr == dev.address
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    btName = dev.name
                                                    btAddr = dev.address
                                                },
                                            color = if (isPicked) Cyan500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (isPicked) Cyan500 else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(dev.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(dev.address, style = MaterialTheme.typography.labelSmall, color = Slate500)
                                                }
                                                if (isPicked) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald600)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "tcp" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = tcpHost,
                                onValueChange = { tcpHost = it },
                                label = { Text("IP Address Printer") },
                                placeholder = { Text("192.168.1.100") },
                                singleLine = true,
                                modifier = Modifier.weight(1.7f)
                            )
                            OutlinedTextField(
                                value = tcpPort,
                                onValueChange = { tcpPort = it.filter(Char::isDigit) },
                                label = { Text("Port") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                        Text(
                            "Default ESC/POS LAN/Wi-Fi printer menggunakan port 9100.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        Text(
                            "Menggunakan layanan Print Android bawaan (mendukung printer Wi-Fi, Mopria, dan Simpan sebagai PDF).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Hardware options card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pengaturan Kertas & Hardware", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Lebar Kertas:", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    FilterChip(selected = paperSize == "58mm", onClick = { paperSize = "58mm" }, label = { Text("58mm (32 kol)") })
                    FilterChip(selected = paperSize == "80mm", onClick = { paperSize = "80mm" }, label = { Text("80mm (40 kol)") })
                }

                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Jumlah Salinan (Copies): $copies", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        IconButton(onClick = { if (copies > 1) copies-- }) { Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Kurangi salinan") }
                        IconButton(onClick = { if (copies < 5) copies++ }) { Icon(Icons.Filled.AddCircleOutline, contentDescription = "Tambah salinan") }
                    }
                }

                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Feed Baris Bawah: $feedLines", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        IconButton(onClick = { if (feedLines > 1) feedLines-- }) { Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Kurangi feed") }
                        IconButton(onClick = { if (feedLines < 8) feedLines++ }) { Icon(Icons.Filled.AddCircleOutline, contentDescription = "Tambah feed") }
                    }
                }

                PrinterSwitchRow("Auto-Cut Kertas (ESC/POS GS V)", autoCut) { autoCut = it }
                PrinterSwitchRow("Buka Laci Kasir Otomatis (Drawer Kick)", drawerKick) { drawerKick = it }
                PrinterSwitchRow("Cetak Otomatis Saat Transaksi Selesai", autoPrint) { autoPrint = it }
            }
        }

        // Save + Test Print buttons
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            OutlinedButton(
                onClick = {
                    val cfg = currentEditedConfig()
                    viewModel.updateConfig { cfg }
                    isTesting = true
                    scope.launch {
                        val testText = ThermalPrinterHelper.buildTestPrintText(cfg)
                        val res = ThermalPrinterHelper.sendToConfiguredPrinter(context, testText, cfg, "ArturPOS-TestPrint")
                        isTesting = false
                        viewModel.showToast(res.message)
                    }
                },
                enabled = !isTesting,
                modifier = Modifier.weight(1f).height(50.dp).testTag("printer_test_print_button")
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isTesting) "Mengirim..." else "Test Print")
            }
            Button(
                onClick = {
                    val cfg = currentEditedConfig()
                    viewModel.updateConfig { cfg }
                },
                modifier = Modifier.weight(1.2f).height(50.dp).testTag("printer_save_config_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
            ) {
                Text("Simpan Printer", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun ReceiptDesignerTab(
    config: StoreConfig,
    viewModel: ArturPosViewModel
) {
    var header by remember(config.receiptHeader) { mutableStateOf(config.receiptHeader) }
    var footer by remember(config.receiptFooter) { mutableStateOf(config.receiptFooter) }
    var billPrefix by remember(config.billPrefix) { mutableStateOf(config.billPrefix) }
    var queuePrefix by remember(config.queuePrefix) { mutableStateOf(config.queuePrefix) }
    var lyt by remember(config.printLayout) { mutableStateOf(config.printLayout) }

    val previewTx = remember {
        Transaction(
            id = "sample",
            billNumber = "${config.billPrefix}-0001",
            queueNumber = "${config.queuePrefix}-001",
            cashierId = "u-ksr",
            cashierName = "Nadia Putri",
            customerName = "Ahmad Fauzi",
            tableNumber = "02",
            items = listOf(
                CartItem("p1", "BEV-001", "Artur Signature Aren Latte", 28_000, 8_785, 2, note = "Less Sugar"),
                CartItem("p4", "FOD-001", "Almond Butter Croissant", 29_000, 10_500, 1)
            ),
            subtotal = 85_000,
            serviceFee = 4_250,
            taxFee = 8_925,
            grandTotal = 98_175,
            totalPaid = 100_000,
            change = 1_825,
            payments = listOf(PaymentEntry("pay-cash", "Tunai (Cash)", "cash", 100_000))
        )
    }

    val previewConfig = config.copy(
        receiptHeader = header,
        receiptFooter = footer,
        billPrefix = billPrefix.ifBlank { "BILL" },
        queuePrefix = queuePrefix.ifBlank { "A" },
        printLayout = lyt
    )
    val previewText = remember(previewConfig) { buildThermalReceiptText(previewTx, previewConfig) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live preview card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Slate300),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("LIVE PREVIEW STRUK (${config.paperSize})", style = MaterialTheme.typography.labelSmall, color = Brand600)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = previewText,
                    color = Color.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Teks Header, Footer & Penomoran", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = billPrefix, onValueChange = { billPrefix = it.uppercase() }, label = { Text("Prefix Bill") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = queuePrefix, onValueChange = { queuePrefix = it.uppercase() }, label = { Text("Prefix Antrian") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = header, onValueChange = { header = it }, label = { Text("Header Struk") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Footer Struk") }, modifier = Modifier.fillMaxWidth())
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Elemen Struk Thermal", style = MaterialTheme.typography.titleSmall)
                PrinterSwitchRow("Logo ARTUR POS", lyt.showLogo) { lyt = lyt.copy(showLogo = it) }
                PrinterSwitchRow("Alamat & Telepon Outlet", lyt.showStoreAddress) { lyt = lyt.copy(showStoreAddress = it) }
                PrinterSwitchRow("Nomor Antrian Besar", lyt.showQueueNumber) { lyt = lyt.copy(showQueueNumber = it) }
                PrinterSwitchRow("Nomor Bill / Invoice", lyt.showBillNumber) { lyt = lyt.copy(showBillNumber = it) }
                PrinterSwitchRow("Nama Kasir", lyt.showCashierName) { lyt = lyt.copy(showCashierName = it) }
                PrinterSwitchRow("Nama Pelanggan / Member", lyt.showCustomerMember) { lyt = lyt.copy(showCustomerMember = it) }
                PrinterSwitchRow("Kode SKU di Depan Menu", lyt.showSkuCode) { lyt = lyt.copy(showSkuCode = it) }
                PrinterSwitchRow("Catatan Item (Less Sugar dll)", lyt.showItemNotes) { lyt = lyt.copy(showItemNotes = it) }
                PrinterSwitchRow("Rincian Pajak PB1 / PPN", lyt.showTaxBreakdown) { lyt = lyt.copy(showTaxBreakdown = it) }
                PrinterSwitchRow("Detail Pembayaran & Kembalian", lyt.showPaymentDetails) { lyt = lyt.copy(showPaymentDetails = it) }
                PrinterSwitchRow("Cetak Tiket Dapur / Barista", lyt.showKitchenSlip) { lyt = lyt.copy(showKitchenSlip = it) }
            }
        }

        Button(
            onClick = { viewModel.updateConfig { previewConfig } },
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
        ) {
            Text("Simpan Desain Struk", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun PrinterSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
