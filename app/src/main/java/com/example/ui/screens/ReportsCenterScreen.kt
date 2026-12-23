package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.ArturPosViewModel
import com.example.ui.PosUiState
import com.example.ui.theme.*
import com.example.util.ThermalPrinterHelper
import com.example.util.formatDateTime
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(ui: PosUiState, viewModel: ArturPosViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableIntStateOf(0) } // 0=Preview & Print, 1=Designer, 2=Rekomendasi
    var selectedReportId by remember { mutableStateOf("sales_transactions") }
    var periodDays by remember { mutableIntStateOf(30) } // 1, 7, 30, 0(all)
    var catalogFilter by remember { mutableStateOf("ALL") } // ALL, RETAIL, FNB, HYBRID

    val currentDef = remember(selectedReportId) {
        ReportCatalog.definitions.firstOrNull { it.id == selectedReportId } ?: ReportCatalog.definitions.first()
    }
    val reportData = remember(ui.state, selectedReportId, periodDays) {
        ReportCatalog.generate(ui.state, selectedReportId, periodDays)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Sub-navigation tabs
        TabRow(selectedTabIndex = subTab) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text("Preview & Print", maxLines = 1, fontSize = 12.sp) },
                modifier = Modifier.testTag("reports_tab_preview")
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text("Edit Desain", maxLines = 1, fontSize = 12.sp) },
                modifier = Modifier.testTag("reports_tab_designer")
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = { Text("Rekomendasi (${ReportCatalog.definitions.size})", maxLines = 1, fontSize = 12.sp) },
                modifier = Modifier.testTag("reports_tab_catalog")
            )
        }

        when (subTab) {
            0 -> ReportPreviewPrintTab(
                ui = ui,
                data = reportData,
                selectedReportId = selectedReportId,
                onSelectReport = { selectedReportId = it },
                periodDays = periodDays,
                onPeriodChange = { periodDays = it },
                onOpenDesigner = { subTab = 1 },
                onPrintPdf = {
                    val html = ReportCatalog.buildPrintableHtml(reportData, ui.state.config)
                    ThermalPrinterHelper.printHtmlDocument(context, html, "ArturPOS-${currentDef.id}")
                    viewModel.showToast("Membuka Print / Simpan PDF...")
                },
                onPrintThermal = {
                    scope.launch {
                        val txt = ReportCatalog.buildPlainTextReport(reportData, ui.state.config)
                        val res = ThermalPrinterHelper.sendToConfiguredPrinter(
                            context, txt, ui.state.config, "ArturPOS-${currentDef.id}"
                        )
                        viewModel.showToast(res.message)
                    }
                },
                onShare = {
                    val txt = ReportCatalog.buildPlainTextReport(reportData, ui.state.config)
                    ThermalPrinterHelper.shareText(context, reportData.template.customTitle, txt)
                }
            )
            1 -> ReportDesignerTab(
                def = currentDef,
                savedTemplate = reportData.template,
                onSave = { tpl ->
                    viewModel.saveReportTemplate(tpl)
                    subTab = 0
                },
                onReset = {
                    viewModel.resetReportTemplate(currentDef.id)
                }
            )
            2 -> ReportCatalogRecommendationTab(
                businessMode = ui.state.config.businessMode,
                filter = catalogFilter,
                onFilterChange = { catalogFilter = it },
                selectedReportId = selectedReportId,
                onPickReport = { id ->
                    selectedReportId = id
                    subTab = 0
                }
            )
        }
    }
}

@Composable
private fun ReportPreviewPrintTab(
    ui: PosUiState,
    data: GeneratedReportData,
    selectedReportId: String,
    onSelectReport: (String) -> Unit,
    periodDays: Int,
    onPeriodChange: (Int) -> Unit,
    onOpenDesigner: () -> Unit,
    onPrintPdf: () -> Unit,
    onPrintThermal: () -> Unit,
    onShare: () -> Unit
) {
    val accent = parseHexColor(data.template.accentColorHex)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        // Quick report selector strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ReportCatalog.definitions) { def ->
                FilterChip(
                    selected = def.id == selectedReportId,
                    onClick = { onSelectReport(def.id) },
                    label = { Text(def.name.substringBefore(" ("), maxLines = 1, fontSize = 12.sp) }
                )
            }
        }

        // Period selector + action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(listOf(1 to "Hari Ini", 7 to "7 Hari", 30 to "30 Hari", 0 to "Semua")) { (days, lbl) ->
                    AssistChip(
                        onClick = { onPeriodChange(days) },
                        label = {
                            Text(
                                lbl,
                                fontWeight = if (periodDays == days) FontWeight.Black else FontWeight.Normal,
                                color = if (periodDays == days) Cyan400 else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (periodDays == days) Navy900 else MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
            IconButton(onClick = onOpenDesigner) {
                Icon(Icons.Filled.Tune, contentDescription = "Edit desain laporan", tint = Brand600)
            }
        }

        // Live document preview card (paper-like)
        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Slate300),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with accent bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(accent, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (data.template.showStoreLogo) {
                                Text(ui.state.config.storeName, fontWeight = FontWeight.Black, color = accent, fontSize = 14.sp)
                            }
                            if (data.template.showStoreContact) {
                                Text("${ui.state.config.storeAddress} • ${ui.state.config.storePhone}", fontSize = 9.sp, color = Slate500)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(data.template.customTitle, fontWeight = FontWeight.Black, color = Slate900, fontSize = 13.sp)
                            Text(data.template.subtitle, fontSize = 10.sp, color = Slate500)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(color = accent.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    data.template.paperFormat.replace("_", " "),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Text(data.periodLabel, fontSize = 9.sp, color = Slate600)
                            Text(formatDateTime(System.currentTimeMillis()), fontSize = 8.sp, color = Slate400)
                        }
                    }
                }

                if (data.template.headerNote.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate100, RoundedCornerShape(6.dp))
                            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(data.template.headerNote, fontSize = 9.sp, color = Slate700)
                    }
                }

                // KPI summary strip
                if (data.template.showSummaryCards && data.metrics.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(data.metrics) { m ->
                            Surface(
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(m.label.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Slate500)
                                    Text(m.value, fontSize = 12.sp, fontWeight = FontWeight.Black, fontFamily = JetBrainsMonoFontFamily, color = accent)
                                }
                            }
                        }
                    }
                }

                // Horizontally scrollable table
                Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .background(accent)
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        if (data.template.showRowNumbers) {
                            Text("No", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                        }
                        data.headers.forEach { (label, align) ->
                            Text(
                                text = label,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                textAlign = toTextAlign(align),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(96.dp).padding(horizontal = 4.dp)
                            )
                        }
                    }
                    if (data.rows.isEmpty()) {
                        Text(
                            "Belum ada data pada periode ${data.periodLabel}.",
                            fontSize = 10.sp,
                            color = Slate500,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        data.rows.forEachIndexed { idx, row ->
                            val bg = if (data.template.zebraStriping && idx % 2 == 1) Slate50 else Color.White
                            Row(
                                modifier = Modifier
                                    .background(bg)
                                    .padding(vertical = 5.dp, horizontal = 4.dp)
                            ) {
                                if (data.template.showRowNumbers) {
                                    Text("${idx + 1}", fontSize = 9.sp, color = Slate700, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                                }
                                row.forEachIndexed { ci, cell ->
                                    val align = data.headers.getOrNull(ci)?.second ?: "left"
                                    Text(
                                        text = cell,
                                        fontSize = 9.sp,
                                        color = Slate900,
                                        fontFamily = if (align == "right") JetBrainsMonoFontFamily else InterFontFamily,
                                        textAlign = toTextAlign(align),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(96.dp).padding(horizontal = 4.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = Slate200)
                        }
                    }
                }

                if (data.template.footerNote.isNotBlank()) {
                    Text(data.template.footerNote, fontSize = 9.sp, color = Slate500, modifier = Modifier.padding(top = 4.dp))
                }

                if (data.template.showSignatureBlock) {
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(data.template.sigLeftTitle, fontSize = 9.sp, color = Slate700, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(28.dp))
                            Box(modifier = Modifier.fillMaxWidth(0.75f).height(1.dp).background(Slate900))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(data.template.sigRightTitle, fontSize = 9.sp, color = Slate700, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(28.dp))
                            Box(modifier = Modifier.fillMaxWidth(0.75f).height(1.dp).background(Slate900))
                        }
                    }
                }
            }
        }

        // Bottom print/share action bar
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPrintPdf,
                modifier = Modifier.weight(1.3f).height(48.dp).testTag("report_print_pdf_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Print / PDF", maxLines = 1, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onPrintThermal,
                modifier = Modifier.weight(1f).height(48.dp).testTag("report_print_thermal_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Struk", maxLines = 1)
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Bagikan laporan", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ReportDesignerTab(
    def: ReportDefinition,
    savedTemplate: ReportTemplate,
    onSave: (ReportTemplate) -> Unit,
    onReset: () -> Unit
) {
    var title by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.customTitle) }
    var subtitle by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.subtitle) }
    var headerNote by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.headerNote) }
    var footerNote by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.footerNote) }
    var accentHex by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.accentColorHex) }
    var paperFormat by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.paperFormat) }
    var showLogo by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.showStoreLogo) }
    var showContact by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.showStoreContact) }
    var showSummary by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.showSummaryCards) }
    var showSig by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.showSignatureBlock) }
    var showRowNum by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.showRowNumbers) }
    var zebra by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.zebraStriping) }
    var sigLeft by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.sigLeftTitle) }
    var sigRight by remember(def.id, savedTemplate) { mutableStateOf(savedTemplate.sigRightTitle) }
    var activeFields by remember(def.id, savedTemplate) {
        mutableStateOf(
            savedTemplate.activeFields.ifEmpty { def.availableFields.filter { it.defaultOn }.map { it.key } }.toSet()
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = Cyan500.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Rekomendasi Format: ${def.recommendedFormat.replace("_", " ")}", fontWeight = FontWeight.Black, color = Brand700, fontSize = 12.sp)
                Text(def.recommendedReason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Identitas & Teks Laporan", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Laporan") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subjudul") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = headerNote, onValueChange = { headerNote = it }, label = { Text("Catatan Header") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text("Catatan Footer") }, modifier = Modifier.fillMaxWidth())
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ukuran Kertas & Warna Aksen", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportCatalog.paperFormats) { (code, lbl) ->
                        FilterChip(
                            selected = paperFormat == code,
                            onClick = { paperFormat = code },
                            label = { Text(lbl) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportCatalog.accentColors.forEach { (hex, _) ->
                        val c = parseHexColor(hex)
                        val selected = accentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { accentHex = hex }
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (selected) 3.dp else 1.dp, if (selected) Cyan400 else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Komponen Visual Laporan", style = MaterialTheme.typography.titleSmall)
                ToggleRow("Tampilkan Logo / Nama Toko", showLogo) { showLogo = it }
                ToggleRow("Tampilkan Alamat & Telepon", showContact) { showContact = it }
                ToggleRow("Tampilkan Kartu Ringkasan KPI", showSummary) { showSummary = it }
                ToggleRow("Tampilkan Nomor Urut Baris", showRowNum) { showRowNum = it }
                ToggleRow("Warna Baris Selang-Seling (Zebra)", zebra) { zebra = it }
                ToggleRow("Tampilkan Blok Tanda Tangan", showSig) { showSig = it }
                if (showSig) {
                    OutlinedTextField(value = sigLeft, onValueChange = { sigLeft = it }, label = { Text("Jabatan TTD Kiri") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sigRight, onValueChange = { sigRight = it }, label = { Text("Jabatan TTD Kanan") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pilih Kolom Data (Fields)", style = MaterialTheme.typography.titleSmall)
                def.availableFields.forEach { field ->
                    val checked = field.key in activeFields
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                activeFields = if (checked && activeFields.size > 1) activeFields - field.key
                                else activeFields + field.key
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(field.label, fontWeight = FontWeight.SemiBold)
                            Text("Rata ${field.align}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { on ->
                                activeFields = if (!on && activeFields.size > 1) activeFields - field.key
                                else activeFields + field.key
                            }
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f).height(50.dp)) {
                Text("Reset Default")
            }
            Button(
                onClick = {
                    onSave(
                        ReportTemplate(
                            reportId = def.id,
                            customTitle = title.ifBlank { def.name.uppercase() },
                            subtitle = subtitle,
                            headerNote = headerNote,
                            footerNote = footerNote,
                            accentColorHex = accentHex,
                            paperFormat = paperFormat,
                            showStoreLogo = showLogo,
                            showStoreContact = showContact,
                            showSummaryCards = showSummary,
                            showSignatureBlock = showSig,
                            showRowNumbers = showRowNum,
                            zebraStriping = zebra,
                            sigLeftTitle = sigLeft,
                            sigRightTitle = sigRight,
                            activeFields = def.availableFields.map { it.key }.filter { it in activeFields }
                        )
                    )
                },
                modifier = Modifier.weight(1.4f).height(50.dp).testTag("save_report_template_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Cyan400)
            ) {
                Text("Simpan Desain", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun ReportCatalogRecommendationTab(
    businessMode: String,
    filter: String,
    onFilterChange: (String) -> Unit,
    selectedReportId: String,
    onPickReport: (String) -> Unit
) {
    val visible = remember(filter) {
        ReportCatalog.definitions.filter {
            filter == "ALL" || it.categoryTag == "ALL" || it.categoryTag == filter
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Surface(color = Navy900, shape = RoundedCornerShape(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Cyan400)
                Column {
                    Text("Rekomendasi Bisnis Mode: $businessMode", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    Text("Pilih kategori bisnis untuk melihat laporan standar industri yang paling penting.", color = Slate300, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("ALL" to "Semua (${ReportCatalog.definitions.size})", "RETAIL" to "Ritel", "FNB" to "F&B / Cafe", "HYBRID" to "Hybrid")) { (tag, lbl) ->
                FilterChip(selected = filter == tag, onClick = { onFilterChange(tag) }, label = { Text(lbl) })
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(visible, key = { it.id }) { def ->
                val isSelected = def.id == selectedReportId
                val tagColor = when (def.categoryTag) {
                    "RETAIL" -> Brand600
                    "FNB" -> Amber600
                    "HYBRID" -> Purple600
                    else -> Emerald600
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPickReport(def.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) Cyan500 else MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tagColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    when (def.categoryTag) {
                                        "RETAIL" -> "RETAIL"
                                        "FNB" -> "F&B"
                                        "HYBRID" -> "HYBRID"
                                        else -> "ALL BUSINESS"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagColor
                                )
                            }
                            Text(def.recommendedFormat.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(def.name, fontWeight = FontWeight.ExtraBold)
                        Text(def.recommendedReason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun parseHexColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Navy900)

private fun toTextAlign(align: String): TextAlign = when (align) {
    "right" -> TextAlign.End
    "center" -> TextAlign.Center
    else -> TextAlign.Start
}
