package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.ProductImageBox
import com.example.ui.theme.*
import com.example.util.ThermalPrinterHelper
import com.example.util.buildThermalReceiptText
import com.example.util.formatRupiah
import kotlinx.coroutines.launch

@Composable
fun PosScreen(
    ui: PosUiState,
    viewModel: ArturPosViewModel
) {
    val totals = remember(
        ui.cart, ui.selectedMemberId, ui.selectedPromoId,
        ui.selectedVoucherId, ui.redeemPointsUsed,
        ui.manualTxDiscountPercent, ui.state.config
    ) { viewModel.calculateCartTotals(ui) }

    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showHoldDialog by remember { mutableStateOf(false) }
    var showTableSendDialog by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var editingCartIdx by remember { mutableStateOf<Int?>(null) }

    val filteredProducts = remember(ui.state.products, ui.posSelectedClassId, ui.posSearchQuery) {
        ui.state.products.filter { p ->
            p.active &&
                (ui.posSelectedClassId == "ALL" || p.classId == ui.posSelectedClassId) &&
                (ui.posSearchQuery.isBlank() ||
                    p.name.contains(ui.posSearchQuery, ignoreCase = true) ||
                    p.sku.contains(ui.posSearchQuery, ignoreCase = true) ||
                    p.barcode.contains(ui.posSearchQuery, ignoreCase = true))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PosCatalogPane(
                    ui = ui,
                    products = filteredProducts,
                    viewModel = viewModel,
                    onOpenScanner = { showBarcodeScanner = true },
                    modifier = Modifier.weight(1.4f)
                )
                PosCartPane(
                    ui = ui,
                    totals = totals,
                    viewModel = viewModel,
                    onEditItem = { editingCartIdx = it },
                    onHold = { showHoldDialog = true },
                    onSendTable = { showTableSendDialog = true },
                    onCheckout = { showCheckoutDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                PosCatalogPane(
                    ui = ui,
                    products = filteredProducts,
                    viewModel = viewModel,
                    onOpenScanner = { showBarcodeScanner = true },
                    bottomPadding = if (ui.cart.isNotEmpty()) 96.dp else 16.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )

                // Sticky cart summary bar on compact screens
                if (ui.cart.isNotEmpty()) {
                    val qtySum = ui.cart.sumOf { it.qty }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCartSheet = true }
                            .testTag("pos_open_cart_bar"),
                        color = Navy900,
                        shadowElevation = 10.dp,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Cyan500),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$qtySum",
                                        fontWeight = FontWeight.Black,
                                        color = Navy950
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (ui.activeTableIdForPos != null) {
                                            val tn = ui.state.tables.firstOrNull { it.id == ui.activeTableIdForPos }?.tableNumber ?: "-"
                                            "Keranjang • Meja $tn"
                                        } else "Keranjang Aktif",
                                        color = Slate300,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = formatRupiah(totals.grandTotal),
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Lihat & Bayar", color = Cyan400, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Cyan400)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCartSheet) {
        Dialog(onDismissRequest = { showCartSheet = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                PosCartPane(
                    ui = ui,
                    totals = totals,
                    viewModel = viewModel,
                    onEditItem = { editingCartIdx = it },
                    onHold = {
                        showCartSheet = false
                        showHoldDialog = true
                    },
                    onSendTable = {
                        showCartSheet = false
                        showTableSendDialog = true
                    },
                    onCheckout = {
                        showCartSheet = false
                        showCheckoutDialog = true
                    },
                    onClose = { showCartSheet = false }
                )
            }
        }
    }

    if (showCheckoutDialog) {
        CheckoutDialog(
            ui = ui,
            totals = totals,
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { payments ->
                showCheckoutDialog = false
                viewModel.completeCheckout(payments)
            }
        )
    }

    if (showHoldDialog) {
        var label by remember { mutableStateOf(ui.cartCustomerName) }
        AlertDialog(
            onDismissRequest = { showHoldDialog = false },
            title = { Text("Tahan Bill (Hold Bill)", fontWeight = FontWeight.ExtraBold) },
            text = {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label / Nama Pelanggan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.holdCurrentBill(label)
                    showHoldDialog = false
                }) { Text("Simpan Hold") }
            },
            dismissButton = {
                TextButton(onClick = { showHoldDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showTableSendDialog) {
        AlertDialog(
            onDismissRequest = { showTableSendDialog = false },
            title = { Text("Kirim Pesanan ke Meja & KDS", fontWeight = FontWeight.ExtraBold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 320.dp)) {
                    items(ui.state.tables) { tbl ->
                        val statusColor = when (tbl.status) {
                            "KOSONG" -> Emerald600
                            "TERISI" -> Amber600
                            "BOOKED" -> Indigo500
                            else -> Rose600
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.commitCartToTable(tbl.id)
                                    showTableSendDialog = false
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Meja ${tbl.tableNumber}", fontWeight = FontWeight.ExtraBold)
                                    Text("${tbl.areaName} • ${tbl.capacity} Kursi", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(tbl.status, style = MaterialTheme.typography.labelSmall, color = statusColor)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTableSendDialog = false }) { Text("Tutup") }
            }
        )
    }

    editingCartIdx?.let { idx ->
        val item = ui.cart.getOrNull(idx)
        if (item != null) {
            var note by remember { mutableStateOf(item.note) }
            var discText by remember { mutableStateOf(if (item.manualDiscountPercent > 0) item.manualDiscountPercent.toInt().toString() else "") }
            AlertDialog(
                onDismissRequest = { editingCartIdx = null },
                title = { Text(item.name, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Catatan Menu (Less Sugar / No Ice)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = discText,
                            onValueChange = { discText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Diskon Manual Item (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.updateCartItemDetails(idx, note, discText.toDoubleOrNull() ?: 0.0)
                        editingCartIdx = null
                    }) { Text("Simpan") }
                },
                dismissButton = {
                    TextButton(onClick = { editingCartIdx = null }) { Text("Batal") }
                }
            )
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "Scan Barcode Kasir",
            subtitle = "Arahkan kamera ke barcode/SKU — item otomatis masuk keranjang",
            continuousMode = true,
            onScanned = { code -> viewModel.scanBarcodeToCart(code) },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
private fun PosCatalogPane(
    ui: PosUiState,
    products: List<Product>,
    viewModel: ArturPosViewModel,
    onOpenScanner: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Active table banner
        if (ui.activeTableIdForPos != null) {
            val tbl = ui.state.tables.firstOrNull { it.id == ui.activeTableIdForPos }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Amber500.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Amber500.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Order Aktif: Meja ${tbl?.tableNumber ?: "-"} (${tbl?.areaName ?: ""})",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { viewModel.clearCart() }) { Text("Lepas Meja") }
                }
            }
        }

        // Search input + Camera Barcode Scanner button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = ui.posSearchQuery,
                onValueChange = { viewModel.updatePosSearch(it) },
                placeholder = { Text("Cari menu, SKU, atau barcode...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (ui.posSearchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.updatePosSearch("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pos_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            FilledIconButton(
                onClick = onOpenScanner,
                modifier = Modifier.size(52.dp).testTag("pos_scan_barcode_button"),
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Navy900,
                    contentColor = Cyan400
                )
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan barcode pakai kamera HP")
            }
        }

        // Category chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = ui.posSelectedClassId == "ALL",
                    onClick = { viewModel.selectPosClass("ALL") },
                    label = { Text("Semua Menu") }
                )
            }
            items(ui.state.classes) { cls ->
                FilterChip(
                    selected = ui.posSelectedClassId == cls.id,
                    onClick = { viewModel.selectPosClass(cls.id) },
                    label = { Text(cls.name) }
                )
            }
        }

        // Bundle quick pills
        if (ui.state.bundles.any { it.active }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.state.bundles.filter { it.active }) { bnd ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.addBundleToCart(bnd) },
                        color = Cyan500.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = Brand600, modifier = Modifier.size(16.dp))
                            Text(bnd.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                formatRupiah(bnd.price),
                                style = MaterialTheme.typography.labelSmall,
                                color = Brand600
                            )
                        }
                    }
                }
            }
        }

        // Product grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = bottomPadding),
            modifier = Modifier.weight(1f)
        ) {
            items(products, key = { it.id }) { prod ->
                ProductCard(
                    product = prod,
                    showMenuImagesGlobal = ui.state.config.showMenuImages,
                    onClick = { viewModel.addProductToCart(prod) }
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    showMenuImagesGlobal: Boolean = true,
    onClick: () -> Unit
) {
    val lowStock = product.stock <= product.minStock
    val displayImageArea = showMenuImagesGlobal && product.showImage
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("product_card_${product.sku}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            if (displayImageArea) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    ProductImageBox(
                        product = product,
                        showMenuImagesGlobal = showMenuImagesGlobal,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Stock pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (lowStock) Rose600 else Navy900.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Stok ${product.stock}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (product.promoPercent > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Amber500)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "-${product.promoPercent.toInt()}%",
                                color = Navy950,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (product.division == "FNB") Navy900.copy(alpha = 0.08f) else Slate200.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(product.sku, style = MaterialTheme.typography.labelSmall, color = Brand600)
                    Text(
                        "Stok ${product.stock}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lowStock) Rose600 else Emerald600
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRupiah(product.price),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = product.division,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PosCartPane(
    ui: PosUiState,
    totals: CartTotals,
    viewModel: ArturPosViewModel,
    onEditItem: (Int) -> Unit,
    onHold: () -> Unit,
    onSendTable: () -> Unit,
    onCheckout: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Keranjang Kasir", style = MaterialTheme.typography.titleMedium)
                    Text(
                        ui.cartCustomerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    if (ui.cart.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearCart() }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Kosongkan keranjang", tint = Rose500)
                        }
                    }
                    if (onClose != null) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup")
                        }
                    }
                }
            }

            // Quick member picker
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                item {
                    FilterChip(
                        selected = ui.selectedMemberId == null,
                        onClick = { viewModel.selectMember(null) },
                        label = { Text("Umum") }
                    )
                }
                items(ui.state.members) { m ->
                    FilterChip(
                        selected = ui.selectedMemberId == m.id,
                        onClick = { viewModel.selectMember(m.id) },
                        label = { Text(m.name.substringBefore(" ")) }
                    )
                }
            }

            HorizontalDivider()

            if (ui.cart.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = Slate400
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Ketuk produk untuk menambahkan", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(ui.cart) { idx, item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onEditItem(idx) },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        formatRupiah(item.price) +
                                            if (maxOf(item.promoPercent, item.manualDiscountPercent) > 0) " (-${maxOf(item.promoPercent, item.manualDiscountPercent).toInt()}%)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text("* ${item.note}", style = MaterialTheme.typography.bodySmall, color = Amber600)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.updateCartQty(idx, -1) }) {
                                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Kurangi", modifier = Modifier.size(22.dp))
                                    }
                                    Text(
                                        "${item.qty}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Black
                                    )
                                    IconButton(onClick = { viewModel.updateCartQty(idx, 1) }) {
                                        Icon(Icons.Filled.AddCircleOutline, contentDescription = "Tambah", modifier = Modifier.size(22.dp), tint = Brand600)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SummaryRow("Subtotal", formatRupiah(totals.subtotal))
                val disc = totals.totalItemDiscount + totals.memberDiscount + totals.txDiscount + totals.pointsDiscount
                if (disc > 0) SummaryRow("Total Diskon", "-${formatRupiah(disc)}", Emerald600)
                if (totals.serviceFee > 0) SummaryRow("Service (${ui.state.config.defaultServicePercent.toInt()}%)", formatRupiah(totals.serviceFee))
                if (totals.taxFee > 0) SummaryRow("Pajak PB1/PPN (${ui.state.config.defaultTaxPercent.toInt()}%)", formatRupiah(totals.taxFee))
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("GRAND TOTAL", fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Text(
                        formatRupiah(totals.grandTotal),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onHold,
                    enabled = ui.cart.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Hold", maxLines = 1)
                }
                if (ui.state.config.businessMode != "RETAIL") {
                    OutlinedButton(
                        onClick = onSendTable,
                        enabled = ui.cart.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Meja/KDS", maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onCheckout,
                enabled = ui.cart.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pos_checkout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
            ) {
                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("BAYAR • ${formatRupiah(totals.grandTotal)}", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun CheckoutDialog(
    ui: PosUiState,
    totals: CartTotals,
    onDismiss: () -> Unit,
    onConfirm: (List<PaymentEntry>) -> Unit
) {
    val activeMethods = ui.state.paymentTypes.filter { it.active }
    var selectedMethod by remember { mutableStateOf(activeMethods.firstOrNull() ?: PaymentType("pay-cash", "Tunai (Cash)", "cash", "1-1010")) }
    var amountText by remember { mutableStateOf(totals.grandTotal.toString()) }
    val paid = amountText.toLongOrNull() ?: 0L
    val change = (paid - totals.grandTotal).coerceAtLeast(0L)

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Pembayaran Kasir", style = MaterialTheme.typography.headlineSmall)
                Surface(
                    color = Navy900,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL TAGIHAN", style = MaterialTheme.typography.labelSmall, color = Cyan400)
                        Text(
                            formatRupiah(totals.grandTotal),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                    }
                }

                Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeMethods) { pm ->
                        FilterChip(
                            selected = selectedMethod.id == pm.id,
                            onClick = {
                                selectedMethod = pm
                                amountText = totals.grandTotal.toString()
                            },
                            label = { Text(pm.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal Dibayar (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth().testTag("checkout_amount_input")
                )

                if (selectedMethod.type == "cash") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(totals.grandTotal, 50_000L, 100_000L, 200_000L).distinct().take(4).forEach { amt ->
                            OutlinedButton(
                                onClick = { amountText = amt.toString() },
                                modifier = Modifier.weight(1f).height(48.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(
                                    if (amt == totals.grandTotal) "Uang Pas" else "${amt / 1000}K",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = if (paid >= totals.grandTotal) Emerald500.copy(alpha = 0.14f) else Rose500.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (paid >= totals.grandTotal) "Kembalian" else "Kurang Bayar", fontWeight = FontWeight.Bold)
                        Text(
                            formatRupiah(if (paid >= totals.grandTotal) change else totals.grandTotal - paid),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Black,
                            color = if (paid >= totals.grandTotal) Emerald600 else Rose600
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                listOf(PaymentEntry(selectedMethod.id, selectedMethod.name, selectedMethod.type, paid))
                            )
                        },
                        enabled = paid >= totals.grandTotal,
                        modifier = Modifier.weight(1.4f).height(50.dp).testTag("checkout_confirm_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White)
                    ) {
                        Text("Selesaikan & Struk", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ThermalReceiptDialog(
    transaction: Transaction,
    config: StoreConfig,
    autoPrintOnOpen: Boolean = false,
    onAutoPrintConsumed: () -> Unit = {},
    onToast: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val receiptText = remember(transaction, config) { buildThermalReceiptText(transaction, config) }
    var isPrinting by remember { mutableStateOf(false) }

    LaunchedEffect(transaction.id) {
        if (autoPrintOnOpen) {
            onAutoPrintConsumed()
            isPrinting = true
            val res = ThermalPrinterHelper.sendToConfiguredPrinter(
                context, receiptText, config, "ArturPOS-${transaction.billNumber}"
            )
            isPrinting = false
            onToast("Auto-Print: ${res.message}")
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Struk Thermal (${config.paperSize})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Mode: ${config.printerMode.uppercase()}" +
                                if (config.printerMode == "bluetooth" && config.printerBluetoothName.isNotBlank()) " • ${config.printerBluetoothName}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = Brand600
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                Surface(
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate300),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp)
                ) {
                    Text(
                        text = receiptText,
                        color = Color.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            isPrinting = true
                            scope.launch {
                                val res = ThermalPrinterHelper.sendToConfiguredPrinter(
                                    context, receiptText, config, "ArturPOS-${transaction.billNumber}"
                                )
                                isPrinting = false
                                onToast(res.message)
                            }
                        },
                        enabled = !isPrinting,
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("receipt_print_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPrinting) "Mencetak..." else "Cetak Bill", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = {
                            ThermalPrinterHelper.shareText(context, "Struk ${transaction.billNumber}", receiptText)
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Bagikan struk", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
