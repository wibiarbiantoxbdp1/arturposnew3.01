package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.example.data.DiningTable
import com.example.data.StoreConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.max

object MediaAndQrHelper {

    fun saveMenuImageFromUri(context: Context, uri: Uri, productKey: String): String? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            val maxDim = 900
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null

            val dir = File(context.filesDir, "menu_images").apply { if (!exists()) mkdirs() }
            val safeKey = productKey.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "menu" }
            val outFile = File(dir, "${safeKey}_${System.currentTimeMillis()}.jpg")

            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            if (!decoded.isRecycled) decoded.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun decodeSampledBitmap(path: String, maxSizePx: Int = 512): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSizePx || bounds.outHeight / sample > maxSizePx) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    fun deleteMenuImage(path: String) {
        if (path.isBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }

    fun buildTableQrPayload(config: StoreConfig, table: DiningTable): String {
        val base = config.selfOrderBaseUrl.trim().trimEnd('/').ifBlank { "https://order.arturpos.id" }
        val encodedStore = URLEncoder.encode(config.storeName, "UTF-8")
        val encodedTable = URLEncoder.encode(table.tableNumber, "UTF-8")
        val encodedArea = URLEncoder.encode(table.areaName, "UTF-8")
        return "$base/?store=$encodedStore&table=$encodedTable&area=$encodedArea&id=${table.id}"
    }

    private fun bitmapToBase64Png(bitmap: Bitmap?): String {
        if (bitmap == null) return ""
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun esc(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    fun buildTableQrTentCardHtml(
        config: StoreConfig,
        table: DiningTable,
        qrBitmap: Bitmap?,
        payloadUrl: String
    ): String {
        val qrB64 = bitmapToBase64Png(qrBitmap)
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                @page { size: A5 portrait; margin: 12mm; }
                body {
                  font-family: -apple-system, Roboto, sans-serif;
                  background: #ffffff;
                  color: #0B132B;
                  display: flex;
                  justify-content: center;
                  align-items: center;
                  min-height: 92vh;
                  margin: 0;
                }
                .card {
                  border: 3px solid #0B132B;
                  border-radius: 24px;
                  padding: 28px 24px;
                  text-align: center;
                  width: 100%;
                  max-width: 360px;
                }
                .brand { font-size: 13px; letter-spacing: 2px; font-weight: 800; color: #007EA7; text-transform: uppercase; }
                .store { font-size: 20px; font-weight: 900; margin-top: 6px; }
                .badge {
                  display: inline-block;
                  margin: 14px 0 8px;
                  background: #0B132B;
                  color: #22D3EE;
                  padding: 8px 22px;
                  border-radius: 999px;
                  font-size: 22px;
                  font-weight: 900;
                }
                .area { font-size: 13px; color: #475569; margin-bottom: 18px; }
                .qr-box {
                  display: inline-block;
                  padding: 14px;
                  border: 2px dashed #00A8E8;
                  border-radius: 18px;
                  background: #F8FAFC;
                }
                .qr-box img { width: 220px; height: 220px; display: block; }
                .cta { margin-top: 18px; font-size: 16px; font-weight: 800; }
                .sub { margin-top: 6px; font-size: 12px; color: #64748B; line-height: 1.5; }
                .url { margin-top: 12px; font-size: 9px; color: #94A3B8; word-break: break-all; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="brand">QR Self Order • Menu Digital</div>
                <div class="store">${esc(config.storeName)}</div>
                <div class="badge">MEJA ${esc(table.tableNumber)}</div>
                <div class="area">${esc(table.areaName)} • Kapasitas ${max(1, table.capacity)} Kursi</div>
                <div class="qr-box">
                  ${if (qrB64.isNotBlank()) "<img src=\"data:image/png;base64,$qrB64\" alt=\"QR Meja\" />" else ""}
                </div>
                <div class="cta">Scan QR untuk Lihat Menu & Pesan</div>
                <div class="sub">1. Arahkan kamera HP ke QR Code ini<br/>2. Pilih menu & catatan pesanan<br/>3. Pesanan langsung masuk ke dapur & kasir</div>
                <div class="url">${esc(payloadUrl)}</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun buildAllTablesQrSheetHtml(
        config: StoreConfig,
        tables: List<DiningTable>
    ): String {
        val cards = tables.joinToString("\n") { table ->
            val url = buildTableQrPayload(config, table)
            val bmp = generateQrBitmap(url, 260)
            val b64 = bitmapToBase64Png(bmp)
            """
                <div class="mini">
                  <div class="store">${esc(config.storeName)}</div>
                  <div class="tbl">MEJA ${esc(table.tableNumber)}</div>
                  <div class="area">${esc(table.areaName)}</div>
                  ${if (b64.isNotBlank()) "<img src=\"data:image/png;base64,$b64\" />" else ""}
                  <div class="cta">Scan untuk Pesan</div>
                </div>
            """.trimIndent()
        }
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                @page { size: A4 portrait; margin: 10mm; }
                body { font-family: -apple-system, Roboto, sans-serif; color: #0B132B; }
                h2 { text-align: center; margin: 0 0 14px; font-size: 16px; }
                .grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
                .mini {
                  border: 2px solid #0B132B;
                  border-radius: 16px;
                  padding: 14px;
                  text-align: center;
                  page-break-inside: avoid;
                }
                .store { font-size: 11px; color: #007EA7; font-weight: 800; }
                .tbl { font-size: 18px; font-weight: 900; margin-top: 4px; }
                .area { font-size: 11px; color: #64748B; margin-bottom: 8px; }
                img { width: 150px; height: 150px; }
                .cta { margin-top: 6px; font-size: 11px; font-weight: 700; }
              </style>
            </head>
            <body>
              <h2>Kartu QR Self-Order Meja — ${esc(config.storeName)}</h2>
              <div class="grid">$cards</div>
            </body>
            </html>
        """.trimIndent()
    }
}
