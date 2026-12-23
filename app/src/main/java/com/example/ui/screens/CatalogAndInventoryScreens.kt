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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.Product
import com.example.data.RawMaterial
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.ProductImageBox
import com.example.ui.theme.*
import com.example.util.MediaAndQrHelper
import com.example.util.formatRupiah
import java.util.UUID

@Composable
fun ProductsBomScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showAddRm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Produk (${ui.state.products.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Bahan Baku (${ui.state.rawMaterials.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Resep BOM (${ui.state.recipes.size})") })
        }

        when (tab) {
            0 -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Master Menu & Harga", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (ui.state.config.showMenuImages) "Foto menu aktif di Kasir & QR" else "Foto menu disembunyikan",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ui.state.config.showMenuImages) Emerald600 else Slate400
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Switch(
                            checked = ui.state.config.showMenuImages,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(showMenuImages = checked) }
                            }
                        )
                        Button(onClick = { showAddProduct = true }, modifier = Modifier.height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Produk")
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.products, key = { it.id }) { prod ->
                        val margin = prod.price - prod.cost
                        val marginPct = if (prod.price > 0) (margin * 100 / prod.price) else 0
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ProductImageBox(
                                    product = prod,
                                    showMenuImagesGlobal = ui.state.config.showMenuImages,
                                    compact = true,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${prod.sku} • ${prod.division}" + if (prod.barcode.isNotBlank()) " • #${prod.barcode}" else "", style = MaterialTheme.typography.labelSmall, color = Brand600)
                                    Text(prod.name, fontWeight = FontWeight.ExtraBold)
                                    Text("Jual: ${formatRupiah(prod.price)} • HPP: ${formatRupiah(prod.cost)} (Margin $marginPct%)", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                                    Text(
                                        "Stok: ${prod.stock} (Min ${prod.minStock})" + if (!prod.showImage) " • Tanpa Foto" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (prod.stock <= prod.minStock) Rose600 else Emerald600
                                    )
                                }
                                IconButton(onClick = { editingProduct = prod }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit produk")
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Stok Bahan Baku Dapur / Bar", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { showAddRm = true }, colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bahan")
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.rawMaterials, key = { it.id }) { rm ->
                        val low = rm.stock <= rm.minStock
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (low) Rose500 else MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rm.code, style = MaterialTheme.typography.labelSmall, color = Brand600)
                                    Text(rm.name, fontWeight = FontWeight.Bold)
                                    Text("Harga satuan: ${formatRupiah(rm.costPerUnit)} / ${rm.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background((if (low) Rose500 else Emerald500).copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("${rm.stock.toInt()} ${rm.unit}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = if (low) Rose600 else Emerald600)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.recipes, key = { it.id }) { rcp ->
                        val prod = ui.state.products.firstOrNull { it.id == rcp.productId }
                        val costSum = rcp.ingredients.sumOf { ing ->
                            val rm = ui.state.rawMaterials.firstOrNull { it.id == ing.rawMaterialId }
                            (rm?.costPerUnit ?: 0.0) * ing.qty
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(prod?.name ?: rcp.productId, fontWeight = FontWeight.ExtraBold)
                                    Text("Auto-Deduct", style = MaterialTheme.typography.labelSmall, color = Emerald600)
                                }
                                rcp.ingredients.forEach { ing ->
                                    val rm = ui.state.rawMaterials.firstOrNull { it.id == ing.rawMaterialId }
                                    Text("• ${rm?.name ?: ing.rawMaterialId}: ${ing.qty} ${rm?.unit ?: ""}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Estimasi Food Cost / HPP: ${formatRupiah(costSum)}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Brand600)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct || editingProduct != null) {
        val context = LocalContext.current
        val base = editingProduct
        var name by remember { mutableStateOf(base?.name ?: "") }
        var sku by remember { mutableStateOf(base?.sku ?: "MNU-${ui.state.products.size + 1}") }
        var barcode by remember { mutableStateOf(base?.barcode ?: "") }
        var price by remember { mutableStateOf(base?.price?.toString() ?: "25000") }
        var cost by remember { mutableStateOf(base?.cost?.toString() ?: "10000") }
        var stock by remember { mutableStateOf(base?.stock?.toString() ?: "25") }
        var division by remember { mutableStateOf(base?.division ?: "FNB") }
        var imagePath by remember { mutableStateOf(base?.imagePath ?: "") }
        var showImage by remember { mutableStateOf(base?.showImage ?: true) }
        var showBarcodeScanner by remember { mutableStateOf(false) }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                val saved = MediaAndQrHelper.saveMenuImageFromUri(context, uri, sku.ifBlank { "menu" })
                if (saved != null) {
                    if (imagePath.isNotBlank() && imagePath != base?.imagePath) {
                        MediaAndQrHelper.deleteMenuImage(imagePath)
                    }
                    imagePath = saved
                    showImage = true
                    viewModel.showToast("Foto menu berhasil diunggah")
                } else {
                    viewModel.showToast("Gagal membaca file gambar")
                }
            }
        }

        val previewProd = Product(
            id = base?.id ?: "preview",
            sku = sku,
            barcode = barcode,
            name = name,
            classId = base?.classId ?: "",
            groupId = base?.groupId ?: "",
            price = price.toLongOrNull() ?: 0L,
            cost = cost.toLongOrNull() ?: 0L,
            stock = stock.toIntOrNull() ?: 0,
            division = division,
            drawableKey = base?.drawableKey ?: "",
            imagePath = imagePath,
            showImage = showImage
        )

        AlertDialog(
            onDismissRequest = { showAddProduct = false; editingProduct = null },
            title = { Text(if (base == null) "Tambah Produk Baru" else "Edit Produk") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Photo upload & visibility controls
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProductImageBox(
                                    product = previewProd,
                                    showMenuImagesGlobal = true,
                                    compact = true,
                                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_menu_photo_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                                    ) {
                                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (imagePath.isBlank()) "Upload Foto" else "Ganti Foto", maxLines = 1)
                                    }
                                    if (imagePath.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { imagePath = "" },
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = Rose600)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Hapus Foto", color = Rose600)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Tampilkan gambar di Kasir & QR", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = showImage, onCheckedChange = { showImage = it })
                            }
                        }
                    }

                    OutlinedTextField(value = sku, onValueChange = { sku = it.uppercase() }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text("Barcode / EAN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = { showBarcodeScanner = true },
                            modifier = Modifier.size(48.dp).testTag("product_scan_barcode_button")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan barcode produk")
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Produk / Menu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Harga Jual (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit) }, label = { Text("HPP / Modal (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stok Awal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = division == "FNB", onClick = { division = "FNB" }, label = { Text("F&B") })
                        FilterChip(selected = division == "RETAIL", onClick = { division = "RETAIL" }, label = { Text("RETAIL") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val firstCls = ui.state.classes.firstOrNull()?.id ?: "cls-1"
                    val firstGrp = ui.state.groups.firstOrNull()?.id ?: "grp-1"
                    viewModel.saveProduct(
                        Product(
                            id = base?.id ?: "p-${UUID.randomUUID().toString().take(6)}",
                            sku = sku.ifBlank { "SKU-NEW" },
                            barcode = barcode.trim(),
                            name = name.ifBlank { "Menu Baru" },
                            classId = base?.classId ?: firstCls,
                            groupId = base?.groupId ?: firstGrp,
                            price = price.toLongOrNull() ?: 0L,
                            cost = cost.toLongOrNull() ?: 0L,
                            stock = stock.toIntOrNull() ?: 0,
                            division = division,
                            drawableKey = base?.drawableKey ?: "",
                            imagePath = imagePath,
                            showImage = showImage
                        )
                    )
                    showAddProduct = false
                    editingProduct = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddProduct = false; editingProduct = null }) { Text("Batal") }
            }
        )

        if (showBarcodeScanner) {
            BarcodeScannerDialog(
                title = "Scan Barcode Produk",
                subtitle = "Arahkan kamera ke barcode kemasan untuk mengisi otomatis",
                continuousMode = false,
                onScanned = { scanned -> barcode = scanned },
                onDismiss = { showBarcodeScanner = false }
            )
        }
    }

    if (showAddRm) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("Gram") }
        var stock by remember { mutableStateOf("1000") }
        var cost by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddRm = false },
            title = { Text("Tambah Bahan Baku") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Bahan") }, singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Satuan (Gram/ml/Pcs)") }, singleLine = true)
                    OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stok Awal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit) }, label = { Text("Harga per Satuan (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveRawMaterial(
                        RawMaterial(
                            id = "rm-${UUID.randomUUID().toString().take(6)}",
                            code = "RM-${(ui.state.rawMaterials.size + 1).toString().padStart(3, '0')}",
                            name = name.ifBlank { "Bahan Baru" },
                            unit = unit.ifBlank { "Unit" },
                            stock = stock.toDoubleOrNull() ?: 0.0,
                            minStock = 100.0,
                            costPerUnit = cost.toDoubleOrNull() ?: 0.0
                        )
                    )
                    showAddRm = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddRm = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun InventoryScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var opnameTarget by remember { mutableStateOf<Product?>(null) }
    var poTarget by remember { mutableStateOf<Product?>(null) }
    var wasteTarget by remember { mutableStateOf<Product?>(null) }
    var showAddSupplier by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Stok & Opname") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Supplier (${ui.state.suppliers.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Waste (${ui.state.wasteLogs.size})") })
        }

        when (tab) {
            0 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.products, key = { it.id }) { prod ->
                        val whMap = ui.state.warehouseStocks[prod.id] ?: emptyMap()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, fontWeight = FontWeight.ExtraBold)
                                        Text("Total: ${prod.stock} | Toko Utama: ${whMap["wh-main"] ?: prod.stock} | Gudang: ${whMap["wh-back"] ?: 0}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                                    }
                                    Text(formatRupiah(prod.stock * prod.cost), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Brand600)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { poTarget = prod }, modifier = Modifier.weight(1f)) { Text("PO Masuk", maxLines = 1) }
                                    OutlinedButton(onClick = { opnameTarget = prod }, modifier = Modifier.weight(1f)) { Text("Opname", maxLines = 1) }
                                    OutlinedButton(onClick = { wasteTarget = prod }, modifier = Modifier.weight(1f)) { Text("Waste", maxLines = 1, color = Rose600) }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daftar Supplier & Principal", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { showAddSupplier = true }, colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)) {
                        Text("+ Supplier")
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(ui.state.suppliers, key = { it.id }) { sup ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${sup.code} • ${sup.paymentTerms}", style = MaterialTheme.typography.labelSmall, color = Brand600)
                                Text(sup.name, fontWeight = FontWeight.ExtraBold)
                                Text("${sup.contactPerson} • ${sup.phone}", style = MaterialTheme.typography.bodySmall)
                                Text(sup.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            2 -> {
                if (ui.state.wasteLogs.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Belum ada pencatatan waste / barang expired", color = Slate400)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(ui.state.wasteLogs, key = { it.id }) { w ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, Rose500.copy(alpha = 0.4f))
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${w.itemName} (x${w.qty})", fontWeight = FontWeight.Bold)
                                        Text("${w.ref} • ${w.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(formatRupiah(w.totalCost), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Rose600)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    opnameTarget?.let { prod ->
        var actual by remember { mutableStateOf(prod.stock.toString()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { opnameTarget = null },
            title = { Text("Stock Opname: ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Stok sistem saat ini: ${prod.stock}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = actual, onValueChange = { actual = it.filter(Char::isDigit) }, label = { Text("Stok Fisik Aktual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan Selisih") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adjustStockOpname(prod.id, actual.toIntOrNull() ?: prod.stock, note)
                    opnameTarget = null
                }) { Text("Posting Opname") }
            },
            dismissButton = { TextButton(onClick = { opnameTarget = null }) { Text("Batal") } }
        )
    }

    poTarget?.let { prod ->
        var qty by remember { mutableStateOf("10") }
        val supName = ui.state.suppliers.firstOrNull()?.name ?: "Supplier Umum"
        AlertDialog(
            onDismissRequest = { poTarget = null },
            title = { Text("Terima Stok PO: ${prod.name}") },
            text = {
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Qty Masuk dari $supName") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.receiveInboundStock(prod.id, qty.toIntOrNull() ?: 0, supName)
                    poTarget = null
                }) { Text("Simpan PO") }
            },
            dismissButton = { TextButton(onClick = { poTarget = null }) { Text("Batal") } }
        )
    }

    wasteTarget?.let { prod ->
        var qty by remember { mutableStateOf("1") }
        var reason by remember { mutableStateOf("Expired / Rusak") }
        AlertDialog(
            onDismissRequest = { wasteTarget = null },
            title = { Text("Catat Waste / Expired: ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Qty Waste") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Alasan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.logWasteItem(prod.id, qty.toIntOrNull() ?: 1, reason)
                    wasteTarget = null
                }, colors = ButtonDefaults.buttonColors(containerColor = Rose600)) { Text("Catat Beban 5205") }
            },
            dismissButton = { TextButton(onClick = { wasteTarget = null }) { Text("Batal") } }
        )
    }

    if (showAddSupplier) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var terms by remember { mutableStateOf("TOP 14 Hari") }
        AlertDialog(
            onDismissRequest = { showAddSupplier = false },
            title = { Text("Tambah Supplier") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Supplier") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No. Telepon / WA") }, singleLine = true)
                    OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Termin Pembayaran") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addSupplier(name, phone, "Distributor", terms)
                    showAddSupplier = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text("Batal") } }
        )
    }
}
