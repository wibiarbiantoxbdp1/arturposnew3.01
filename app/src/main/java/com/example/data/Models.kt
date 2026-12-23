package com.example.data

import kotlinx.serialization.Serializable

@Serializable
data class LicenseInfo(
    val code: String = "ARTUR-TRIAL-DEMO",
    val plan: String = "TRIAL_14_DAYS",
    val status: String = "TRIAL", // TRIAL, ACTIVE, LIFETIME, EXPIRED
    val expiresAtEpochMs: Long = System.currentTimeMillis() + 14L * 86_400_000L,
    val outletOwner: String = "Demo / Trial User",
    val allowHybrid: Boolean = true
)

@Serializable
data class PrintLayout(
    val showLogo: Boolean = true,
    val showStoreAddress: Boolean = true,
    val showQueueNumber: Boolean = true,
    val showBillNumber: Boolean = true,
    val showCashierName: Boolean = true,
    val showCustomerMember: Boolean = true,
    val showSkuCode: Boolean = false,
    val showItemNotes: Boolean = true,
    val showTaxBreakdown: Boolean = true,
    val showPaymentDetails: Boolean = true,
    val showKitchenSlip: Boolean = true
)

@Serializable
data class StoreConfig(
    val businessMode: String = "FNB", // RETAIL, FNB, HYBRID
    val storeName: String = "ARTUR POS Flagship Store",
    val storeAddress: String = "Jl. Jend. Sudirman Kav. 45, Jakarta",
    val storePhone: String = "021-555-8899",
    val receiptHeader: String = "SELAMAT DATANG DI ARTUR POS\nBelanja Mudah, Cepat & Terpercaya",
    val receiptFooter: String = "Terima kasih atas kunjungan Anda!\nBarang yang sudah dibeli tidak dapat ditukar.",
    val paperSize: String = "80mm", // 58mm, 80mm
    val printerMode: String = "system", // system, bluetooth, tcp
    val printerTcpHost: String = "192.168.1.100",
    val printerTcpPort: String = "9100",
    val printerBluetoothName: String = "",
    val printerBluetoothAddress: String = "",
    val printerFeedLines: Int = 3,
    val printerCopies: Int = 1,
    val printerAutoPrintOnCheckout: Boolean = false,
    val autoCut: Boolean = true,
    val drawerKick: Boolean = true,
    val requireOpenShift: Boolean = true,
    val allowBelowCostSale: Boolean = false,
    val defaultTaxPercent: Double = 10.0,
    val defaultServicePercent: Double = 5.0,
    val billPrefix: String = "BILL",
    val queuePrefix: String = "A",
    val aiApiKey: String = "",
    val supabaseUrl: String = "",
    val darkMode: Boolean = false,
    val showMenuImages: Boolean = true,
    val selfOrderBaseUrl: String = "https://order.arturpos.id",
    val printLayout: PrintLayout = PrintLayout()
)

@Serializable
data class UserAccount(
    val id: String,
    val username: String,
    val password: String,
    val name: String,
    val role: String,
    val active: Boolean = true
)

@Serializable
data class ProductClass(
    val id: String,
    val name: String
)

@Serializable
data class ProductGroup(
    val id: String,
    val classId: String,
    val name: String
)

@Serializable
data class Product(
    val id: String,
    val sku: String,
    val barcode: String = "",
    val name: String,
    val classId: String,
    val groupId: String,
    val price: Long,
    val cost: Long,
    val stock: Int,
    val minStock: Int = 5,
    val promoPercent: Double = 0.0,
    val isTaxable: Boolean = true,
    val division: String = "FNB", // FNB or RETAIL
    val drawableKey: String = "", // matches bundled drawable name for hero products
    val active: Boolean = true,
    val imagePath: String = "", // local file path for uploaded menu image
    val showImage: Boolean = true // toggle image visibility on POS & QR Self-Order
)

@Serializable
data class RawMaterial(
    val id: String,
    val code: String,
    val name: String,
    val unit: String,
    val stock: Double,
    val minStock: Double,
    val costPerUnit: Double
)

@Serializable
data class RecipeIngredient(
    val rawMaterialId: String,
    val qty: Double
)

@Serializable
data class Recipe(
    val id: String,
    val productId: String,
    val autoDeductOnSale: Boolean = true,
    val ingredients: List<RecipeIngredient> = emptyList()
)

@Serializable
data class Warehouse(
    val id: String,
    val code: String,
    val name: String,
    val isMain: Boolean = false
)

@Serializable
data class Supplier(
    val id: String,
    val code: String,
    val name: String,
    val category: String = "Distributor",
    val contactPerson: String = "",
    val phone: String = "",
    val address: String = "",
    val paymentTerms: String = "Cash / Transfer"
)

@Serializable
data class StockTransfer(
    val id: String,
    val productId: String,
    val productName: String,
    val fromWarehouseId: String,
    val toWarehouseId: String,
    val qty: Int,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class StockMovement(
    val id: String,
    val productId: String,
    val productName: String,
    val type: String, // IN, OUT, OPNAME, EXPIRED, TRANSFER, SALE
    val qtyDelta: Int,
    val unitCost: Long = 0,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class WasteLog(
    val id: String,
    val ref: String,
    val productId: String,
    val itemName: String,
    val qty: Int,
    val unitCost: Long,
    val totalCost: Long,
    val division: String = "FNB",
    val tableNumber: String = "-",
    val reason: String = "Void Dapur / Waste",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class MemberTier(
    val id: String,
    val name: String,
    val minSpend: Long,
    val discountPercent: Double,
    val pointMultiplier: Double = 1.0,
    val colorHex: String = "#64748B"
)

@Serializable
data class Member(
    val id: String,
    val code: String,
    val name: String,
    val phone: String,
    val tierId: String,
    val totalSpend: Long = 0,
    val points: Int = 0,
    val visitCount: Int = 0
)

@Serializable
data class SeasonPromo(
    val id: String,
    val name: String,
    val code: String,
    val discountPercent: Double,
    val minPurchase: Long = 0,
    val scopeType: String = "ALL", // ALL, CLASS, GROUP, ITEM
    val targetId: String = "",
    val active: Boolean = true
)

@Serializable
data class Voucher(
    val id: String,
    val code: String,
    val name: String,
    val type: String = "PERCENT", // PERCENT, NOMINAL
    val value: Double,
    val maxDiscount: Long = 0,
    val minPurchase: Long = 0,
    val quota: Int = 100,
    val usedCount: Int = 0,
    val active: Boolean = true
)

@Serializable
data class ProductBundle(
    val id: String,
    val name: String,
    val description: String = "",
    val price: Long,
    val itemsSummary: String,
    val productIds: List<String> = emptyList(),
    val active: Boolean = true
)

@Serializable
data class PaymentType(
    val id: String,
    val name: String,
    val type: String, // cash, qris, card
    val coaCode: String,
    val active: Boolean = true
)

@Serializable
data class PaymentEntry(
    val methodId: String,
    val methodName: String,
    val type: String,
    val amount: Long
)

@Serializable
data class CartItem(
    val productId: String,
    val sku: String,
    val name: String,
    val price: Long,
    val cost: Long,
    val qty: Int = 1,
    val promoPercent: Double = 0.0,
    val manualDiscountPercent: Double = 0.0,
    val note: String = "",
    val division: String = "FNB",
    val isTaxable: Boolean = true
)

@Serializable
data class Transaction(
    val id: String,
    val billNumber: String,
    val queueNumber: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val shiftId: String? = null,
    val cashierId: String,
    val cashierName: String,
    val customerName: String = "Walk-in Customer",
    val memberId: String? = null,
    val tableNumber: String? = null,
    val items: List<CartItem> = emptyList(),
    val subtotal: Long = 0,
    val totalItemDiscount: Long = 0,
    val memberDiscount: Long = 0,
    val txDiscount: Long = 0,
    val pointsRedeemedDiscount: Long = 0,
    val serviceFee: Long = 0,
    val taxFee: Long = 0,
    val grandTotal: Long = 0,
    val totalCogs: Long = 0,
    val totalPaid: Long = 0,
    val change: Long = 0,
    val payments: List<PaymentEntry> = emptyList(),
    val status: String = "COMPLETED", // COMPLETED, VOIDED, RETURNED
    val voidReason: String = ""
)

@Serializable
data class HeldBill(
    val id: String,
    val label: String,
    val customerName: String = "Walk-in Customer",
    val memberId: String? = null,
    val tableId: String? = null,
    val items: List<CartItem> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class DiningTable(
    val id: String,
    val tableNumber: String,
    val areaName: String,
    val capacity: Int = 4,
    val status: String = "KOSONG", // KOSONG, TERISI, BOOKED, MENUNGGU_BILL
    val activeBillId: String? = null,
    val reservationName: String = "",
    val reservationTime: String = "",
    val reservationPhone: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class OpenBill(
    val id: String,
    val tableId: String,
    val tableNumber: String,
    val customerName: String = "Tamu Dine-In",
    val items: List<CartItem> = emptyList(),
    val source: String = "POS", // POS, QR_SELF_ORDER
    val openedAtMs: Long = System.currentTimeMillis(),
    val status: String = "OPEN" // OPEN, PAID
)

@Serializable
data class KdsOrder(
    val id: String,
    val billId: String,
    val tableNumber: String,
    val customerName: String,
    val items: List<CartItem> = emptyList(),
    val status: String = "ANTRI", // ANTRI, DIMASAK, SIAP, SELESAI
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class CashMovement(
    val id: String,
    val shiftId: String,
    val type: String, // IN, OUT
    val amount: Long,
    val reason: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class Shift(
    val id: String,
    val shiftNumber: Int,
    val cashierId: String,
    val cashierName: String,
    val openedAtMs: Long = System.currentTimeMillis(),
    val closedAtMs: Long? = null,
    val openingCash: Long = 0,
    val actualCash: Long? = null,
    val expectedCash: Long = 0,
    val difference: Long = 0,
    val closingNote: String = "",
    val status: String = "OPEN" // OPEN, CLOSED
)

@Serializable
data class PettyCashLog(
    val id: String,
    val type: String, // IN, OUT
    val accountCode: String,
    val amount: Long,
    val note: String,
    val cashierName: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class SettlementLog(
    val id: String,
    val sourceAccountCode: String,
    val sourceName: String,
    val bankAccountCode: String,
    val grossAmount: Long,
    val mdrFee: Long,
    val netAmount: Long,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class CoaAccount(
    val id: String,
    val code: String,
    val name: String,
    val category: String, // Asset, Liability, Equity, Revenue, COGS, Expense
    val normalBalance: String // Debit, Credit
)

@Serializable
data class CoaMapping(
    val cashAccount: String = "1-1010",
    val qrisAccount: String = "1-1020",
    val cardAccount: String = "1-1030",
    val bankAccount: String = "1-1040",
    val rawMaterialInventoryAccount: String = "1-1410",
    val inventoryAccount: String = "1-1420",
    val accountsPayableAccount: String = "2-1100",
    val taxPayableAccount: String = "2-2100",
    val serviceChargePayableAccount: String = "2-2200",
    val ownerEquityAccount: String = "3-3100",
    val salesRevenueAccount: String = "4-4100",
    val salesDiscountAccount: String = "4-4200",
    val salesReturnAccount: String = "4-4300",
    val cogsAccount: String = "5-5100",
    val shrinkageExpenseAccount: String = "6-6100",
    val cashVarianceAccount: String = "6-6200",
    val mdrFeeAccount: String = "6-6300",
    val pettyCashExpenseAccount: String = "6-6400"
)

@Serializable
data class JournalLine(
    val accountCode: String,
    val accountName: String,
    val debit: Long = 0,
    val credit: Long = 0
)

@Serializable
data class JournalEntry(
    val id: String,
    val ref: String,
    val txId: String = "",
    val description: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val entries: List<JournalLine> = emptyList()
)

@Serializable
data class AttendanceLog(
    val id: String,
    val userId: String,
    val userName: String,
    val role: String,
    val type: String, // CLOCK_IN, CLOCK_OUT
    val note: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class ArturPosState(
    val lastUpdatedAtMs: Long = System.currentTimeMillis(),
    val license: LicenseInfo = LicenseInfo(),
    val config: StoreConfig = StoreConfig(),
    val permissions: Map<String, Map<String, Boolean>> = emptyMap(),
    val coaAccounts: List<CoaAccount> = emptyList(),
    val coaMapping: CoaMapping = CoaMapping(),
    val memberTiers: List<MemberTier> = emptyList(),
    val members: List<Member> = emptyList(),
    val warehouses: List<Warehouse> = emptyList(),
    val warehouseStocks: Map<String, Map<String, Int>> = emptyMap(),
    val stockTransfers: List<StockTransfer> = emptyList(),
    val stockMovements: List<StockMovement> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val seasonPromos: List<SeasonPromo> = emptyList(),
    val vouchers: List<Voucher> = emptyList(),
    val bundles: List<ProductBundle> = emptyList(),
    val rawMaterials: List<RawMaterial> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val users: List<UserAccount> = emptyList(),
    val classes: List<ProductClass> = emptyList(),
    val groups: List<ProductGroup> = emptyList(),
    val products: List<Product> = emptyList(),
    val paymentTypes: List<PaymentType> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val heldBills: List<HeldBill> = emptyList(),
    val tables: List<DiningTable> = emptyList(),
    val openBills: List<OpenBill> = emptyList(),
    val kdsOrders: List<KdsOrder> = emptyList(),
    val shifts: List<Shift> = emptyList(),
    val cashMovements: List<CashMovement> = emptyList(),
    val pettyCashLogs: List<PettyCashLog> = emptyList(),
    val settlementLogs: List<SettlementLog> = emptyList(),
    val wasteLogs: List<WasteLog> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val attendanceLogs: List<AttendanceLog> = emptyList(),
    val reportTemplates: Map<String, ReportTemplate> = emptyMap(),
    val queueSequence: Int = 1,
    val billSequence: Int = 1,
    val shiftSequence: Int = 1
)

@Serializable
data class ReportTemplate(
    val reportId: String,
    val customTitle: String,
    val subtitle: String = "Laporan Resmi Operasional & Keuangan Outlet",
    val headerNote: String = "Dokumen ini dicetak secara otomatis oleh sistem ARTUR POS ERP.",
    val footerNote: String = "Validasi Internal — Harap simpan sebagai arsip pembukuan outlet.",
    val accentColorHex: String = "#0B132B",
    val paperFormat: String = "A4_PORTRAIT", // A4_PORTRAIT, A4_LANDSCAPE, THERMAL_80MM, THERMAL_58MM
    val showStoreLogo: Boolean = true,
    val showStoreContact: Boolean = true,
    val showSummaryCards: Boolean = true,
    val showSignatureBlock: Boolean = true,
    val showRowNumbers: Boolean = true,
    val zebraStriping: Boolean = true,
    val sigLeftTitle: String = "Dibuat Oleh (Kasir / Admin)",
    val sigRightTitle: String = "Disetujui Oleh (Manager / Owner)",
    val activeFields: List<String> = emptyList(),
    val customFieldLabels: Map<String, String> = emptyMap()
)

data class CartTotals(
    val subtotal: Long,
    val totalItemDiscount: Long,
    val memberDiscount: Long,
    val promoOrVoucherDiscount: Long,
    val manualTxDiscount: Long,
    val txDiscount: Long,
    val pointsDiscount: Long,
    val netSales: Long,
    val serviceFee: Long,
    val taxFee: Long,
    val grandTotal: Long
)
