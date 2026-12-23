package com.example.ui

import com.example.data.ArturPosState
import com.example.data.CartItem
import com.example.data.ChatMessage
import com.example.data.Transaction
import com.example.data.UserAccount

enum class AppNavDestination(
    val route: String,
    val label: String,
    val subtitle: String,
    val permKey: String
) {
    POS("pos", "Kasir / Front Office", "Transaksi ritel & F&B cepat, diskon & struk thermal", "pos"),
    TABLES("fnb_tables", "Denah Meja F&B", "Status meja dine-in, reservasi, split & pindah meja", "pos"),
    KDS("fnb_kds", "KDS Dapur & Bar", "Antrian pesanan kitchen & barista real-time", "pos"),
    TRANSACTIONS("transactions", "Riwayat, Retur & Hold", "Bill selesai, void, retur & recall hold bill", "pos"),
    PRODUCTS("products", "Master Menu & BOM", "Katalog menu, kategori, bahan baku & resep BOM", "products"),
    INVENTORY("inventory", "Gudang & Opname", "Stok multi-gudang, supplier, transfer & opname", "inventory"),
    CRM("crm", "Member, Promo & Paket", "Loyalty tier, poin, promo season, voucher & bundle", "members_setup"),
    SHIFT("shift", "Shift & Kas Laci", "Buka/tutup shift kasir, kas masuk/keluar & Z-Report", "shift_close"),
    ACCOUNTING("accounting", "Akuntansi & COA", "Preset Ritel/F&B, jurnal umum, petty cash & settlement", "accounting"),
    REPORTS("reports", "Laporan & Analitik", "Laba rugi PSAK, menu terlaris, jam ramai & waste", "reports"),
    ATTENDANCE("attendance", "Absensi Karyawan", "Clock-in/out shift staff & riwayat kehadiran", "pos"),
    USERS("users", "User & Hak Akses RBAC", "Kelola akun kasir, PIN & matriks izin per role", "users_rbac"),
    SETTINGS("settings", "Pengaturan & Lisensi", "Profil toko, printer thermal, lisensi & reset data", "settings_db")
}

data class PosUiState(
    val isLoading: Boolean = true,
    val state: ArturPosState = ArturPosState(),
    val currentUser: UserAccount? = null,
    val currentRoute: AppNavDestination = AppNavDestination.POS,
    val cart: List<CartItem> = emptyList(),
    val cartCustomerName: String = "Walk-in Customer",
    val selectedMemberId: String? = null,
    val selectedPromoId: String? = null,
    val selectedVoucherId: String? = null,
    val activeTableIdForPos: String? = null,
    val activeOpenBillIdForPos: String? = null,
    val redeemPointsUsed: Int = 0,
    val manualTxDiscountPercent: Double = 0.0,
    val posSearchQuery: String = "",
    val posSelectedClassId: String = "ALL",
    val lastCompletedReceipt: Transaction? = null,
    val showReceiptDialog: Boolean = false,
    val shouldAutoPrintReceipt: Boolean = false,
    val showAiSheet: Boolean = false,
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "ai-welcome",
            isUser = false,
            text = "Halo! Saya Asisten Operasional ARTUR POS. Tanyakan panduan Shift Kasir, Petty Cash, Settlement QRIS/EDC, Resep BOM, Denah Meja & KDS, Printer Thermal, atau ringkasan omzet toko hari ini!"
        )
    ),
    val toastMessage: String? = null
)
