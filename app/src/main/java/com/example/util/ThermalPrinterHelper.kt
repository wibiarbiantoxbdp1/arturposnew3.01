package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.ContextCompat
import com.example.data.StoreConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

data class PairedPrinterDevice(
    val name: String,
    val address: String
)

data class PrintResult(
    val success: Boolean,
    val message: String
)

object ThermalPrinterHelper {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): List<PairedPrinterDevice> {
        if (!hasBluetoothPermission(context)) return emptyList()
        return runCatching {
            val mgr = context.getSystemService(BluetoothManager::class.java)
            val adapter = mgr?.adapter ?: return emptyList()
            if (!adapter.isEnabled) return emptyList()
            adapter.bondedDevices.orEmpty().map { dev ->
                PairedPrinterDevice(
                    name = dev.name?.ifBlank { "Printer BT" } ?: "Printer BT",
                    address = dev.address ?: ""
                )
            }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun buildEscPosPayload(text: String, config: StoreConfig): ByteArray {
        val out = ByteArrayOutputStream()
        // ESC @ initialize printer
        out.write(byteArrayOf(0x1B, 0x40))
        val copies = config.printerCopies.coerceIn(1, 5)
        repeat(copies) {
            out.write(text.toByteArray(Charsets.UTF_8))
            out.write("\n".repeat(config.printerFeedLines.coerceIn(1, 8)).toByteArray(Charsets.UTF_8))
            if (config.autoCut) {
                // GS V 66 0 (partial cut with feed)
                out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
            }
        }
        if (config.drawerKick) {
            // ESC p 0 25 250 (open cash drawer pin 2)
            out.write(byteArrayOf(0x1B, 0x70, 0x00, 0x19, 0xFA.toByte()))
        }
        return out.toByteArray()
    }

    fun buildTestPrintText(config: StoreConfig): String {
        val width = if (config.paperSize == "58mm") 32 else 40
        val eq = "=".repeat(width)
        val dash = "-".repeat(width)
        fun center(s: String): String {
            val t = s.take(width)
            val pad = (width - t.length) / 2
            return " ".repeat(pad.coerceAtLeast(0)) + t
        }
        return buildString {
            appendLine(eq)
            appendLine(center("TEST PRINT BERHASIL"))
            appendLine(center("ARTUR POS ANDROID"))
            appendLine(eq)
            appendLine(center(config.storeName))
            appendLine(dash)
            appendLine("Mode   : ${config.printerMode.uppercase()}")
            appendLine("Kertas : ${config.paperSize}")
            if (config.printerMode == "tcp") {
                appendLine("IP/Port: ${config.printerTcpHost}:${config.printerTcpPort}")
            } else if (config.printerMode == "bluetooth") {
                appendLine("BT Dev : ${config.printerBluetoothName.ifBlank { "-" }}")
            }
            appendLine("AutoCut: ${if (config.autoCut) "YA" else "TIDAK"} | Drawer: ${if (config.drawerKick) "YA" else "TIDAK"}")
            appendLine("Waktu  : ${formatDateTime(System.currentTimeMillis())}")
            appendLine(dash)
            appendLine(center("Printer bill siap digunakan!"))
            appendLine(eq)
        }
    }

    suspend fun sendToConfiguredPrinter(
        context: Context,
        receiptText: String,
        config: StoreConfig,
        jobName: String = "ArturPOS-Bill"
    ): PrintResult {
        return when (config.printerMode) {
            "tcp" -> sendViaTcp(receiptText, config)
            "bluetooth" -> sendViaBluetooth(context, receiptText, config)
            else -> {
                withContext(Dispatchers.Main) {
                    val html = wrapPlainTextAsHtml(receiptText, config.paperSize)
                    printHtmlDocument(context, html, jobName)
                }
                PrintResult(true, "Membuka dialog Print / Simpan PDF sistem Android")
            }
        }
    }

    private suspend fun sendViaTcp(text: String, config: StoreConfig): PrintResult = withContext(Dispatchers.IO) {
        val host = config.printerTcpHost.trim()
        val port = config.printerTcpPort.trim().toIntOrNull()
        if (host.isBlank() || port == null || port !in 1..65535) {
            return@withContext PrintResult(false, "IP Host atau Port TCP tidak valid (contoh: 192.168.1.100:9100)")
        }
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 4000)
                socket.getOutputStream().use { os ->
                    os.write(buildEscPosPayload(text, config))
                    os.flush()
                }
            }
            PrintResult(true, "Berhasil terkirim ke printer TCP $host:$port")
        }.getOrElse { err ->
            PrintResult(false, "Gagal konek TCP $host:$port (${err.message ?: "timeout"})")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendViaBluetooth(
        context: Context,
        text: String,
        config: StoreConfig
    ): PrintResult = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext PrintResult(false, "Izin Bluetooth belum diberikan. Aktifkan izin di Pengaturan Printer.")
        }
        val address = config.printerBluetoothAddress.trim()
        if (address.isBlank()) {
            return@withContext PrintResult(false, "Belum ada printer Bluetooth yang dipilih. Pilih di menu Pengaturan Printer.")
        }
        runCatching {
            val mgr = context.getSystemService(BluetoothManager::class.java)
            val adapter = mgr?.adapter ?: return@withContext PrintResult(false, "Perangkat tidak memiliki Bluetooth.")
            if (!adapter.isEnabled) {
                return@withContext PrintResult(false, "Bluetooth HP sedang nonaktif. Nyalakan Bluetooth terlebih dahulu.")
            }
            val device = adapter.getRemoteDevice(address)
            device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
                adapter.cancelDiscovery()
                socket.connect()
                socket.outputStream.use { os ->
                    os.write(buildEscPosPayload(text, config))
                    os.flush()
                }
            }
            PrintResult(true, "Berhasil cetak ke ${config.printerBluetoothName.ifBlank { address }}")
        }.getOrElse { err ->
            PrintResult(false, "Gagal cetak Bluetooth: ${err.message ?: "tidak terhubung"}")
        }
    }

    private fun wrapPlainTextAsHtml(text: String, paperSize: String): String {
        val esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val width = if (paperSize == "58mm") "58mm" else "80mm"
        return """<!DOCTYPE html><html><head><meta charset="UTF-8"/>
<style>
  @page { size: $width auto; margin: 2mm; }
  body { font-family: monospace; font-size: ${if (paperSize == "58mm") "10px" else "11px"}; color: #000; margin: 0; white-space: pre-wrap; }
</style></head><body>$esc</body></html>"""
    }

    // Keep reference while WebView renders so PrintManager doesn't GC it early
    private var activePrintWebView: WebView? = null

    fun printHtmlDocument(context: Context, htmlContent: String, jobName: String) {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager != null) {
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                    }
                    activePrintWebView = null
                }
            }
        }
        activePrintWebView = webView
        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }

    fun shareText(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
