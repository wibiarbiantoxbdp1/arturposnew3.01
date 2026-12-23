package com.example.data

import com.example.util.formatDateTime
import com.example.util.formatRupiah
import java.util.Calendar
import kotlin.math.max

data class ReportFieldDef(
    val key: String,
    val label: String,
    val align: String = "left", // left, center, right
    val defaultOn: Boolean = true
)

data class ReportDefinition(
    val id: String,
    val name: String,
    val categoryTag: String, // ALL, RETAIL, FNB, HYBRID
    val recommendedFormat: String, // A4_PORTRAIT, A4_LANDSCAPE, THERMAL_80MM, THERMAL_58MM
    val recommendedReason: String,
    val availableFields: List<ReportFieldDef>,
    val defaultSubtitle: String = "Laporan Resmi Operasional & Keuangan Outlet"
)

data class ReportSummaryMetric(
    val label: String,
    val value: String
)

data class GeneratedReportData(
    val definition: ReportDefinition,
    val template: ReportTemplate,
    val periodLabel: String,
    val metrics: List<ReportSummaryMetric>,
    val headers: List<Pair<String, String>>, // label to align
    val rows: List<List<String>>
)

object ReportCatalog {

    val paperFormats = listOf(
        "A4_PORTRAIT" to "A4 Portrait PDF",
        "A4_LANDSCAPE" to "A4 Landscape PDF",
        "THERMAL_80MM" to "Thermal 80mm",
        "THERMAL_58MM" to "Thermal 58mm"
    )

    val accentColors = listOf(
        "#0B132B" to "Navy",
        "#003459" to "Brand",
        "#0284C7" to "Cyan",
        "#059669" to "Emerald",
        "#D97706" to "Amber",
        "#1E293B" to "Slate"
    )

    val definitions: List<ReportDefinition> = listOf(
        ReportDefinition(
            id = "sales_transactions",
            name = "Rincian Transaksi Penjualan (Sales Bill)",
            categoryTag = "ALL",
            recommendedFormat = "A4_LANDSCAPE",
            recommendedReason = "Banyak kolom detail (No. Bill, Waktu, Kasir, Pelanggan, Metode Bayar, Pajak & Total) paling rapi di A4 Landscape.",
            availableFields = listOf(
                ReportFieldDef("billNumber", "No. Bill", "left", true),
                ReportFieldDef("queueNumber", "Antrian", "center", true),
                ReportFieldDef("createdAt", "Tanggal & Jam", "left", true),
                ReportFieldDef("customerName", "Pelanggan", "left", true),
                ReportFieldDef("cashierName", "Kasir", "left", true),
                ReportFieldDef("paymentMethods", "Pembayaran", "left", true),
                ReportFieldDef("subtotal", "Subtotal", "right", false),
                ReportFieldDef("discountTotal", "Diskon", "right", true),
                ReportFieldDef("taxFee", "Pajak", "right", true),
                ReportFieldDef("grandTotal", "Grand Total", "right", true),
                ReportFieldDef("totalCogs", "HPP", "right", false),
                ReportFieldDef("grossProfit", "Laba Kotor", "right", false),
                ReportFieldDef("status", "Status", "center", true)
            )
        ),
        ReportDefinition(
            id = "item_sales",
            name = "Penjualan per Menu / Produk (Item Sales)",
            categoryTag = "ALL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Kolom ringkas (SKU, Menu, Divisi, Qty, Omzet, HPP, Margin) ideal untuk evaluasi menu di A4 Portrait atau Thermal 80mm.",
            availableFields = listOf(
                ReportFieldDef("sku", "SKU", "left", true),
                ReportFieldDef("name", "Menu / Produk", "left", true),
                ReportFieldDef("division", "Divisi", "center", true),
                ReportFieldDef("qtySold", "Qty", "right", true),
                ReportFieldDef("grossSales", "Omzet", "right", true),
                ReportFieldDef("totalCost", "HPP", "right", true),
                ReportFieldDef("margin", "Laba Kotor", "right", true),
                ReportFieldDef("marginPct", "Margin %", "right", true)
            )
        ),
        ReportDefinition(
            id = "pnl_statement",
            name = "Laba Rugi Standar PSAK (Profit & Loss)",
            categoryTag = "ALL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Format laporan keuangan resmi standar PSAK dengan blok tanda tangan owner & manager.",
            availableFields = listOf(
                ReportFieldDef("section", "Kelompok", "left", true),
                ReportFieldDef("accountCode", "COA", "left", true),
                ReportFieldDef("description", "Uraian Pos", "left", true),
                ReportFieldDef("amount", "Nominal (Rp)", "right", true),
                ReportFieldDef("pctOfSales", "% Omzet", "right", true)
            )
        ),
        ReportDefinition(
            id = "stock_valuation",
            name = "Valuasi Stok & Multi-Gudang",
            categoryTag = "RETAIL",
            recommendedFormat = "A4_LANDSCAPE",
            recommendedReason = "Sangat penting bagi bisnis Ritel untuk memantau modal tertahan, perbandingan stok toko vs gudang & potensi nilai jual.",
            availableFields = listOf(
                ReportFieldDef("sku", "SKU", "left", true),
                ReportFieldDef("name", "Produk", "left", true),
                ReportFieldDef("whMain", "Toko Utama", "right", true),
                ReportFieldDef("whBack", "Gudang", "right", true),
                ReportFieldDef("totalStock", "Total Stok", "right", true),
                ReportFieldDef("cost", "HPP/Unit", "right", true),
                ReportFieldDef("assetValue", "Nilai Aset", "right", true),
                ReportFieldDef("retailValue", "Potensi Jual", "right", true)
            )
        ),
        ReportDefinition(
            id = "cashier_shift",
            name = "Rekap Shift & Selisih Kasir (Z-Report)",
            categoryTag = "ALL",
            recommendedFormat = "THERMAL_80MM",
            recommendedReason = "Rekap tutup laci harian yang biasanya dicetak cepat di printer Thermal 80mm saat serah terima shift.",
            availableFields = listOf(
                ReportFieldDef("shiftNumber", "Shift", "center", true),
                ReportFieldDef("cashierName", "Kasir", "left", true),
                ReportFieldDef("openedAt", "Jam Buka", "left", true),
                ReportFieldDef("closedAt", "Jam Tutup", "left", true),
                ReportFieldDef("openingCash", "Modal Awal", "right", true),
                ReportFieldDef("expectedCash", "Ekspektasi", "right", true),
                ReportFieldDef("actualCash", "Aktual", "right", true),
                ReportFieldDef("difference", "Selisih", "right", true)
            )
        ),
        ReportDefinition(
            id = "hybrid_division",
            name = "Performa Divisi Hybrid (Ritel vs F&B)",
            categoryTag = "HYBRID",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Wajib untuk bisnis Hybrid (Minimarket + Coffee Corner) guna membandingkan omzet, HPP & margin tiap divisi.",
            availableFields = listOf(
                ReportFieldDef("division", "Divisi", "left", true),
                ReportFieldDef("qtySold", "Item Terjual", "right", true),
                ReportFieldDef("revenue", "Omzet", "right", true),
                ReportFieldDef("cogs", "HPP", "right", true),
                ReportFieldDef("grossProfit", "Laba Kotor", "right", true),
                ReportFieldDef("marginPct", "Margin %", "right", true),
                ReportFieldDef("sharePct", "Kontribusi %", "right", true)
            )
        ),
        ReportDefinition(
            id = "payment_peak",
            name = "Metode Pembayaran & Jam Ramai (Peak Hour)",
            categoryTag = "ALL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Membantu penjadwalan kasir/barista di jam sibuk serta rekonsiliasi omzet Tunai vs QRIS vs EDC.",
            availableFields = listOf(
                ReportFieldDef("dimension", "Kategori", "left", true),
                ReportFieldDef("label", "Metode / Jam", "left", true),
                ReportFieldDef("txCount", "Jml Trx", "right", true),
                ReportFieldDef("amount", "Nominal", "right", true),
                ReportFieldDef("sharePct", "Porsi %", "right", true)
            )
        ),
        ReportDefinition(
            id = "food_cost_bom",
            name = "Food Cost & Analisa Resep BOM (F&B)",
            categoryTag = "FNB",
            recommendedFormat = "A4_LANDSCAPE",
            recommendedReason = "Rekomendasi utama Resto/Cafe untuk menjaga rasio Food Cost % (ideal 25%-35%) dan stok bahan kritis.",
            availableFields = listOf(
                ReportFieldDef("sku", "SKU", "left", true),
                ReportFieldDef("name", "Menu F&B", "left", true),
                ReportFieldDef("price", "Harga Jual", "right", true),
                ReportFieldDef("bomCost", "HPP Resep", "right", true),
                ReportFieldDef("foodCostPct", "Food Cost %", "right", true),
                ReportFieldDef("ingredientCount", "Jml Bahan", "center", true),
                ReportFieldDef("status", "Status Margin", "center", true)
            )
        ),
        ReportDefinition(
            id = "waste_report",
            name = "Food Waste, Spoilage & Expired (5205)",
            categoryTag = "FNB",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Memantau kebocoran bahan basi, void dapur & barang kadaluarsa yang masuk beban 5205.",
            availableFields = listOf(
                ReportFieldDef("ref", "Ref", "left", true),
                ReportFieldDef("date", "Tanggal", "left", true),
                ReportFieldDef("itemName", "Item", "left", true),
                ReportFieldDef("division", "Divisi", "center", true),
                ReportFieldDef("qty", "Qty", "right", true),
                ReportFieldDef("totalCost", "Nilai Rugi", "right", true),
                ReportFieldDef("reason", "Alasan", "left", true)
            )
        ),
        ReportDefinition(
            id = "void_audit",
            name = "Audit Void, Retur & Diskon Khusus",
            categoryTag = "ALL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Mencegah kecurangan kasir dengan mencatat semua pembatalan bill, alasan void, dan potongan diskon besar.",
            availableFields = listOf(
                ReportFieldDef("billNumber", "No. Bill", "left", true),
                ReportFieldDef("date", "Tanggal", "left", true),
                ReportFieldDef("cashierName", "Kasir", "left", true),
                ReportFieldDef("type", "Jenis", "center", true),
                ReportFieldDef("amount", "Nominal", "right", true),
                ReportFieldDef("note", "Alasan / Keterangan", "left", true)
            )
        ),
        ReportDefinition(
            id = "slow_moving",
            name = "Best Seller vs Slow Moving / Dead Stock",
            categoryTag = "RETAIL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Rekomendasi Ritel untuk mengetahui barang mana yang harus di-restock dan mana yang perlu diskon cuci gudang.",
            availableFields = listOf(
                ReportFieldDef("sku", "SKU", "left", true),
                ReportFieldDef("name", "Produk", "left", true),
                ReportFieldDef("stock", "Sisa Stok", "right", true),
                ReportFieldDef("qtySold", "Terjual", "right", true),
                ReportFieldDef("stockValue", "Modal Tertahan", "right", true),
                ReportFieldDef("status", "Kategori", "center", true)
            )
        ),
        ReportDefinition(
            id = "member_loyalty",
            name = "CRM Member Loyalty & Top Spenders",
            categoryTag = "ALL",
            recommendedFormat = "A4_PORTRAIT",
            recommendedReason = "Menilai efektivitas program membership, total poin beredar, dan daftar pelanggan VIP.",
            availableFields = listOf(
                ReportFieldDef("code", "Kode", "left", true),
                ReportFieldDef("name", "Nama Member", "left", true),
                ReportFieldDef("tier", "Tier", "center", true),
                ReportFieldDef("visits", "Kunjungan", "right", true),
                ReportFieldDef("points", "Poin", "right", true),
                ReportFieldDef("totalSpend", "Total Belanja", "right", true)
            )
        ),
        ReportDefinition(
            id = "journal_summary",
            name = "Rekap Jurnal & Buku Besar (Akuntansi)",
            categoryTag = "ALL",
            recommendedFormat = "A4_LANDSCAPE",
            recommendedReason = "Audit keseimbangan Debit & Kredit seluruh akun COA standar PSAK.",
            availableFields = listOf(
                ReportFieldDef("code", "Kode COA", "left", true),
                ReportFieldDef("name", "Nama Akun", "left", true),
                ReportFieldDef("category", "Kelompok", "center", true),
                ReportFieldDef("debit", "Total Debit", "right", true),
                ReportFieldDef("credit", "Total Kredit", "right", true),
                ReportFieldDef("balance", "Saldo Akhir", "right", true)
            )
        )
    )

    fun defaultTemplate(def: ReportDefinition): ReportTemplate = ReportTemplate(
        reportId = def.id,
        customTitle = def.name.uppercase(),
        subtitle = def.defaultSubtitle,
        paperFormat = def.recommendedFormat,
        activeFields = def.availableFields.filter { it.defaultOn }.map { it.key }
    )

    fun resolveTemplate(state: ArturPosState, reportId: String): ReportTemplate {
        val def = definitions.firstOrNull { it.id == reportId } ?: definitions.first()
        return state.reportTemplates[reportId] ?: defaultTemplate(def)
    }

    fun generate(
        state: ArturPosState,
        reportId: String,
        periodDays: Int // 0 = All, 1 = Today, 7 = 7 Days, 30 = 30 Days
    ): GeneratedReportData {
        val def = definitions.firstOrNull { it.id == reportId } ?: definitions.first()
        val tpl = resolveTemplate(state, def.id)
        val activeFieldKeys = if (tpl.activeFields.isEmpty()) def.availableFields.filter { it.defaultOn }.map { it.key } else tpl.activeFields
        val fields = def.availableFields.filter { it.key in activeFieldKeys }

        val periodLabel = when (periodDays) {
            1 -> "Hari Ini"
            7 -> "7 Hari Terakhir"
            30 -> "30 Hari Terakhir"
            else -> "Semua Periode"
        }

        val cutoffMs = when (periodDays) {
            1 -> Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            7, 30 -> System.currentTimeMillis() - periodDays.toLong() * 86_400_000L
            else -> 0L
        }

        val txs = state.transactions.filter { it.createdAtMs >= cutoffMs }
        val completedTxs = txs.filter { it.status == "COMPLETED" }
        val wasteFiltered = state.wasteLogs.filter { it.createdAtMs >= cutoffMs }

        val headers = fields.map { f -> (tpl.customFieldLabels[f.key]?.ifBlank { null } ?: f.label) to f.align }
        val metrics = mutableListOf<ReportSummaryMetric>()
        val rows = mutableListOf<List<String>>()

        when (def.id) {
            "sales_transactions" -> {
                val gross = completedTxs.sumOf { it.grandTotal }
                val tax = completedTxs.sumOf { it.taxFee }
                val disc = completedTxs.sumOf { it.totalItemDiscount + it.memberDiscount + it.txDiscount + it.pointsRedeemedDiscount }
                metrics += ReportSummaryMetric("Total Bill", "${completedTxs.size} trx")
                metrics += ReportSummaryMetric("Grand Total", formatRupiah(gross))
                metrics += ReportSummaryMetric("Total Diskon", formatRupiah(disc))
                metrics += ReportSummaryMetric("Total Pajak", formatRupiah(tax))
                txs.forEach { tx ->
                    val d = tx.totalItemDiscount + tx.memberDiscount + tx.txDiscount + tx.pointsRedeemedDiscount
                    val prof = (tx.grandTotal - tx.taxFee - tx.serviceFee) - tx.totalCogs
                    rows += fields.map { f ->
                        when (f.key) {
                            "billNumber" -> tx.billNumber
                            "queueNumber" -> tx.queueNumber
                            "createdAt" -> formatDateTime(tx.createdAtMs)
                            "customerName" -> tx.customerName
                            "cashierName" -> tx.cashierName
                            "paymentMethods" -> tx.payments.joinToString { it.methodName }.ifBlank { "-" }
                            "subtotal" -> formatRupiah(tx.subtotal)
                            "discountTotal" -> formatRupiah(d)
                            "taxFee" -> formatRupiah(tx.taxFee)
                            "grandTotal" -> formatRupiah(tx.grandTotal)
                            "totalCogs" -> formatRupiah(tx.totalCogs)
                            "grossProfit" -> formatRupiah(prof)
                            "status" -> tx.status
                            else -> "-"
                        }
                    }
                }
            }
            "item_sales" -> {
                val grouped = completedTxs.flatMap { it.items }.groupBy { it.productId }
                val totalQty = grouped.values.flatten().sumOf { it.qty }
                val totalOmzet = grouped.values.flatten().sumOf { it.price * it.qty }
                val totalMargin = grouped.values.flatten().sumOf { (it.price - it.cost) * it.qty }
                metrics += ReportSummaryMetric("SKU Terjual", "${grouped.size}")
                metrics += ReportSummaryMetric("Total Qty", "$totalQty")
                metrics += ReportSummaryMetric("Omzet Item", formatRupiah(totalOmzet))
                metrics += ReportSummaryMetric("Laba Kotor", formatRupiah(totalMargin))
                grouped.values.sortedByDescending { list -> list.sumOf { it.price * it.qty } }.forEach { list ->
                    val first = list.first()
                    val qty = list.sumOf { it.qty }
                    val rev = list.sumOf { it.price * it.qty }
                    val cost = list.sumOf { it.cost * it.qty }
                    val profit = rev - cost
                    val pct = if (rev > 0) "${(profit * 100 / rev)}%" else "0%"
                    rows += fields.map { f ->
                        when (f.key) {
                            "sku" -> first.sku
                            "name" -> first.name
                            "division" -> first.division
                            "qtySold" -> "$qty"
                            "grossSales" -> formatRupiah(rev)
                            "totalCost" -> formatRupiah(cost)
                            "margin" -> formatRupiah(profit)
                            "marginPct" -> pct
                            else -> "-"
                        }
                    }
                }
            }
            "pnl_statement" -> {
                val grossSales = completedTxs.sumOf { it.subtotal }
                val totalDisc = completedTxs.sumOf { it.totalItemDiscount + it.memberDiscount + it.txDiscount + it.pointsRedeemedDiscount }
                val netSales = completedTxs.sumOf { it.grandTotal - it.taxFee - it.serviceFee }
                val totalCogs = completedTxs.sumOf { it.totalCogs }
                val wasteCost = wasteFiltered.sumOf { it.totalCost }
                val pettyOut = state.pettyCashLogs.filter { it.type == "OUT" && it.createdAtMs >= cutoffMs }.sumOf { it.amount }
                val grossProfit = netSales - totalCogs
                val netProfit = grossProfit - wasteCost - pettyOut
                fun pct(v: Long) = if (netSales > 0) "${(v * 100 / netSales)}%" else "0%"
                metrics += ReportSummaryMetric("Net Sales", formatRupiah(netSales))
                metrics += ReportSummaryMetric("Laba Kotor", formatRupiah(grossProfit))
                metrics += ReportSummaryMetric("Biaya Ops+Waste", formatRupiah(wasteCost + pettyOut))
                metrics += ReportSummaryMetric("Laba Bersih", formatRupiah(netProfit))

                val lines = listOf(
                    listOf("Pendapatan", "4-4100", "Penjualan Kotor (Gross Sales)", formatRupiah(grossSales), pct(grossSales)),
                    listOf("Pengurang", "4-4200", "Diskon, Promo & Poin", "-${formatRupiah(totalDisc)}", pct(totalDisc)),
                    listOf("Pendapatan", "-", "PENJUALAN BERSIH (NET SALES)", formatRupiah(netSales), "100%"),
                    listOf("HPP", "5-5100", "Harga Pokok Penjualan (COGS)", "-${formatRupiah(totalCogs)}", pct(totalCogs)),
                    listOf("Laba", "-", "LABA KOTOR (GROSS PROFIT)", formatRupiah(grossProfit), pct(grossProfit)),
                    listOf("Beban", "5205", "Food Waste, Spoilage & Expired", "-${formatRupiah(wasteCost)}", pct(wasteCost)),
                    listOf("Beban", "6-6400", "Beban Operasional / Petty Cash", "-${formatRupiah(pettyOut)}", pct(pettyOut)),
                    listOf("Laba", "-", "LABA BERSIH USAHA", formatRupiah(netProfit), pct(netProfit))
                )
                val keyOrder = listOf("section", "accountCode", "description", "amount", "pctOfSales")
                lines.forEach { raw ->
                    rows += fields.map { f -> raw.getOrElse(keyOrder.indexOf(f.key)) { "-" } }
                }
            }
            "stock_valuation" -> {
                val totalAsset = state.products.sumOf { it.stock * it.cost }
                val totalRetail = state.products.sumOf { it.stock * it.price }
                metrics += ReportSummaryMetric("Total SKU", "${state.products.size}")
                metrics += ReportSummaryMetric("Nilai Aset (HPP)", formatRupiah(totalAsset))
                metrics += ReportSummaryMetric("Potensi Jual", formatRupiah(totalRetail))
                metrics += ReportSummaryMetric("Stok Menipis", "${state.products.count { it.stock <= it.minStock }} SKU")
                state.products.forEach { p ->
                    val wh = state.warehouseStocks[p.id] ?: emptyMap()
                    rows += fields.map { f ->
                        when (f.key) {
                            "sku" -> p.sku
                            "name" -> p.name
                            "whMain" -> "${wh["wh-main"] ?: p.stock}"
                            "whBack" -> "${wh["wh-back"] ?: 0}"
                            "totalStock" -> "${p.stock}"
                            "cost" -> formatRupiah(p.cost)
                            "assetValue" -> formatRupiah(p.stock * p.cost)
                            "retailValue" -> formatRupiah(p.stock * p.price)
                            else -> "-"
                        }
                    }
                }
            }
            "cashier_shift" -> {
                val shifts = state.shifts.filter { it.openedAtMs >= cutoffMs }
                val totalVar = shifts.filter { it.status == "CLOSED" }.sumOf { it.difference }
                metrics += ReportSummaryMetric("Total Shift", "${shifts.size}")
                metrics += ReportSummaryMetric("Shift Aktif", "${shifts.count { it.status == "OPEN" }}")
                metrics += ReportSummaryMetric("Total Selisih", formatRupiah(totalVar))
                shifts.forEach { s ->
                    rows += fields.map { f ->
                        when (f.key) {
                            "shiftNumber" -> "#${s.shiftNumber}"
                            "cashierName" -> s.cashierName
                            "openedAt" -> formatDateTime(s.openedAtMs)
                            "closedAt" -> s.closedAtMs?.let { formatDateTime(it) } ?: "AKTIF"
                            "openingCash" -> formatRupiah(s.openingCash)
                            "expectedCash" -> formatRupiah(s.expectedCash)
                            "actualCash" -> s.actualCash?.let { formatRupiah(it) } ?: "-"
                            "difference" -> if (s.status == "CLOSED") formatRupiah(s.difference) else "-"
                            else -> "-"
                        }
                    }
                }
            }
            "hybrid_division" -> {
                val items = completedTxs.flatMap { it.items }
                val totalRev = max(1L, items.sumOf { it.price * it.qty })
                val fnbRev = items.filter { it.division == "FNB" }.sumOf { it.price * it.qty }
                val retRev = items.filter { it.division != "FNB" }.sumOf { it.price * it.qty }
                metrics += ReportSummaryMetric("Omzet F&B", formatRupiah(fnbRev))
                metrics += ReportSummaryMetric("Omzet Ritel", formatRupiah(retRev))
                metrics += ReportSummaryMetric("Porsi F&B", "${fnbRev * 100 / totalRev}%")
                metrics += ReportSummaryMetric("Porsi Ritel", "${retRev * 100 / totalRev}%")
                listOf("FNB" to "F&B / Cafe Corner", "RETAIL" to "Ritel / Minimarket").forEach { (key, title) ->
                    val list = items.filter { if (key == "FNB") it.division == "FNB" else it.division != "FNB" }
                    val rev = list.sumOf { it.price * it.qty }
                    val cogs = list.sumOf { it.cost * it.qty }
                    val profit = rev - cogs
                    val qty = list.sumOf { it.qty }
                    val marginPct = if (rev > 0) "${profit * 100 / rev}%" else "0%"
                    val sharePct = "${rev * 100 / totalRev}%"
                    rows += fields.map { f ->
                        when (f.key) {
                            "division" -> title
                            "qtySold" -> "$qty"
                            "revenue" -> formatRupiah(rev)
                            "cogs" -> formatRupiah(cogs)
                            "grossProfit" -> formatRupiah(profit)
                            "marginPct" -> marginPct
                            "sharePct" -> sharePct
                            else -> "-"
                        }
                    }
                }
            }
            "payment_peak" -> {
                val payMap = completedTxs.flatMap { it.payments }.groupBy { it.methodName }
                val totalPay = max(1L, payMap.values.flatten().sumOf { it.amount })
                metrics += ReportSummaryMetric("Total Pembayaran", formatRupiah(payMap.values.flatten().sumOf { it.amount }))
                metrics += ReportSummaryMetric("Metode Aktif", "${payMap.size}")
                payMap.forEach { (method, list) ->
                    val amt = list.sumOf { it.amount }
                    rows += fields.map { f ->
                        when (f.key) {
                            "dimension" -> "Pembayaran"
                            "label" -> method
                            "txCount" -> "${list.size}"
                            "amount" -> formatRupiah(amt)
                            "sharePct" -> "${amt * 100 / totalPay}%"
                            else -> "-"
                        }
                    }
                }
                val hourMap = completedTxs.groupBy {
                    Calendar.getInstance().apply { timeInMillis = it.createdAtMs }.get(Calendar.HOUR_OF_DAY)
                }
                hourMap.toSortedMap().forEach { (hour, list) ->
                    val amt = list.sumOf { it.grandTotal }
                    rows += fields.map { f ->
                        when (f.key) {
                            "dimension" -> "Jam Ramai"
                            "label" -> "${hour.toString().padStart(2, '0')}:00 - ${hour.toString().padStart(2, '0')}:59"
                            "txCount" -> "${list.size}"
                            "amount" -> formatRupiah(amt)
                            "sharePct" -> "${amt * 100 / max(1L, completedTxs.sumOf { it.grandTotal })}%"
                            else -> "-"
                        }
                    }
                }
            }
            "food_cost_bom" -> {
                val fnbProducts = state.products.filter { it.division == "FNB" }
                val avgFc = if (fnbProducts.isNotEmpty()) {
                    fnbProducts.map { if (it.price > 0) (it.cost * 100 / it.price) else 0L }.average().toInt()
                } else 0
                metrics += ReportSummaryMetric("Menu F&B", "${fnbProducts.size}")
                metrics += ReportSummaryMetric("Resep BOM", "${state.recipes.size}")
                metrics += ReportSummaryMetric("Avg Food Cost", "$avgFc%")
                metrics += ReportSummaryMetric("Bahan Kritis", "${state.rawMaterials.count { it.stock <= it.minStock }}")
                fnbProducts.forEach { p ->
                    val rcp = state.recipes.firstOrNull { it.productId == p.id }
                    val bomCost = if (rcp != null) {
                        rcp.ingredients.sumOf { ing ->
                            val rm = state.rawMaterials.firstOrNull { it.id == ing.rawMaterialId }
                            (rm?.costPerUnit ?: 0.0) * ing.qty
                        }.toLong()
                    } else p.cost
                    val fcPct = if (p.price > 0) (bomCost * 100 / p.price) else 0L
                    val status = when {
                        fcPct <= 35 -> "IDEAL"
                        fcPct <= 45 -> "WASPADA"
                        else -> "TINGGI"
                    }
                    rows += fields.map { f ->
                        when (f.key) {
                            "sku" -> p.sku
                            "name" -> p.name
                            "price" -> formatRupiah(p.price)
                            "bomCost" -> formatRupiah(bomCost)
                            "foodCostPct" -> "$fcPct%"
                            "ingredientCount" -> "${rcp?.ingredients?.size ?: 0}"
                            "status" -> status
                            else -> "-"
                        }
                    }
                }
            }
            "waste_report" -> {
                val totalLoss = wasteFiltered.sumOf { it.totalCost }
                val totalQty = wasteFiltered.sumOf { it.qty }
                metrics += ReportSummaryMetric("Total Kejadian", "${wasteFiltered.size}")
                metrics += ReportSummaryMetric("Qty Terbuang", "$totalQty")
                metrics += ReportSummaryMetric("Total Kerugian", formatRupiah(totalLoss))
                wasteFiltered.forEach { w ->
                    rows += fields.map { f ->
                        when (f.key) {
                            "ref" -> w.ref
                            "date" -> formatDateTime(w.createdAtMs)
                            "itemName" -> w.itemName
                            "division" -> w.division
                            "qty" -> "${w.qty}"
                            "totalCost" -> formatRupiah(w.totalCost)
                            "reason" -> w.reason
                            else -> "-"
                        }
                    }
                }
            }
            "void_audit" -> {
                val voids = txs.filter { it.status == "VOIDED" }
                val discTxs = completedTxs.filter {
                    (it.totalItemDiscount + it.memberDiscount + it.txDiscount + it.pointsRedeemedDiscount) > 0
                }
                metrics += ReportSummaryMetric("Total Void", "${voids.size} bill")
                metrics += ReportSummaryMetric("Nilai Void", formatRupiah(voids.sumOf { it.grandTotal }))
                metrics += ReportSummaryMetric("Bill Diskon", "${discTxs.size}")
                voids.forEach { tx ->
                    rows += fields.map { f ->
                        when (f.key) {
                            "billNumber" -> tx.billNumber
                            "date" -> formatDateTime(tx.createdAtMs)
                            "cashierName" -> tx.cashierName
                            "type" -> "VOID"
                            "amount" -> formatRupiah(tx.grandTotal)
                            "note" -> tx.voidReason.ifBlank { "Pembatalan Kasir" }
                            else -> "-"
                        }
                    }
                }
                discTxs.forEach { tx ->
                    val d = tx.totalItemDiscount + tx.memberDiscount + tx.txDiscount + tx.pointsRedeemedDiscount
                    rows += fields.map { f ->
                        when (f.key) {
                            "billNumber" -> tx.billNumber
                            "date" -> formatDateTime(tx.createdAtMs)
                            "cashierName" -> tx.cashierName
                            "type" -> "DISKON"
                            "amount" -> formatRupiah(d)
                            "note" -> tx.customerName
                            else -> "-"
                        }
                    }
                }
            }
            "slow_moving" -> {
                val soldMap = completedTxs.flatMap { it.items }.groupBy { it.productId }
                    .mapValues { (_, list) -> list.sumOf { it.qty } }
                val deadCount = state.products.count { (soldMap[it.id] ?: 0) == 0 }
                metrics += ReportSummaryMetric("Total SKU", "${state.products.size}")
                metrics += ReportSummaryMetric("Belum Terjual", "$deadCount SKU")
                metrics += ReportSummaryMetric("Modal Tertahan", formatRupiah(state.products.filter { (soldMap[it.id] ?: 0) == 0 }.sumOf { it.stock * it.cost }))
                state.products.sortedBy { soldMap[it.id] ?: 0 }.forEach { p ->
                    val sold = soldMap[p.id] ?: 0
                    val cat = when {
                        sold == 0 -> "DEAD STOCK"
                        sold < 3 -> "SLOW"
                        else -> "FAST / LARIS"
                    }
                    rows += fields.map { f ->
                        when (f.key) {
                            "sku" -> p.sku
                            "name" -> p.name
                            "stock" -> "${p.stock}"
                            "qtySold" -> "$sold"
                            "stockValue" -> formatRupiah(p.stock * p.cost)
                            "status" -> cat
                            else -> "-"
                        }
                    }
                }
            }
            "member_loyalty" -> {
                val totalPts = state.members.sumOf { it.points }
                val totalSpend = state.members.sumOf { it.totalSpend }
                metrics += ReportSummaryMetric("Total Member", "${state.members.size}")
                metrics += ReportSummaryMetric("Poin Beredar", "$totalPts pts")
                metrics += ReportSummaryMetric("Total Belanja", formatRupiah(totalSpend))
                state.members.sortedByDescending { it.totalSpend }.forEach { m ->
                    val tier = state.memberTiers.firstOrNull { it.id == m.tierId }?.name ?: "Member"
                    rows += fields.map { f ->
                        when (f.key) {
                            "code" -> m.code
                            "name" -> m.name
                            "tier" -> tier
                            "visits" -> "${m.visitCount}"
                            "points" -> "${m.points}"
                            "totalSpend" -> formatRupiah(m.totalSpend)
                            else -> "-"
                        }
                    }
                }
            }
            "journal_summary" -> {
                val lines = state.journalEntries.filter { it.createdAtMs >= cutoffMs }.flatMap { it.entries }
                val totalD = lines.sumOf { it.debit }
                val totalK = lines.sumOf { it.credit }
                metrics += ReportSummaryMetric("Total Debit", formatRupiah(totalD))
                metrics += ReportSummaryMetric("Total Kredit", formatRupiah(totalK))
                metrics += ReportSummaryMetric("Balance", if (totalD == totalK) "SEIMBANG" else "SELISIH")
                state.coaAccounts.forEach { acc ->
                    val d = lines.filter { it.accountCode == acc.code }.sumOf { it.debit }
                    val k = lines.filter { it.accountCode == acc.code }.sumOf { it.credit }
                    if (d > 0 || k > 0 || state.journalEntries.isEmpty()) {
                        val bal = if (acc.normalBalance == "Debit") d - k else k - d
                        rows += fields.map { f ->
                            when (f.key) {
                                "code" -> acc.code
                                "name" -> acc.name
                                "category" -> acc.category
                                "debit" -> formatRupiah(d)
                                "credit" -> formatRupiah(k)
                                "balance" -> formatRupiah(bal)
                                else -> "-"
                            }
                        }
                    }
                }
            }
        }

        return GeneratedReportData(
            definition = def,
            template = tpl,
            periodLabel = periodLabel,
            metrics = metrics,
            headers = headers,
            rows = rows
        )
    }

    fun buildPrintableHtml(data: GeneratedReportData, config: StoreConfig): String {
        val tpl = data.template
        val isThermal = tpl.paperFormat.startsWith("THERMAL")
        val isLandscape = tpl.paperFormat == "A4_LANDSCAPE"
        val pageWidth = when (tpl.paperFormat) {
            "THERMAL_58MM" -> "58mm"
            "THERMAL_80MM" -> "80mm"
            else -> "100%"
        }
        val fontSize = if (tpl.paperFormat == "THERMAL_58MM") "10px" else if (isThermal) "11px" else "12px"
        val safeAccent = tpl.accentColorHex.ifBlank { "#0B132B" }

        fun esc(s: String) = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        val metricsHtml = if (tpl.showSummaryCards && data.metrics.isNotEmpty()) {
            """<div class="metrics">${data.metrics.joinToString("") { """<div class="mcard"><div class="ml">${esc(it.label)}</div><div class="mv">${esc(it.value)}</div></div>""" }}</div>"""
        } else ""

        val thNum = if (tpl.showRowNumbers && !isThermal) """<th style="text-align:center;">No</th>""" else ""
        val thCols = data.headers.joinToString("") { (label, align) -> """<th style="text-align:$align;">${esc(label)}</th>""" }
        val bodyRows = if (data.rows.isEmpty()) {
            """<tr><td colspan="${data.headers.size + (if (tpl.showRowNumbers && !isThermal) 1 else 0)}" style="text-align:center;padding:16px;color:#64748b;">Tidak ada data pada periode ${esc(data.periodLabel)}.</td></tr>"""
        } else {
            data.rows.mapIndexed { idx, row ->
                val zebra = if (tpl.zebraStriping && idx % 2 == 1) "background:#f8fafc;" else ""
                val tdNum = if (tpl.showRowNumbers && !isThermal) """<td style="text-align:center;">${idx + 1}</td>""" else ""
                val tds = row.mapIndexed { ci, cell ->
                    val align = data.headers.getOrNull(ci)?.second ?: "left"
                    """<td style="text-align:$align;">${esc(cell)}</td>"""
                }.joinToString("")
                """<tr style="$zebra">$tdNum$tds</tr>"""
            }.joinToString("")
        }

        val sigHtml = if (tpl.showSignatureBlock && !isThermal) {
            """<div class="sigs">
                <div class="sig"><div class="st">${esc(tpl.sigLeftTitle)}</div><div class="line"></div></div>
                <div class="sig"><div class="st">${esc(tpl.sigRightTitle)}</div><div class="line"></div></div>
               </div>"""
        } else ""

        return """<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8" />
<style>
  @page { size: ${if (isLandscape) "A4 landscape" else if (isThermal) "$pageWidth auto" else "A4 portrait"}; margin: ${if (isThermal) "3mm" else "12mm"}; }
  body { font-family: ${if (isThermal) "monospace" else "sans-serif"}; font-size: $fontSize; color: #0f172a; margin: 0; padding: ${if (isThermal) "4px" else "8px"}; width: $pageWidth; box-sizing: border-box; }
  .header { border-bottom: 3px solid $safeAccent; padding-bottom: 10px; margin-bottom: 12px; display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
  .brand { font-weight: 900; font-size: ${if (isThermal) "14px" else "18px"}; color: $safeAccent; }
  .title { font-weight: 900; font-size: ${if (isThermal) "12px" else "16px"}; color: #0f172a; margin-top: 2px; }
  .muted { color: #64748b; font-size: ${if (isThermal) "9px" else "11px"}; }
  .note { background: #f1f5f9; padding: 6px 10px; border-left: 3px solid $safeAccent; margin-bottom: 10px; font-size: 10px; }
  .metrics { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
  .mcard { flex: 1; min-width: ${if (isThermal) "44%" else "110px"}; border: 1px solid #cbd5e1; border-radius: 6px; padding: 7px 9px; }
  .ml { font-size: 9px; color: #64748b; text-transform: uppercase; font-weight: 700; }
  .mv { font-size: ${if (isThermal) "11px" else "13px"}; font-weight: 900; color: $safeAccent; margin-top: 2px; }
  table { width: 100%; border-collapse: collapse; margin-top: 4px; }
  th { background: $safeAccent; color: #ffffff; padding: 6px 5px; font-size: ${if (isThermal) "9px" else "10px"}; font-weight: 700; }
  td { border-bottom: 1px solid #e2e8f0; padding: 5px; font-size: ${if (isThermal) "9px" else "10px"}; }
  .footer { margin-top: 12px; padding-top: 6px; border-top: 1px dashed #94a3b8; font-size: 9px; color: #64748b; }
  .sigs { display: flex; justify-content: space-between; margin-top: 32px; gap: 40px; }
  .sig { flex: 1; text-align: center; }
  .st { font-size: 10px; font-weight: 700; color: #334155; }
  .line { border-bottom: 1px solid #0f172a; height: 48px; margin: 0 18px; }
</style>
</head>
<body>
  <div class="header">
    <div>
      ${if (tpl.showStoreLogo) """<div class="brand">${esc(config.storeName)}</div>""" else ""}
      ${if (tpl.showStoreContact) """<div class="muted">${esc(config.storeAddress)} • ${esc(config.storePhone)}</div>""" else ""}
      <div class="title">${esc(tpl.customTitle)}</div>
      <div class="muted">${esc(tpl.subtitle)}</div>
    </div>
    <div style="text-align:right;">
      <div class="muted"><strong>Periode:</strong> ${esc(data.periodLabel)}</div>
      <div class="muted"><strong>Dicetak:</strong> ${esc(formatDateTime(System.currentTimeMillis()))}</div>
      <div class="muted"><strong>Format:</strong> ${esc(tpl.paperFormat.replace("_", " "))}</div>
    </div>
  </div>
  ${if (tpl.headerNote.isNotBlank()) """<div class="note">${esc(tpl.headerNote)}</div>""" else ""}
  $metricsHtml
  <table>
    <thead><tr>$thNum$thCols</tr></thead>
    <tbody>$bodyRows</tbody>
  </table>
  ${if (tpl.footerNote.isNotBlank()) """<div class="footer">${esc(tpl.footerNote)}</div>""" else ""}
  $sigHtml
</body>
</html>"""
    }

    fun buildPlainTextReport(data: GeneratedReportData, config: StoreConfig): String {
        val sb = StringBuilder()
        val width = if (data.template.paperFormat == "THERMAL_58MM") 32 else 40
        val line = "-".repeat(width)
        if (data.template.showStoreLogo) sb.appendLine(config.storeName)
        sb.appendLine(data.template.customTitle)
        sb.appendLine("Periode: ${data.periodLabel}")
        sb.appendLine(line)
        data.metrics.forEach { sb.appendLine("${it.label}: ${it.value}") }
        sb.appendLine(line)
        data.rows.take(40).forEach { r ->
            sb.appendLine(r.joinToString(" | "))
        }
        sb.appendLine(line)
        if (data.template.footerNote.isNotBlank()) sb.appendLine(data.template.footerNote)
        return sb.toString()
    }
}
