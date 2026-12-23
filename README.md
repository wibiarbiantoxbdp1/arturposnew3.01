# Artur POS (Android)

Native **Kotlin + Jetpack Compose** rewrite of **Artur POS** — Modern Point of Sales, Inventory, Retail, F&B & PSAK Accounting ERP.

## Key Features
- **Login, Quick Role Access & License Gate**: Supports Owner, Manager, Supervisor, and Cashier accounts with RBAC permission matrix and license lock/activation.
- **Kasir / Front Office (POS)**: Adaptive catalog & cart (side-by-side on tablets, sticky bar + sheet on phones), search/SKU/category filters, bundles, member discounts, promos, vouchers, item notes/discounts, Hold Bill, multi-method checkout, and 58mm/80mm thermal receipt preview.
- **F&B Tables & KDS**: Floor plan management with area filters, reservations (`BOOKED`), open bills, move table, and live Kitchen Display System (`ANTRI` -> `DIMASAK` -> `SIAP` -> `SELESAI`).
- **Master Menu, BOM & Inventory**: Product CRUD, raw materials, recipes/BOM auto-deduction, multi-warehouse stocks, PO inbound, stock opname with adjustment journals, suppliers, and waste/expired logging (`5205`).
- **Shift, Accounting & Reports**: Cash drawer shifts with expected cash & variance journals, petty cash in/out, Retail/F&B/Hybrid COA presets, QRIS/EDC settlement, manual journals, PSAK P&L summary, KPI cards, and top profitable menu ranking.
- **CRM, Attendance & Admin**: Loyalty tiers/points, season promos, vouchers, staff clock-in/out, user management, RBAC matrix, store/printer settings, and dark/light mode.
- **In-App Operational Assistant ("Bantuan AI")**: Built-in offline knowledge base covering store workflows plus live sales/table/stock summary queries.

## Architecture & Persistence
- Built with **Jetpack Compose**, **Material 3**, **MVVM** (`ArturPosViewModel` + `StateFlow`), and bundled **Inter** + **JetBrains Mono** fonts.
- Offline-first local JSON persistence (`artur_pos_erp_state_v7.json`) via `kotlinx.serialization`.

## Stubs / TODOs
- **Supabase Cloud Sync & Realtime**: Currently runs offline-first on device; wire a Supabase Kotlin client or REST API if multi-device sync / QR self-order is needed.
- **Cloud LLM Proxy (`artur-ai.js`)**: Ported to the built-in offline knowledge base with live store context; wire a live AI backend (e.g., Firebase AI Logic) if open-ended cloud chat replies are desired.
- **Hardware Printers & Barcode Camera**: Thermal receipts render as printable monospaced previews; integrate Bluetooth ESC/POS SDK and CameraX/ML Kit barcode scanning for physical hardware.