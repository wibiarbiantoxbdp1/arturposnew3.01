package com.example.util

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.StoreConfig
import com.example.data.Transaction
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

private val idLocale = Locale("id", "ID")

fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getIntegerInstance(idLocale)
    return if (amount < 0) "-Rp ${nf.format(-amount)}" else "Rp ${nf.format(amount)}"
}

fun formatRupiah(amount: Double): String = formatRupiah(amount.roundToLong())

fun formatDateTime(epochMs: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
    return fmt.format(Date(epochMs))
}

fun formatTime(epochMs: Long): String {
    val fmt = SimpleDateFormat("HH:mm", idLocale)
    return fmt.format(Date(epochMs))
}

fun formatDate(epochMs: Long): String {
    val fmt = SimpleDateFormat("dd/MM/yyyy", idLocale)
    return fmt.format(Date(epochMs))
}

fun minutesSince(epochMs: Long): Long = max(0L, (System.currentTimeMillis() - epochMs) / 60_000L)

@DrawableRes
fun productDrawableRes(key: String): Int? = when (key) {
    "aren_latte" -> R.drawable.img_aren_latte
    "matcha_latte" -> R.drawable.img_matcha_latte
    "croissant" -> R.drawable.img_croissant
    "nasi_goreng" -> R.drawable.img_nasi_goreng
    else -> null
}

fun buildThermalReceiptText(tx: Transaction, config: StoreConfig): String {
    val width = if (config.paperSize == "58mm") 32 else 40
    val dash = "-".repeat(width)
    val eq = "=".repeat(width)
    val lyt = config.printLayout

    fun center(s: String): String {
        if (s.length >= width) return s.take(width)
        val pad = (width - s.length) / 2
        return " ".repeat(pad) + s
    }

    fun pair(left: String, right: String): String {
        val gap = max(1, width - left.length - right.length)
        return left + " ".repeat(gap) + right
    }

    val sb = StringBuilder()
    if (lyt.showLogo) sb.appendLine(center("ARTUR POS"))
    sb.appendLine(center(config.storeName))
    if (lyt.showStoreAddress) {
        sb.appendLine(center(config.storeAddress))
        if (config.storePhone.isNotBlank()) sb.appendLine(center("Telp: ${config.storePhone}"))
    }
    if (config.receiptHeader.isNotBlank()) {
        sb.appendLine(dash)
        config.receiptHeader.lines().forEach { sb.appendLine(center(it)) }
    }
    sb.appendLine(dash)
    if (lyt.showQueueNumber) {
        sb.appendLine(center("ANTRIAN: ${tx.queueNumber}"))
    }
    if (lyt.showBillNumber) sb.appendLine(pair("No. Bill:", tx.billNumber))
    sb.appendLine(pair("Waktu:", formatDateTime(tx.createdAtMs)))
    if (lyt.showCashierName) sb.appendLine(pair("Kasir:", tx.cashierName))
    if (lyt.showCustomerMember) sb.appendLine(pair("Pelanggan:", tx.customerName))
    if (!tx.tableNumber.isNullOrBlank()) sb.appendLine(pair("Meja:", tx.tableNumber))
    sb.appendLine(dash)

    tx.items.forEach { item ->
        val effDisc = max(item.promoPercent, item.manualDiscountPercent)
        val lineTotal = (item.price * item.qty * (1.0 - effDisc / 100.0)).roundToLong()
        val label = if (lyt.showSkuCode) "[${item.sku}] ${item.name}" else item.name
        sb.appendLine(label)
        val qtyStr = "${item.qty} x ${formatRupiah(item.price)}" +
            if (effDisc > 0) " (-${effDisc.toInt()}%)" else ""
        sb.appendLine(pair(qtyStr, formatRupiah(lineTotal)))
        if (lyt.showItemNotes && item.note.isNotBlank()) {
            sb.appendLine("  * ${item.note}")
        }
    }

    sb.appendLine(dash)
    sb.appendLine(pair("Subtotal:", formatRupiah(tx.subtotal)))
    val totalDisc = tx.totalItemDiscount + tx.memberDiscount + tx.txDiscount + tx.pointsRedeemedDiscount
    if (totalDisc > 0) sb.appendLine(pair("Total Diskon:", "-${formatRupiah(totalDisc)}"))
    if (tx.serviceFee > 0) sb.appendLine(pair("Service:", formatRupiah(tx.serviceFee)))
    if (lyt.showTaxBreakdown && tx.taxFee > 0) sb.appendLine(pair("Pajak PB1/PPN:", formatRupiah(tx.taxFee)))
    sb.appendLine(eq)
    sb.appendLine(pair("GRAND TOTAL", formatRupiah(tx.grandTotal)))
    sb.appendLine(eq)

    if (lyt.showPaymentDetails) {
        tx.payments.forEach { p ->
            sb.appendLine(pair(p.methodName, formatRupiah(p.amount)))
        }
        sb.appendLine(pair("Kembalian:", formatRupiah(tx.change)))
    }

    if (config.receiptFooter.isNotBlank()) {
        sb.appendLine(dash)
        config.receiptFooter.lines().forEach { sb.appendLine(center(it)) }
    }

    if (lyt.showKitchenSlip) {
        sb.appendLine(dash)
        sb.appendLine(center("KITCHEN / BARISTA TICKET"))
        sb.appendLine(pair("Antrian: ${tx.queueNumber}", tx.billNumber))
        tx.items.forEach { it ->
            sb.appendLine("[ ] ${it.qty}x ${it.name}" + if (it.note.isNotBlank()) " (${it.note})" else "")
        }
    }

    return sb.toString()
}
