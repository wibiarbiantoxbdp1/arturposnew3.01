package com.example.data

object SeedData {

    val defaultPermissionKeys = listOf(
        "pos" to "Akses Layar Kasir & Input Transaksi",
        "discount" to "Beri Diskon Manual Item & Bill",
        "void_item" to "Void / Hapus Item Keranjang",
        "void_tx" to "Void Transaksi Selesai",
        "sales_return" to "Retur Penjualan & Stok",
        "drawer" to "Kas In/Out (Petty Cash)",
        "shift_close" to "Buka & Tutup Shift Kasir",
        "products" to "Master Menu, Class & Group",
        "raw_materials" to "Bahan Baku & Resep BOM",
        "inventory" to "Gudang, Supplier & PO",
        "warehouse_transfer" to "Mutasi Antar Gudang",
        "expired_goods" to "Catat Barang Expired / Waste",
        "members_setup" to "CRM Member, Tier & Poin",
        "promo_setup" to "Promo Season, Voucher & Paket",
        "coa_setup" to "Setup Preset & Master COA",
        "accounting" to "Jurnal Umum & Settlement",
        "reports" to "Report Center & Analitik",
        "users_rbac" to "Manajemen User & RBAC",
        "settings_db" to "Pengaturan Outlet, Print & Lisensi"
    )

    val defaultPermissions: Map<String, Map<String, Boolean>> = mapOf(
        "Owner" to defaultPermissionKeys.associate { it.first to true },
        "Manager" to defaultPermissionKeys.associate { (k, _) ->
            k to (k != "users_rbac" && k != "settings_db")
        },
        "Supervisor" to defaultPermissionKeys.associate { (k, _) ->
            k to (k !in setOf("void_tx", "accounting", "coa_setup", "users_rbac", "settings_db"))
        },
        "Cashier" to defaultPermissionKeys.associate { (k, _) ->
            k to (k in setOf("pos", "shift_close", "reports"))
        }
    )

    fun retailCoaAccounts(): List<CoaAccount> = listOf(
        CoaAccount("coa-101", "1-1010", "Kas Laci Kasir Ritel (Cash on Hand)", "Asset", "Debit"),
        CoaAccount("coa-102", "1-1020", "Piutang QRIS & E-Wallet (Settlement T+1)", "Asset", "Debit"),
        CoaAccount("coa-103", "1-1030", "Piutang EDC Debit & Kredit (Settlement T+1)", "Asset", "Debit"),
        CoaAccount("coa-104", "1-1040", "Bank Operasional Toko (Rekening Giro)", "Asset", "Debit"),
        CoaAccount("coa-141", "1-1410", "Persediaan Perlengkapan & Kemasan Toko", "Asset", "Debit"),
        CoaAccount("coa-142", "1-1420", "Persediaan Barang Dagang (Merchandise)", "Asset", "Debit"),
        CoaAccount("coa-201", "2-1100", "Utang Dagang Supplier / Principal (AP)", "Liability", "Credit"),
        CoaAccount("coa-202", "2-2100", "Utang Pajak PPN Keluaran (11%)", "Liability", "Credit"),
        CoaAccount("coa-203", "2-2200", "Utang Titipan / Biaya Lainnya", "Liability", "Credit"),
        CoaAccount("coa-301", "3-3100", "Modal Pemilik Toko (Owner Equity)", "Equity", "Credit"),
        CoaAccount("coa-401", "4-4100", "Pendapatan Penjualan Barang Dagang", "Revenue", "Credit"),
        CoaAccount("coa-402", "4-4200", "Potongan / Diskon Penjualan Ritel", "Revenue", "Debit"),
        CoaAccount("coa-403", "4-4300", "Retur Penjualan Barang Dagang", "Revenue", "Debit"),
        CoaAccount("coa-501", "5-5100", "Harga Pokok Penjualan Barang Dagang (COGS)", "COGS", "Debit"),
        CoaAccount("coa-601", "6-6100", "Beban Selisih Opname, Hilang & Expired", "Expense", "Debit"),
        CoaAccount("coa-602", "6-6200", "Selisih Kasir (Cash Over/Short)", "Expense", "Debit"),
        CoaAccount("coa-603", "6-6300", "Beban Admin Bank & MDR Fee (QRIS/EDC)", "Expense", "Debit"),
        CoaAccount("coa-604", "6-6400", "Beban Operasional Toko & Plastik Kemasan", "Expense", "Debit")
    )

    fun fnbCoaAccounts(): List<CoaAccount> = listOf(
        CoaAccount("coa-101", "1-1010", "Kas Laci Kasir Outlet (Cash on Hand)", "Asset", "Debit"),
        CoaAccount("coa-102", "1-1020", "Piutang QRIS, GoPay, OVO & Online Food", "Asset", "Debit"),
        CoaAccount("coa-103", "1-1030", "Piutang EDC Debit & Kredit (Settlement T+1)", "Asset", "Debit"),
        CoaAccount("coa-104", "1-1040", "Bank Operasional Resto & Cafe", "Asset", "Debit"),
        CoaAccount("coa-141", "1-1410", "Persediaan Bahan Baku Dapur & Bar (Raw)", "Asset", "Debit"),
        CoaAccount("coa-142", "1-1420", "Persediaan Makanan/Minuman Siap Saji", "Asset", "Debit"),
        CoaAccount("coa-201", "2-1100", "Utang Supplier Bahan Baku & Roastery (AP)", "Liability", "Credit"),
        CoaAccount("coa-202", "2-2100", "Utang Pajak Restoran PB1 (10%)", "Liability", "Credit"),
        CoaAccount("coa-203", "2-2200", "Utang Service Charge Karyawan (5%)", "Liability", "Credit"),
        CoaAccount("coa-301", "3-3100", "Modal Pemilik Resto / Cafe (Owner Equity)", "Equity", "Credit"),
        CoaAccount("coa-401", "4-4100", "Pendapatan Penjualan Makanan & Minuman", "Revenue", "Credit"),
        CoaAccount("coa-402", "4-4200", "Potongan Promo & Diskon Member F&B", "Revenue", "Debit"),
        CoaAccount("coa-403", "4-4300", "Void / Retur Pesanan Pelanggan", "Revenue", "Debit"),
        CoaAccount("coa-501", "5-5100", "Harga Pokok Penjualan Makanan & Minuman", "COGS", "Debit"),
        CoaAccount("coa-601", "6-6100", "Beban Spoilage, Bahan Basi & Waste", "Expense", "Debit"),
        CoaAccount("coa-602", "6-6200", "Selisih Kasir (Cash Over/Short)", "Expense", "Debit"),
        CoaAccount("coa-603", "6-6300", "Beban Komisi Online Food & MDR QRIS/EDC", "Expense", "Debit"),
        CoaAccount("coa-604", "6-6400", "Beban Gas LPG, Es Batu & Ops Kitchen", "Expense", "Debit")
    )

    fun createInitialState(): ArturPosState = ArturPosState(
        permissions = defaultPermissions,
        coaAccounts = fnbCoaAccounts(),
        coaMapping = CoaMapping(),
        memberTiers = listOf(
            MemberTier("tier-silver", "Silver Member", 0, 3.0, 1.0, "#64748B"),
            MemberTier("tier-gold", "Gold Member", 500_000, 7.0, 1.5, "#D97706"),
            MemberTier("tier-platinum", "Platinum VIP", 2_000_000, 12.0, 2.0, "#0284C7")
        ),
        members = listOf(
            Member("mbr-1", "MBR-001", "Ahmad Fauzi", "081234567890", "tier-gold", 780_000, 780, 9),
            Member("mbr-2", "MBR-002", "Siti Rahmawati", "085678901234", "tier-platinum", 2_450_000, 2450, 22),
            Member("mbr-3", "MBR-003", "Budi Santoso", "087811223344", "tier-silver", 180_000, 180, 2)
        ),
        warehouses = listOf(
            Warehouse("wh-main", "WH-01", "Toko Utama (Etalase Kasir)", true),
            Warehouse("wh-back", "WH-02", "Gudang Belakang / Cold Storage", false)
        ),
        warehouseStocks = mapOf(
            "p1" to mapOf("wh-main" to 45, "wh-back" to 60),
            "p2" to mapOf("wh-main" to 50, "wh-back" to 80),
            "p3" to mapOf("wh-main" to 32, "wh-back" to 40),
            "p4" to mapOf("wh-main" to 28, "wh-back" to 35),
            "p5" to mapOf("wh-main" to 20, "wh-back" to 25),
            "p6" to mapOf("wh-main" to 18, "wh-back" to 20)
        ),
        suppliers = listOf(
            Supplier(
                "sup-1", "SUP-001", "PT Roastery Nusantara Jaya",
                "Distributor / Agen Resmi", "Bpk. Hendra", "0812-8899-1122",
                "Kawasan Industri Pulogadung, Jakarta", "TOP 14 Hari"
            ),
            Supplier(
                "sup-2", "SUP-002", "CV Dairy & Fresh Milk Indonesia",
                "Agen / Principal", "Ibu Ratna", "0813-7766-5544",
                "Jl. Raya Bogor KM 28, Depok", "Cash / Transfer"
            )
        ),
        seasonPromos = listOf(
            SeasonPromo("prm-1", "Payday Flash Sale 15%", "PAYDAY15", 15.0, 50_000, "ALL", "", true),
            SeasonPromo("prm-2", "Happy Hour Coffee 10%", "COFFEE10", 10.0, 25_000, "CLASS", "cls-1", true)
        ),
        vouchers = listOf(
            Voucher("vch-1", "HEMAT10K", "Diskon Spesial Rp 10.000", "NOMINAL", 10_000.0, 10_000, 40_000, 50, 4, true),
            Voucher("vch-2", "ARTUR20", "Diskon Member 20% (Maks 25K)", "PERCENT", 20.0, 25_000, 50_000, 30, 2, true)
        ),
        bundles = listOf(
            ProductBundle(
                "bnd-1", "Paket Morning Boost", "1 Aren Latte + 1 Almond Croissant",
                49_000, "Aren Latte + Almond Butter Croissant", listOf("p1", "p4"), true
            ),
            ProductBundle(
                "bnd-2", "Paket Lunch Hemat", "1 Nasi Goreng Spesial + 1 Iced Americano",
                64_000, "Nasi Goreng Kampung + Iced Americano", listOf("p6", "p2"), true
            )
        ),
        rawMaterials = listOf(
            RawMaterial("rm-1", "RM-001", "Biji Kopi Espresso Blend", "Gram", 5000.0, 1000.0, 220.0),
            RawMaterial("rm-2", "RM-002", "Susu UHT Full Cream", "ml", 12000.0, 2000.0, 19.0),
            RawMaterial("rm-3", "RM-003", "Gula Aren Cair Organik", "ml", 3500.0, 500.0, 35.0),
            RawMaterial("rm-4", "RM-004", "Bubuk Matcha Kyoto", "Gram", 1500.0, 300.0, 450.0),
            RawMaterial("rm-5", "RM-005", "Beras Pandan Wangi", "Gram", 15000.0, 3000.0, 16.0),
            RawMaterial("rm-6", "RM-006", "Telur Ayam Negeri", "Butir", 90.0, 20.0, 2000.0),
            RawMaterial("rm-7", "RM-007", "Bumbu Racik Nasi Goreng", "Porsi", 60.0, 15.0, 4500.0),
            RawMaterial("rm-8", "RM-008", "Cup Plastik 14oz + Lid + Sedotan", "Set", 300.0, 50.0, 1100.0)
        ),
        recipes = listOf(
            Recipe(
                "rcp-1", "p1", true,
                listOf(
                    RecipeIngredient("rm-1", 18.0),
                    RecipeIngredient("rm-2", 150.0),
                    RecipeIngredient("rm-3", 25.0),
                    RecipeIngredient("rm-8", 1.0)
                )
            ),
            Recipe(
                "rcp-2", "p2", true,
                listOf(
                    RecipeIngredient("rm-1", 18.0),
                    RecipeIngredient("rm-8", 1.0)
                )
            )
        ),
        users = listOf(
            UserAccount("u-owner", "owner", "1234", "Artur Wijaya (Owner)", "Owner", true),
            UserAccount("u-mgr", "manager", "1234", "Rina Kusuma (Manager)", "Manager", true),
            UserAccount("u-spv", "supervisor", "1234", "Dimas Pratama (SPV)", "Supervisor", true),
            UserAccount("u-ksr", "kasir", "1234", "Nadia Putri (Kasir 1)", "Cashier", true)
        ),
        classes = listOf(
            ProductClass("cls-1", "Minuman & Kopi"),
            ProductClass("cls-2", "Makanan & Pastry"),
            ProductClass("cls-3", "Retail Merchandise")
        ),
        groups = listOf(
            ProductGroup("grp-1", "cls-1", "Signature Coffee"),
            ProductGroup("grp-2", "cls-1", "Non-Coffee & Tea"),
            ProductGroup("grp-3", "cls-2", "Bakery & Croissant"),
            ProductGroup("grp-4", "cls-2", "Main Course"),
            ProductGroup("grp-5", "cls-3", "Coffee Beans & Tumbler")
        ),
        products = listOf(
            Product("p1", "BEV-001", "8991001001", "Artur Signature Aren Latte", "cls-1", "grp-1", 28_000, 8_785, 45, 10, 0.0, true, "FNB", "aren_latte", true),
            Product("p2", "BEV-002", "8991001002", "Iced Americano Single Origin", "cls-1", "grp-1", 24_000, 5_060, 50, 10, 0.0, true, "FNB", "", true),
            Product("p3", "BEV-003", "8991001003", "Kyoto Uji Matcha Latte", "cls-1", "grp-2", 32_000, 11_500, 32, 8, 10.0, true, "FNB", "matcha_latte", true),
            Product("p4", "FOD-001", "8991002001", "Almond Butter Croissant", "cls-2", "grp-3", 29_000, 10_500, 28, 6, 0.0, true, "FNB", "croissant", true),
            Product("p5", "FOD-002", "8991002002", "Truffle Beef Brioche", "cls-2", "grp-3", 45_000, 18_000, 20, 5, 0.0, true, "FNB", "", true),
            Product("p6", "FOD-003", "8991002003", "Nasi Goreng Kampung Spesial", "cls-2", "grp-4", 48_000, 9_700, 18, 5, 0.0, false, "FNB", "nasi_goreng", true)
        ),
        paymentTypes = listOf(
            PaymentType("pay-cash", "Tunai (Cash)", "cash", "1-1010", true),
            PaymentType("pay-qris", "QRIS Dinamis", "qris", "1-1020", true),
            PaymentType("pay-debit", "Kartu Debit EDC", "card", "1-1030", true),
            PaymentType("pay-credit", "Kartu Kredit EDC", "card", "1-1030", true)
        ),
        tables = listOf(
            DiningTable("TBL-01", "01", "Indoor AC", 4, "KOSONG"),
            DiningTable("TBL-02", "02", "Indoor AC", 4, "KOSONG"),
            DiningTable("TBL-03", "03", "Indoor AC", 2, "KOSONG"),
            DiningTable("TBL-04", "04", "Outdoor / Teras", 4, "KOSONG"),
            DiningTable("TBL-05", "05", "Outdoor / Teras", 6, "KOSONG"),
            DiningTable("TBL-06", "06", "VIP / Sofa", 8, "KOSONG")
        )
    )

    data class KbEntry(val keywords: List<String>, val answer: String)

    val localAiKb: List<KbEntry> = listOf(
        KbEntry(
            listOf("shift", "selisih", "laci", "modal", "buka", "tutup"),
            "Panduan Buka & Tutup Shift Kasir:\n1. Buka Shift: Ketuk tombol Shift Kasir di header atas -> masukkan Modal Awal Laci -> Mulai Shift.\n2. Tutup Shift: Ketuk Shift Kasir -> masukkan Kas Fisik Aktual sesuai uang tunai di laci.\n3. Jika Ada Selisih: Isi Catatan / Berita Acara Selisih sebelum menutup shift agar otomatis tercatat di jurnal."
        ),
        KbEntry(
            listOf("petty", "kas", "es", "galon", "pengeluaran", "keluar", "in/out", "kecil"),
            "Panduan Kas In/Out (Petty Cash Laci):\n1. Buka menu Jurnal & Akuntansi -> ketuk Kas In/Out.\n2. Pilih Pengeluaran Kas Kecil (Kas Out), pilih Akun Beban, isi nominal & keterangan (misal beli es batu/galon).\n3. Ketuk Simpan & Posting Jurnal."
        ),
        KbEntry(
            listOf("qris", "edc", "settlement", "mdr", "cair", "potongan", "bank", "piutang"),
            "Panduan Settlement QRIS & EDC:\n1. Buka menu Jurnal & Akuntansi -> ketuk Settlement QRIS/EDC.\n2. Pilih sumber piutang (QRIS / EDC), isi Total Batch Kotor & Potongan MDR Bank, lalu pilih Rekening Bank Tujuan.\n3. Ketuk Posting Jurnal Settlement."
        ),
        KbEntry(
            listOf("bom", "resep", "bahan", "baku", "stok", "hpp", "fnb", "takaran"),
            "Panduan Bahan Baku & Resep BOM:\n1. Pastikan Mode Usaha diset ke F&B atau Hybrid.\n2. Buka menu Bahan Baku & Resep BOM -> tambah stok bahan mentah -> lihat/edit resep per menu agar HPP & pemotongan stok berjalan otomatis saat transaksi selesai."
        ),
        KbEntry(
            listOf("meja", "table", "kds", "dapur", "split", "pindah", "reservasi", "booked"),
            "Panduan Denah Meja & KDS Dapur:\n1. Di menu Denah Meja F&B, ketuk meja untuk reservasi (BOOKED), buka bill dine-in, kirim ke KDS Dapur, atau pindah meja.\n2. Di layar KDS Dapur, ketuk tombol status (ANTRI -> DIMASAK -> SIAP -> SELESAI) untuk update progres pesanan real-time."
        ),
        KbEntry(
            listOf("printer", "thermal", "struk", "print", "bluetooth", "58", "80", "ip", "lisensi"),
            "Panduan Printer Thermal & Lisensi:\n1. Buka menu Pengaturan, Print & Lisensi -> pilih ukuran kertas 58mm/80mm dan mode koneksi (Bluetooth, IP TCP 9100, atau Serial).\n2. Masukkan kode lisensi di kolom Aktivasi Lisensi lalu ketuk Aktivasi."
        ),
        KbEntry(
            listOf("user", "id", "akun", "kasir", "karyawan", "staff", "tambah", "login", "pin", "password"),
            "Panduan User ID & Hak Akses RBAC:\n1. Login sebagai Owner.\n2. Buka menu User & Hak Akses RBAC -> ketuk + Tambah User.\n3. Isi Nama, Username, PIN/Password, dan pilih Role (Owner, Manager, Supervisor, Cashier).\n4. Atur matriks izin per Role di tab Hak Akses."
        )
    )
}
