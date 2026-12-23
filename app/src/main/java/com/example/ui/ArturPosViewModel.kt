package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.formatRupiah
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

class ArturPosViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StateRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(PosUiState())
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = repository.loadState()
            _uiState.update { it.copy(isLoading = false, state = loaded) }
        }
    }

    private fun uid(prefix: String): String =
        "$prefix-${UUID.randomUUID().toString().take(8)}"

    private fun persist(mutator: (ArturPosState) -> ArturPosState) {
        val next = mutator(_uiState.value.state).copy(lastUpdatedAtMs = System.currentTimeMillis())
        _uiState.update { it.copy(state = next) }
        viewModelScope.launch { repository.saveState(next) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun navigate(dest: AppNavDestination) {
        _uiState.update { it.copy(currentRoute = dest) }
    }

    fun hasPerm(permKey: String): Boolean {
        val user = _uiState.value.currentUser ?: return false
        if (user.role == "Owner") return true
        return _uiState.value.state.permissions[user.role]?.get(permKey) ?: false
    }

    // -------------------------------------------------------------------------
    // AUTH & LICENSE
    // -------------------------------------------------------------------------
    fun login(username: String, pin: String): Boolean {
        val user = _uiState.value.state.users.firstOrNull {
            it.active && it.username.equals(username.trim(), ignoreCase = true) && it.password == pin.trim()
        }
        return if (user != null) {
            _uiState.update { it.copy(currentUser = user, currentRoute = AppNavDestination.POS) }
            showToast("Selamat datang, ${user.name}")
            true
        } else {
            showToast("Username atau PIN tidak valid")
            false
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                currentUser = null,
                cart = emptyList(),
                activeTableIdForPos = null,
                activeOpenBillIdForPos = null,
                showAiSheet = false
            )
        }
    }

    fun isLicenseLocked(): Boolean {
        val lic = _uiState.value.state.license
        if (lic.status == "LIFETIME") return false
        return lic.status == "EXPIRED" || lic.expiresAtEpochMs < System.currentTimeMillis()
    }

    fun activateLicense(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 6) {
            showToast("Masukkan kode lisensi yang valid (min. 6 karakter)")
            return
        }
        val isLifetime = clean.contains("LIFE") || clean.contains("PRO")
        val isHybrid = clean.contains("HYB") || clean.contains("ENT") || isLifetime || clean.contains("TRIAL")
        persist { st ->
            st.copy(
                license = st.license.copy(
                    code = clean,
                    plan = if (isLifetime) "PRO_LIFETIME" else if (isHybrid) "HYBRID_ENTERPRISE" else "STANDARD_PRO",
                    status = if (isLifetime) "LIFETIME" else "ACTIVE",
                    expiresAtEpochMs = System.currentTimeMillis() + 365L * 86_400_000L,
                    allowHybrid = isHybrid
                )
            )
        }
        showToast("Lisensi $clean berhasil diaktifkan!")
    }

    // -------------------------------------------------------------------------
    // THEME & BUSINESS MODE
    // -------------------------------------------------------------------------
    fun toggleDarkMode() {
        persist { st -> st.copy(config = st.config.copy(darkMode = !st.config.darkMode)) }
    }

    fun setBusinessMode(mode: String) {
        val normalized = mode.uppercase()
        if (normalized == "HYBRID" && !_uiState.value.state.license.allowHybrid) {
            showToast("Mode Hybrid memerlukan lisensi Hybrid / Enterprise")
            return
        }
        persist { st ->
            val newAccounts = if (normalized == "RETAIL") SeedData.retailCoaAccounts() else SeedData.fnbCoaAccounts()
            val newTax = if (normalized == "RETAIL") 11.0 else 10.0
            val newService = if (normalized == "RETAIL") 0.0 else 5.0
            st.copy(
                config = st.config.copy(
                    businessMode = normalized,
                    defaultTaxPercent = newTax,
                    defaultServicePercent = newService,
                    printLayout = st.config.printLayout.copy(showKitchenSlip = normalized != "RETAIL")
                ),
                coaAccounts = newAccounts
            )
        }
        val label = when (normalized) {
            "HYBRID" -> "HYBRID (Ritel + F&B Corner)"
            "FNB" -> "F&B / Resto & Cafe"
            else -> "RITEL / Toko"
        }
        showToast("Mode bisnis beralih ke: $label")
    }

    // -------------------------------------------------------------------------
    // SHIFT & CASH DRAWER
    // -------------------------------------------------------------------------
    fun activeShift(): Shift? = _uiState.value.state.shifts.firstOrNull { it.status == "OPEN" }

    fun calculateExpectedCash(shift: Shift): Long {
        val st = _uiState.value.state
        val cashSales = st.transactions
            .filter { it.shiftId == shift.id && it.status == "COMPLETED" }
            .flatMap { it.payments }
            .filter { it.type == "cash" }
            .sumOf { it.amount }
        val cashChanges = st.transactions
            .filter { it.shiftId == shift.id && it.status == "COMPLETED" }
            .sumOf { it.change }
        val movementsIn = st.cashMovements
            .filter { it.shiftId == shift.id && it.type == "IN" }
            .sumOf { it.amount }
        val movementsOut = st.cashMovements
            .filter { it.shiftId == shift.id && it.type == "OUT" }
            .sumOf { it.amount }
        return shift.openingCash + cashSales - cashChanges + movementsIn - movementsOut
    }

    fun openShift(openingCash: Long) {
        val user = _uiState.value.currentUser ?: return
        if (activeShift() != null) {
            showToast("Masih ada shift yang sedang aktif")
            return
        }
        persist { st ->
            val newShift = Shift(
                id = uid("shf"),
                shiftNumber = st.shiftSequence,
                cashierId = user.id,
                cashierName = user.name,
                openingCash = max(0L, openingCash),
                expectedCash = max(0L, openingCash),
                status = "OPEN"
            )
            st.copy(
                shifts = listOf(newShift) + st.shifts,
                shiftSequence = st.shiftSequence + 1
            )
        }
        showToast("Shift dibuka dengan modal ${formatRupiah(openingCash)}")
    }

    fun addCashMovement(type: String, amount: Long, reason: String) {
        val shift = activeShift() ?: run {
            showToast("Buka shift kasir terlebih dahulu")
            return
        }
        if (amount <= 0) return
        val user = _uiState.value.currentUser
        persist { st ->
            val move = CashMovement(
                id = uid("cmv"),
                shiftId = shift.id,
                type = type,
                amount = amount,
                reason = reason.ifBlank { if (type == "IN") "Kas Masuk" else "Kas Keluar" }
            )
            val petty = PettyCashLog(
                id = uid("ptc"),
                type = type,
                accountCode = st.coaMapping.pettyCashExpenseAccount,
                amount = amount,
                note = move.reason,
                cashierName = user?.name ?: "Kasir"
            )
            val journal = JournalEntry(
                id = uid("jrn"),
                ref = "JRN-PCS-${System.currentTimeMillis() % 100000}",
                description = "Kas ${if (type == "IN") "Masuk" else "Keluar"} Shift #${shift.shiftNumber}: ${move.reason}",
                entries = if (type == "IN") listOf(
                    JournalLine(st.coaMapping.cashAccount, "Kas Laci Kasir", debit = amount),
                    JournalLine(st.coaMapping.ownerEquityAccount, "Modal / Kas Masuk", credit = amount)
                ) else listOf(
                    JournalLine(st.coaMapping.pettyCashExpenseAccount, "Beban Operasional / Petty Cash", debit = amount),
                    JournalLine(st.coaMapping.cashAccount, "Kas Laci Kasir", credit = amount)
                )
            )
            st.copy(
                cashMovements = listOf(move) + st.cashMovements,
                pettyCashLogs = listOf(petty) + st.pettyCashLogs,
                journalEntries = listOf(journal) + st.journalEntries
            )
        }
        showToast("Kas ${if (type == "IN") "Masuk" else "Keluar"} ${formatRupiah(amount)} tercatat")
    }

    fun closeShift(actualCash: Long, note: String) {
        val shift = activeShift() ?: return
        val expected = calculateExpectedCash(shift)
        val diff = actualCash - expected
        persist { st ->
            val updatedShifts = st.shifts.map {
                if (it.id == shift.id) it.copy(
                    closedAtMs = System.currentTimeMillis(),
                    actualCash = actualCash,
                    expectedCash = expected,
                    difference = diff,
                    closingNote = note,
                    status = "CLOSED"
                ) else it
            }
            val updatedJournals = if (diff != 0L) {
                val absDiff = kotlin.math.abs(diff)
                val entry = JournalEntry(
                    id = uid("jrn"),
                    ref = "JRN-SHF-${shift.shiftNumber}",
                    description = "Selisih Kas Closing Shift #${shift.shiftNumber}: ${note.ifBlank { "Audit Kasir" }}",
                    entries = if (diff < 0) listOf(
                        JournalLine(st.coaMapping.cashVarianceAccount, "Selisih Kasir (Over/Short)", debit = absDiff),
                        JournalLine(st.coaMapping.cashAccount, "Kas Laci Kasir", credit = absDiff)
                    ) else listOf(
                        JournalLine(st.coaMapping.cashAccount, "Kas Laci Kasir", debit = absDiff),
                        JournalLine(st.coaMapping.cashVarianceAccount, "Selisih Kasir (Over/Short)", credit = absDiff)
                    )
                )
                listOf(entry) + st.journalEntries
            } else st.journalEntries

            st.copy(shifts = updatedShifts, journalEntries = updatedJournals)
        }
        showToast("Shift #${shift.shiftNumber} ditutup! Selisih: ${formatRupiah(diff)}")
    }

    // -------------------------------------------------------------------------
    // POS CART & CHECKOUT
    // -------------------------------------------------------------------------
    fun updatePosSearch(query: String) {
        _uiState.update { it.copy(posSearchQuery = query) }
    }

    fun selectPosClass(classId: String) {
        _uiState.update { it.copy(posSelectedClassId = classId) }
    }

    fun addProductToCart(product: Product) {
        if (!product.active) return
        _uiState.update { ui ->
            val existing = ui.cart.firstOrNull { it.productId == product.id }
            val updated = if (existing != null) {
                ui.cart.map {
                    if (it.productId == product.id) it.copy(qty = it.qty + 1) else it
                }
            } else {
                ui.cart + CartItem(
                    productId = product.id,
                    sku = product.sku,
                    name = product.name,
                    price = product.price,
                    cost = product.cost,
                    qty = 1,
                    promoPercent = product.promoPercent,
                    division = product.division,
                    isTaxable = product.isTaxable
                )
            }
            ui.copy(cart = updated)
        }
    }

    fun addBundleToCart(bundle: ProductBundle) {
        val products = _uiState.value.state.products
        _uiState.update { ui ->
            val item = CartItem(
                productId = bundle.id,
                sku = "BND-${bundle.id.takeLast(3).uppercase()}",
                name = bundle.name,
                price = bundle.price,
                cost = bundle.productIds.mapNotNull { pid -> products.firstOrNull { it.id == pid }?.cost }.sum(),
                qty = 1,
                note = bundle.itemsSummary,
                division = "FNB",
                isTaxable = true
            )
            ui.copy(cart = ui.cart + item)
        }
        showToast("${bundle.name} ditambahkan ke keranjang")
    }

    fun updateCartQty(index: Int, delta: Int) {
        _uiState.update { ui ->
            val list = ui.cart.toMutableList()
            if (index !in list.indices) return@update ui
            val item = list[index]
            val newQty = item.qty + delta
            if (newQty <= 0) list.removeAt(index) else list[index] = item.copy(qty = newQty)
            ui.copy(cart = list)
        }
    }

    fun updateCartItemDetails(index: Int, note: String, manualDiscountPercent: Double) {
        _uiState.update { ui ->
            val list = ui.cart.toMutableList()
            if (index !in list.indices) return@update ui
            list[index] = list[index].copy(
                note = note.trim(),
                manualDiscountPercent = manualDiscountPercent.coerceIn(0.0, 100.0)
            )
            ui.copy(cart = list)
        }
    }

    fun selectMember(memberId: String?) {
        val member = _uiState.value.state.members.firstOrNull { it.id == memberId }
        _uiState.update {
            it.copy(
                selectedMemberId = member?.id,
                cartCustomerName = member?.name ?: "Walk-in Customer",
                redeemPointsUsed = 0
            )
        }
    }

    fun selectPromo(promoId: String?) {
        _uiState.update { it.copy(selectedPromoId = promoId) }
    }

    fun selectVoucher(voucherId: String?) {
        _uiState.update { it.copy(selectedVoucherId = voucherId) }
    }

    fun setRedeemPoints(points: Int) {
        val member = _uiState.value.state.members.firstOrNull { it.id == _uiState.value.selectedMemberId }
        val capped = points.coerceIn(0, member?.points ?: 0)
        _uiState.update { it.copy(redeemPointsUsed = capped) }
    }

    fun setManualTxDiscount(percent: Double) {
        _uiState.update { it.copy(manualTxDiscountPercent = percent.coerceIn(0.0, 100.0)) }
    }

    fun clearCart() {
        _uiState.update {
            it.copy(
                cart = emptyList(),
                cartCustomerName = "Walk-in Customer",
                selectedMemberId = null,
                selectedPromoId = null,
                selectedVoucherId = null,
                redeemPointsUsed = 0,
                manualTxDiscountPercent = 0.0,
                activeTableIdForPos = null,
                activeOpenBillIdForPos = null
            )
        }
    }

    fun calculateCartTotals(ui: PosUiState = _uiState.value): CartTotals {
        val st = ui.state
        var subtotal = 0L
        var totalItemDisc = 0L
        var taxableBase = 0L
        var eligiblePromoSub = 0L

        val promo = st.seasonPromos.firstOrNull { it.id == ui.selectedPromoId && it.active }
        val voucher = st.vouchers.firstOrNull { it.id == ui.selectedVoucherId && it.active && it.usedCount < it.quota }

        ui.cart.forEach { item ->
            val gross = item.price * item.qty
            subtotal += gross
            val effDisc = max(item.promoPercent, item.manualDiscountPercent)
            val discVal = (gross * effDisc / 100.0).roundToLong()
            totalItemDisc += discVal
            val netItem = max(0L, gross - discVal)
            if (item.isTaxable) taxableBase += netItem

            if (promo != null) {
                val prod = st.products.firstOrNull { it.id == item.productId }
                val match = when (promo.scopeType) {
                    "CLASS" -> prod?.classId == promo.targetId
                    "GROUP" -> prod?.groupId == promo.targetId
                    "ITEM" -> prod?.id == promo.targetId
                    else -> true
                }
                if (match) eligiblePromoSub += netItem
            }
        }

        val afterItemDisc = max(0L, subtotal - totalItemDisc)
        val member = st.members.firstOrNull { it.id == ui.selectedMemberId }
        val tier = member?.let { m -> st.memberTiers.firstOrNull { it.id == m.tierId } }
        val memberDiscount = if (tier != null && tier.discountPercent > 0) {
            (afterItemDisc * tier.discountPercent / 100.0).roundToLong()
        } else 0L

        val promoDisc = if (promo != null && afterItemDisc >= promo.minPurchase && eligiblePromoSub > 0) {
            (eligiblePromoSub * promo.discountPercent / 100.0).roundToLong()
        } else 0L

        val voucherDisc = if (voucher != null && afterItemDisc >= voucher.minPurchase) {
            val raw = if (voucher.type == "PERCENT") (afterItemDisc * voucher.value / 100.0).roundToLong()
            else voucher.value.roundToLong()
            if (voucher.maxDiscount > 0) min(raw, voucher.maxDiscount) else raw
        } else 0L

        val manualTxDisc = (afterItemDisc * ui.manualTxDiscountPercent / 100.0).roundToLong()
        val combinedTxDisc = min(max(0L, afterItemDisc - memberDiscount), promoDisc + voucherDisc + manualTxDisc)
        val pointsDiscount = min(max(0L, afterItemDisc - memberDiscount - combinedTxDisc), ui.redeemPointsUsed * 100L)

        val netSales = max(0L, afterItemDisc - memberDiscount - combinedTxDisc - pointsDiscount)
        val taxableRatio = if (afterItemDisc > 0) taxableBase.toDouble() / afterItemDisc.toDouble() else 1.0
        val netTaxableSales = (netSales * taxableRatio).roundToLong()
        val serviceFee = (netSales * st.config.defaultServicePercent / 100.0).roundToLong()
        val taxFee = ((netTaxableSales + (serviceFee * taxableRatio).roundToLong()) * st.config.defaultTaxPercent / 100.0).roundToLong()
        val grandTotal = netSales + serviceFee + taxFee

        return CartTotals(
            subtotal = subtotal,
            totalItemDiscount = totalItemDisc,
            memberDiscount = memberDiscount,
            promoOrVoucherDiscount = promoDisc + voucherDisc,
            manualTxDiscount = manualTxDisc,
            txDiscount = combinedTxDisc,
            pointsDiscount = pointsDiscount,
            netSales = netSales,
            serviceFee = serviceFee,
            taxFee = taxFee,
            grandTotal = grandTotal
        )
    }

    fun holdCurrentBill(label: String) {
        val ui = _uiState.value
        if (ui.cart.isEmpty()) return
        persist { st ->
            val held = HeldBill(
                id = uid("hld"),
                label = label.ifBlank { "Hold #${st.heldBills.size + 1}" },
                customerName = ui.cartCustomerName,
                memberId = ui.selectedMemberId,
                tableId = ui.activeTableIdForPos,
                items = ui.cart
            )
            st.copy(heldBills = listOf(held) + st.heldBills)
        }
        clearCart()
        showToast("Bill ditahan (Hold Bill tersimpan)")
    }

    fun recallHeldBill(heldId: String) {
        val held = _uiState.value.state.heldBills.firstOrNull { it.id == heldId } ?: return
        persist { st -> st.copy(heldBills = st.heldBills.filterNot { it.id == heldId }) }
        _uiState.update {
            it.copy(
                cart = held.items,
                cartCustomerName = held.customerName,
                selectedMemberId = held.memberId,
                activeTableIdForPos = held.tableId,
                currentRoute = AppNavDestination.POS
            )
        }
        showToast("Bill '${held.label}' dimuat kembali ke kasir")
    }

    fun completeCheckout(payments: List<PaymentEntry>) {
        val ui = _uiState.value
        val user = ui.currentUser ?: return
        if (ui.cart.isEmpty()) {
            showToast("Keranjang masih kosong")
            return
        }
        val shift = activeShift()
        if (ui.state.config.requireOpenShift && shift == null) {
            showToast("Buka Shift Kasir terlebih dahulu sebelum pembayaran")
            navigate(AppNavDestination.SHIFT)
            return
        }

        val totals = calculateCartTotals(ui)
        val totalPaid = payments.sumOf { it.amount }
        if (totalPaid < totals.grandTotal) {
            showToast("Total bayar masih kurang ${formatRupiah(totals.grandTotal - totalPaid)}")
            return
        }
        val change = max(0L, totalPaid - totals.grandTotal)

        val st = ui.state
        val billNo = "${st.config.billPrefix}-${st.billSequence.toString().padStart(4, '0')}"
        val queueNo = "${st.config.queuePrefix}-${st.queueSequence.toString().padStart(3, '0')}"
        val tableNum = ui.activeTableIdForPos?.let { tid -> st.tables.firstOrNull { it.id == tid }?.tableNumber }

        // Deduct product stock + BOM raw materials
        val updatedRaw = st.rawMaterials.associateBy { it.id }.toMutableMap()
        val updatedProducts = st.products.associateBy { it.id }.toMutableMap()
        var totalCogs = 0L
        var fnbCogs = 0L
        var retailCogs = 0L
        var fnbGross = 0L
        var retailGross = 0L
        val newMovements = mutableListOf<StockMovement>()

        ui.cart.forEach { item ->
            val prod = updatedProducts[item.productId]
            val lineGross = item.price * item.qty
            if (item.division == "FNB") fnbGross += lineGross else retailGross += lineGross

            if (prod != null) {
                updatedProducts[prod.id] = prod.copy(stock = max(0, prod.stock - item.qty))
                newMovements += StockMovement(
                    id = uid("mov"),
                    productId = prod.id,
                    productName = prod.name,
                    type = "SALE",
                    qtyDelta = -item.qty,
                    unitCost = prod.cost,
                    note = billNo
                )
            }

            val recipe = st.recipes.firstOrNull { it.productId == item.productId && it.autoDeductOnSale }
            var lineCost = 0L
            if (recipe != null) {
                recipe.ingredients.forEach { ing ->
                    val rm = updatedRaw[ing.rawMaterialId]
                    if (rm != null) {
                        val used = ing.qty * item.qty
                        updatedRaw[rm.id] = rm.copy(stock = max(0.0, rm.stock - used))
                        lineCost += (used * rm.costPerUnit).roundToLong()
                    }
                }
            }
            val effCost = if (lineCost > 0) lineCost else item.cost * item.qty
            totalCogs += effCost
            if (item.division == "FNB") fnbCogs += effCost else retailCogs += effCost
        }

        // Update voucher quota
        val updatedVouchers = st.vouchers.map {
            if (it.id == ui.selectedVoucherId) it.copy(usedCount = it.usedCount + 1) else it
        }

        // Update member spend, points & tier
        val updatedMembers = st.members.map { m ->
            if (m.id == ui.selectedMemberId) {
                val newSpend = m.totalSpend + totals.grandTotal
                val currentTier = st.memberTiers.firstOrNull { it.id == m.tierId }
                val earnedPts = ((totals.grandTotal / 1000.0) * (currentTier?.pointMultiplier ?: 1.0)).toInt()
                val newPts = max(0, m.points - ui.redeemPointsUsed + earnedPts)
                val nextTier = st.memberTiers.sortedByDescending { it.minSpend }.firstOrNull { newSpend >= it.minSpend }
                m.copy(
                    totalSpend = newSpend,
                    points = newPts,
                    visitCount = m.visitCount + 1,
                    tierId = nextTier?.id ?: m.tierId
                )
            } else m
        }

        val tx = Transaction(
            id = uid("tx"),
            billNumber = billNo,
            queueNumber = queueNo,
            shiftId = shift?.id,
            cashierId = user.id,
            cashierName = user.name,
            customerName = ui.cartCustomerName,
            memberId = ui.selectedMemberId,
            tableNumber = tableNum,
            items = ui.cart,
            subtotal = totals.subtotal,
            totalItemDiscount = totals.totalItemDiscount,
            memberDiscount = totals.memberDiscount,
            txDiscount = totals.txDiscount,
            pointsRedeemedDiscount = totals.pointsDiscount,
            serviceFee = totals.serviceFee,
            taxFee = totals.taxFee,
            grandTotal = totals.grandTotal,
            totalCogs = totalCogs,
            totalPaid = totalPaid,
            change = change,
            payments = payments,
            status = "COMPLETED"
        )

        // Build perpetual double-entry journal (Hybrid Ritel + F&B)
        val lines = mutableListOf<JournalLine>()
        payments.forEach { p ->
            val effAmt = if (p.type == "cash") max(0L, p.amount - change) else p.amount
            if (effAmt > 0) {
                val code = when (p.type) {
                    "cash" -> st.coaMapping.cashAccount
                    "qris" -> st.coaMapping.qrisAccount
                    else -> st.coaMapping.cardAccount
                }
                lines += JournalLine(code, p.methodName, debit = effAmt)
            }
        }
        val totalDisc = totals.totalItemDiscount + totals.memberDiscount + totals.txDiscount + totals.pointsDiscount
        if (totalDisc > 0) lines += JournalLine(st.coaMapping.salesDiscountAccount, "Diskon & Promo Penjualan", debit = totalDisc)

        val targetRev = totals.netSales + totalDisc
        val grossTotal = retailGross + fnbGross
        val retailRev = if (grossTotal > 0) (targetRev * retailGross / grossTotal.toDouble()).roundToLong() else 0L
        val fnbRev = max(0L, targetRev - retailRev)
        if (retailRev > 0) lines += JournalLine("4-4100", "Pendapatan Penjualan Ritel", credit = retailRev)
        if (fnbRev > 0) lines += JournalLine("4-4100", "Pendapatan Penjualan F&B", credit = fnbRev)
        if (totals.taxFee > 0) lines += JournalLine(st.coaMapping.taxPayableAccount, "Utang Pajak PB1 / PPN", credit = totals.taxFee)
        if (totals.serviceFee > 0) lines += JournalLine(st.coaMapping.serviceChargePayableAccount, "Utang Service Charge", credit = totals.serviceFee)
        if (retailCogs > 0) {
            lines += JournalLine(st.coaMapping.cogsAccount, "HPP Barang Dagang Ritel", debit = retailCogs)
            lines += JournalLine(st.coaMapping.inventoryAccount, "Persediaan Barang Dagang", credit = retailCogs)
        }
        if (fnbCogs > 0) {
            lines += JournalLine(st.coaMapping.cogsAccount, "HPP Makanan & Minuman F&B", debit = fnbCogs)
            lines += JournalLine(st.coaMapping.rawMaterialInventoryAccount, "Persediaan Bahan Baku F&B", credit = fnbCogs)
        }

        val journal = JournalEntry(
            id = uid("jrn"),
            ref = "JRN-$billNo",
            txId = tx.id,
            description = "Penjualan ${if (tableNum != null) "Meja $tableNum " else ""}($billNo) — ${payments.joinToString { it.methodName }}",
            entries = lines
        )

        // If F&B table order, create KDS ticket if not already sent & clear table
        val updatedTables = if (ui.activeTableIdForPos != null) {
            st.tables.map {
                if (it.id == ui.activeTableIdForPos) it.copy(
                    status = "KOSONG",
                    activeBillId = null,
                    reservationName = "",
                    reservationTime = "",
                    reservationPhone = "",
                    updatedAtMs = System.currentTimeMillis()
                ) else it
            }
        } else st.tables

        val updatedOpenBills = if (ui.activeOpenBillIdForPos != null) {
            st.openBills.map { if (it.id == ui.activeOpenBillIdForPos) it.copy(status = "PAID") else it }
        } else st.openBills

        val newKds = if (st.config.businessMode != "RETAIL" && ui.activeOpenBillIdForPos == null) {
            val fnbItems = ui.cart.filter { it.division == "FNB" }
            if (fnbItems.isNotEmpty()) {
                listOf(
                    KdsOrder(
                        id = uid("kds"),
                        billId = tx.id,
                        tableNumber = tableNum ?: queueNo,
                        customerName = ui.cartCustomerName,
                        items = fnbItems,
                        status = "ANTRI"
                    )
                ) + st.kdsOrders
            } else st.kdsOrders
        } else st.kdsOrders

        persist { cur ->
            cur.copy(
                products = updatedProducts.values.toList(),
                rawMaterials = updatedRaw.values.toList(),
                vouchers = updatedVouchers,
                members = updatedMembers,
                transactions = listOf(tx) + cur.transactions,
                stockMovements = newMovements + cur.stockMovements,
                journalEntries = listOf(journal) + cur.journalEntries,
                tables = updatedTables,
                openBills = updatedOpenBills,
                kdsOrders = newKds,
                billSequence = cur.billSequence + 1,
                queueSequence = cur.queueSequence + 1
            )
        }

        _uiState.update {
            it.copy(
                cart = emptyList(),
                cartCustomerName = "Walk-in Customer",
                selectedMemberId = null,
                selectedPromoId = null,
                selectedVoucherId = null,
                redeemPointsUsed = 0,
                manualTxDiscountPercent = 0.0,
                activeTableIdForPos = null,
                activeOpenBillIdForPos = null,
                lastCompletedReceipt = tx,
                showReceiptDialog = true,
                shouldAutoPrintReceipt = st.config.printerAutoPrintOnCheckout
            )
        }
        showToast("Bill $billNo selesai! Kembalian ${formatRupiah(change)}")
    }

    fun consumeAutoPrintReceipt() {
        _uiState.update { it.copy(shouldAutoPrintReceipt = false) }
    }

    fun dismissReceiptDialog() {
        _uiState.update { it.copy(showReceiptDialog = false, shouldAutoPrintReceipt = false) }
    }

    fun previewReceipt(tx: Transaction) {
        _uiState.update { it.copy(lastCompletedReceipt = tx, showReceiptDialog = true, shouldAutoPrintReceipt = false) }
    }

    fun voidTransaction(txId: String, reason: String) {
        persist { st ->
            val tx = st.transactions.firstOrNull { it.id == txId } ?: return@persist st
            val updatedTx = st.transactions.map {
                if (it.id == txId) it.copy(status = "VOIDED", voidReason = reason) else it
            }
            val revMap = tx.items.associate { it.productId to it.qty }
            val updatedProducts = st.products.map { p ->
                val add = revMap[p.id] ?: 0
                if (add > 0) p.copy(stock = p.stock + add) else p
            }
            val journal = JournalEntry(
                id = uid("jrn"),
                ref = "JRN-VOID-${tx.billNumber}",
                txId = tx.id,
                description = "Void / Retur Bill ${tx.billNumber}: ${reason.ifBlank { "Pembatalan Kasir" }}",
                entries = listOf(
                    JournalLine(st.coaMapping.salesReturnAccount, "Retur / Void Penjualan", debit = tx.grandTotal),
                    JournalLine(st.coaMapping.cashAccount, "Pengembalian Kas / Piutang", credit = tx.grandTotal)
                )
            )
            st.copy(
                transactions = updatedTx,
                products = updatedProducts,
                journalEntries = listOf(journal) + st.journalEntries
            )
        }
        showToast("Transaksi dibatalkan (Void) & stok dikembalikan")
    }

    // -------------------------------------------------------------------------
    // F&B TABLES & KDS
    // -------------------------------------------------------------------------
    fun addTable(number: String, area: String, capacity: Int) {
        if (number.isBlank()) return
        persist { st ->
            val tbl = DiningTable(
                id = uid("tbl"),
                tableNumber = number.trim(),
                areaName = area.ifBlank { "Indoor AC" },
                capacity = max(1, capacity),
                status = "KOSONG"
            )
            st.copy(tables = st.tables + tbl)
        }
        showToast("Meja $number ditambahkan")
    }

    fun reserveTable(tableId: String, guestName: String, time: String, phone: String) {
        persist { st ->
            st.copy(
                tables = st.tables.map {
                    if (it.id == tableId) it.copy(
                        status = "BOOKED",
                        reservationName = guestName,
                        reservationTime = time,
                        reservationPhone = phone,
                        updatedAtMs = System.currentTimeMillis()
                    ) else it
                }
            )
        }
        showToast("Reservasi meja disimpan")
    }

    fun clearTableStatus(tableId: String) {
        persist { st ->
            st.copy(
                tables = st.tables.map {
                    if (it.id == tableId) it.copy(
                        status = "KOSONG",
                        activeBillId = null,
                        reservationName = "",
                        reservationTime = "",
                        reservationPhone = "",
                        updatedAtMs = System.currentTimeMillis()
                    ) else it
                }
            )
        }
        showToast("Status meja direset menjadi KOSONG")
    }

    fun commitCartToTable(tableId: String) {
        val ui = _uiState.value
        val tbl = ui.state.tables.firstOrNull { it.id == tableId } ?: return
        if (ui.cart.isEmpty()) {
            // Just open existing bill if present
            val existing = ui.state.openBills.firstOrNull { it.tableId == tableId && it.status == "OPEN" }
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        cart = existing.items,
                        cartCustomerName = existing.customerName,
                        activeTableIdForPos = tbl.id,
                        activeOpenBillIdForPos = existing.id,
                        currentRoute = AppNavDestination.POS
                    )
                }
                showToast("Open bill Meja ${tbl.tableNumber} dimuat ke kasir")
            } else {
                _uiState.update {
                    it.copy(
                        activeTableIdForPos = tbl.id,
                        cartCustomerName = "Meja ${tbl.tableNumber}",
                        currentRoute = AppNavDestination.POS
                    )
                }
                showToast("Siap input pesanan untuk Meja ${tbl.tableNumber}")
            }
            return
        }

        val billId = tbl.activeBillId ?: uid("bill")
        persist { st ->
            val existing = st.openBills.firstOrNull { it.id == billId && it.status == "OPEN" }
            val updatedBills = if (existing != null) {
                st.openBills.map { if (it.id == billId) it.copy(items = ui.cart) else it }
            } else {
                listOf(
                    OpenBill(
                        id = billId,
                        tableId = tbl.id,
                        tableNumber = tbl.tableNumber,
                        customerName = ui.cartCustomerName.ifBlank { "Meja ${tbl.tableNumber}" },
                        items = ui.cart,
                        source = "POS",
                        status = "OPEN"
                    )
                ) + st.openBills
            }
            val updatedTables = st.tables.map {
                if (it.id == tbl.id) it.copy(
                    status = "TERISI",
                    activeBillId = billId,
                    reservationName = "",
                    updatedAtMs = System.currentTimeMillis()
                ) else it
            }
            val kdsTicket = KdsOrder(
                id = uid("kds"),
                billId = billId,
                tableNumber = tbl.tableNumber,
                customerName = ui.cartCustomerName,
                items = ui.cart,
                status = "ANTRI"
            )
            st.copy(
                openBills = updatedBills,
                tables = updatedTables,
                kdsOrders = listOf(kdsTicket) + st.kdsOrders
            )
        }
        clearCart()
        showToast("Pesanan Meja ${tbl.tableNumber} disimpan & dikirim ke KDS Dapur!")
    }

    fun moveTable(fromTableId: String, toTableId: String) {
        if (fromTableId == toTableId) return
        persist { st ->
            val from = st.tables.firstOrNull { it.id == fromTableId } ?: return@persist st
            val to = st.tables.firstOrNull { it.id == toTableId } ?: return@persist st
            val billId = from.activeBillId ?: return@persist st
            val updatedBills = st.openBills.map {
                if (it.id == billId) it.copy(tableId = to.id, tableNumber = to.tableNumber) else it
            }
            val updatedTables = st.tables.map {
                when (it.id) {
                    from.id -> it.copy(status = "KOSONG", activeBillId = null, updatedAtMs = System.currentTimeMillis())
                    to.id -> it.copy(status = "TERISI", activeBillId = billId, updatedAtMs = System.currentTimeMillis())
                    else -> it
                }
            }
            st.copy(tables = updatedTables, openBills = updatedBills)
        }
        showToast("Meja berhasil dipindahkan")
    }

    fun markTableWaitingBill(tableId: String) {
        persist { st ->
            st.copy(tables = st.tables.map {
                if (it.id == tableId) it.copy(status = "MENUNGGU_BILL", updatedAtMs = System.currentTimeMillis()) else it
            })
        }
        showToast("Meja ditandai menunggu bill")
    }

    fun scanBarcodeToCart(rawCode: String): Boolean {
        val query = rawCode.trim()
        if (query.isBlank()) return false
        val matched = _uiState.value.state.products.firstOrNull { p ->
            p.active && (
                (p.barcode.isNotBlank() && p.barcode.equals(query, ignoreCase = true)) ||
                    p.sku.equals(query, ignoreCase = true) ||
                    p.id.equals(query, ignoreCase = true)
                )
        }
        return if (matched != null) {
            addProductToCart(matched)
            showToast("Scan sukses: ${matched.name} (+1)")
            true
        } else {
            updatePosSearch(query)
            showToast("Barcode '$query' belum terdaftar di katalog")
            false
        }
    }

    fun submitQrSelfOrder(tableId: String, customerName: String, items: List<CartItem>) {
        if (items.isEmpty()) return
        val tbl = _uiState.value.state.tables.firstOrNull { it.id == tableId } ?: return
        val billId = tbl.activeBillId ?: uid("bill")
        persist { st ->
            val existing = st.openBills.firstOrNull { it.id == billId && it.status == "OPEN" }
            val updatedBills = if (existing != null) {
                st.openBills.map {
                    if (it.id == billId) it.copy(
                        items = it.items + items,
                        customerName = customerName.ifBlank { it.customerName },
                        source = "QR_SELF_ORDER"
                    ) else it
                }
            } else {
                listOf(
                    OpenBill(
                        id = billId,
                        tableId = tbl.id,
                        tableNumber = tbl.tableNumber,
                        customerName = customerName.ifBlank { "Tamu Meja ${tbl.tableNumber}" },
                        items = items,
                        source = "QR_SELF_ORDER",
                        status = "OPEN"
                    )
                ) + st.openBills
            }
            val updatedTables = st.tables.map {
                if (it.id == tbl.id) it.copy(
                    status = "TERISI",
                    activeBillId = billId,
                    updatedAtMs = System.currentTimeMillis()
                ) else it
            }
            val kdsTicket = KdsOrder(
                id = uid("kds"),
                billId = billId,
                tableNumber = tbl.tableNumber,
                customerName = "${customerName.ifBlank { "Tamu" }} (QR)",
                items = items,
                status = "ANTRI"
            )
            st.copy(
                openBills = updatedBills,
                tables = updatedTables,
                kdsOrders = listOf(kdsTicket) + st.kdsOrders
            )
        }
        showToast("QR Self-Order Meja ${tbl.tableNumber} masuk ke KDS Dapur & Open Bill!")
    }

    fun advanceKdsStatus(orderId: String) {
        persist { st ->
            st.copy(
                kdsOrders = st.kdsOrders.map { o ->
                    if (o.id == orderId) {
                        val next = when (o.status) {
                            "ANTRI" -> "DIMASAK"
                            "DIMASAK" -> "SIAP"
                            else -> "SELESAI"
                        }
                        o.copy(status = next)
                    } else o
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // CATALOG, BOM & INVENTORY
    // -------------------------------------------------------------------------
    fun saveProduct(product: Product) {
        persist { st ->
            val exists = st.products.any { it.id == product.id }
            val updated = if (exists) st.products.map { if (it.id == product.id) product else it }
            else listOf(product) + st.products
            val whStock = st.warehouseStocks.toMutableMap()
            if (!whStock.containsKey(product.id)) {
                whStock[product.id] = mapOf("wh-main" to product.stock, "wh-back" to 0)
            }
            st.copy(products = updated, warehouseStocks = whStock)
        }
        showToast("Menu '${product.name}' tersimpan")
    }

    fun saveRawMaterial(material: RawMaterial) {
        persist { st ->
            val exists = st.rawMaterials.any { it.id == material.id }
            val updated = if (exists) st.rawMaterials.map { if (it.id == material.id) material else it }
            else listOf(material) + st.rawMaterials
            st.copy(rawMaterials = updated)
        }
        showToast("Bahan baku '${material.name}' tersimpan")
    }

    fun adjustStockOpname(productId: String, actualStock: Int, note: String) {
        persist { st ->
            val prod = st.products.firstOrNull { it.id == productId } ?: return@persist st
            val diff = actualStock - prod.stock
            val updatedProducts = st.products.map { if (it.id == productId) it.copy(stock = max(0, actualStock)) else it }
            val mov = StockMovement(
                id = uid("mov"),
                productId = prod.id,
                productName = prod.name,
                type = "OPNAME",
                qtyDelta = diff,
                unitCost = prod.cost,
                note = note.ifBlank { "Stock Opname Fisik" }
            )
            val journals = if (diff != 0) {
                val amt = kotlin.math.abs(diff) * prod.cost
                val invCode = if (prod.division == "FNB") st.coaMapping.rawMaterialInventoryAccount else st.coaMapping.inventoryAccount
                val lines = if (diff < 0) listOf(
                    JournalLine(st.coaMapping.shrinkageExpenseAccount, "Beban Selisih Opname / Waste", debit = amt),
                    JournalLine(invCode, "Persediaan", credit = amt)
                ) else listOf(
                    JournalLine(invCode, "Persediaan", debit = amt),
                    JournalLine(st.coaMapping.shrinkageExpenseAccount, "Penyesuaian Lebih Opname", credit = amt)
                )
                listOf(JournalEntry(uid("jrn"), "JRN-OPN-${System.currentTimeMillis() % 10000}", description = "Opname ${prod.name} ($diff)", entries = lines)) + st.journalEntries
            } else st.journalEntries

            st.copy(
                products = updatedProducts,
                stockMovements = listOf(mov) + st.stockMovements,
                journalEntries = journals
            )
        }
        showToast("Stock Opname diperbarui & jurnal penyesuaian diposting")
    }

    fun receiveInboundStock(productId: String, qty: Int, supplierName: String) {
        if (qty <= 0) return
        persist { st ->
            val prod = st.products.firstOrNull { it.id == productId } ?: return@persist st
            val updatedProducts = st.products.map { if (it.id == productId) it.copy(stock = it.stock + qty) else it }
            val mov = StockMovement(
                id = uid("mov"),
                productId = prod.id,
                productName = prod.name,
                type = "IN",
                qtyDelta = qty,
                unitCost = prod.cost,
                note = "PO dari $supplierName"
            )
            val amt = qty * prod.cost
            val journal = JournalEntry(
                id = uid("jrn"),
                ref = "JRN-PO-${System.currentTimeMillis() % 10000}",
                description = "Penerimaan PO ${prod.name} x$qty ($supplierName)",
                entries = listOf(
                    JournalLine(st.coaMapping.inventoryAccount, "Persediaan Barang", debit = amt),
                    JournalLine(st.coaMapping.accountsPayableAccount, "Utang Usaha Supplier", credit = amt)
                )
            )
            st.copy(
                products = updatedProducts,
                stockMovements = listOf(mov) + st.stockMovements,
                journalEntries = listOf(journal) + st.journalEntries
            )
        }
        showToast("Stok masuk +$qty berhasil dicatat")
    }

    fun logWasteItem(productId: String, qty: Int, reason: String) {
        if (qty <= 0) return
        persist { st ->
            val prod = st.products.firstOrNull { it.id == productId } ?: return@persist st
            val totalCost = prod.cost * qty
            val waste = WasteLog(
                id = uid("wst"),
                ref = "WST-${System.currentTimeMillis() % 10000}",
                productId = prod.id,
                itemName = prod.name,
                qty = qty,
                unitCost = prod.cost,
                totalCost = totalCost,
                division = prod.division,
                reason = reason.ifBlank { "Expired / Rusak" }
            )
            val journal = JournalEntry(
                id = uid("jrn"),
                ref = waste.ref,
                description = "Food Waste / Expired: ${prod.name} x$qty — ${waste.reason}",
                entries = listOf(
                    JournalLine("5205", "Beban Food Waste / Spoilage", debit = totalCost),
                    JournalLine(st.coaMapping.inventoryAccount, "Persediaan", credit = totalCost)
                )
            )
            st.copy(
                products = st.products.map { if (it.id == productId) it.copy(stock = max(0, it.stock - qty)) else it },
                wasteLogs = listOf(waste) + st.wasteLogs,
                journalEntries = listOf(journal) + st.journalEntries
            )
        }
        showToast("Barang waste/expired dicatat ke beban 5205")
    }

    fun transferStock(productId: String, fromWh: String, toWh: String, qty: Int) {
        if (qty <= 0 || fromWh == toWh) return
        persist { st ->
            val prod = st.products.firstOrNull { it.id == productId } ?: return@persist st
            val map = st.warehouseStocks.toMutableMap()
            val curProdMap = (map[productId] ?: mapOf("wh-main" to prod.stock, "wh-back" to 0)).toMutableMap()
            val available = curProdMap[fromWh] ?: 0
            val moveQty = min(qty, available)
            if (moveQty <= 0) return@persist st
            curProdMap[fromWh] = available - moveQty
            curProdMap[toWh] = (curProdMap[toWh] ?: 0) + moveQty
            map[productId] = curProdMap
            val tr = StockTransfer(uid("trf"), prod.id, prod.name, fromWh, toWh, moveQty)
            st.copy(warehouseStocks = map, stockTransfers = listOf(tr) + st.stockTransfers)
        }
        showToast("Mutasi antar gudang berhasil diproses")
    }

    fun addSupplier(name: String, phone: String, category: String, terms: String) {
        if (name.isBlank()) return
        persist { st ->
            val sup = Supplier(
                id = uid("sup"),
                code = "SUP-${(st.suppliers.size + 1).toString().padStart(3, '0')}",
                name = name.trim(),
                phone = phone.trim(),
                category = category.ifBlank { "Distributor" },
                paymentTerms = terms.ifBlank { "Cash / Transfer" }
            )
            st.copy(suppliers = listOf(sup) + st.suppliers)
        }
        showToast("Supplier '$name' ditambahkan")
    }

    // -------------------------------------------------------------------------
    // CRM, PROMOS, VOUCHERS, BUNDLES
    // -------------------------------------------------------------------------
    fun addMember(name: String, phone: String) {
        if (name.isBlank()) return
        persist { st ->
            val member = Member(
                id = uid("mbr"),
                code = "MBR-${(st.members.size + 1).toString().padStart(3, '0')}",
                name = name.trim(),
                phone = phone.trim(),
                tierId = st.memberTiers.firstOrNull()?.id ?: "tier-silver"
            )
            st.copy(members = listOf(member) + st.members)
        }
        showToast("Member '$name' berhasil didaftarkan")
    }

    fun addPromo(name: String, code: String, discountPercent: Double, minPurchase: Long) {
        if (name.isBlank()) return
        persist { st ->
            val promo = SeasonPromo(
                id = uid("prm"),
                name = name.trim(),
                code = code.trim().uppercase().ifBlank { "PROMO" },
                discountPercent = discountPercent.coerceIn(1.0, 99.0),
                minPurchase = max(0L, minPurchase),
                active = true
            )
            st.copy(seasonPromos = listOf(promo) + st.seasonPromos)
        }
        showToast("Promo '$name' ditambahkan")
    }

    fun addVoucher(code: String, name: String, type: String, value: Double, minPurchase: Long, quota: Int) {
        if (code.isBlank()) return
        persist { st ->
            val voucher = Voucher(
                id = uid("vch"),
                code = code.trim().uppercase(),
                name = name.ifBlank { "Voucher $code" },
                type = type,
                value = value,
                minPurchase = max(0L, minPurchase),
                quota = max(1, quota),
                active = true
            )
            st.copy(vouchers = listOf(voucher) + st.vouchers)
        }
        showToast("Voucher ${code.uppercase()} dibuat")
    }

    // -------------------------------------------------------------------------
    // ACCOUNTING, SETTLEMENT & MANUAL JOURNAL
    // -------------------------------------------------------------------------
    fun recordSettlement(sourceType: String, gross: Long, mdrFee: Long, note: String) {
        if (gross <= 0) return
        val net = max(0L, gross - max(0L, mdrFee))
        persist { st ->
            val srcCode = if (sourceType == "QRIS") st.coaMapping.qrisAccount else st.coaMapping.cardAccount
            val srcName = if (sourceType == "QRIS") "Piutang QRIS" else "Piutang EDC"
            val log = SettlementLog(
                id = uid("stl"),
                sourceAccountCode = srcCode,
                sourceName = srcName,
                bankAccountCode = st.coaMapping.bankAccount,
                grossAmount = gross,
                mdrFee = mdrFee,
                netAmount = net,
                note = note
            )
            val lines = mutableListOf(
                JournalLine(st.coaMapping.bankAccount, "Bank Operasional Utama", debit = net)
            )
            if (mdrFee > 0) lines += JournalLine(st.coaMapping.mdrFeeAccount, "Beban Admin & MDR Bank", debit = mdrFee)
            lines += JournalLine(srcCode, srcName, credit = gross)
            val journal = JournalEntry(
                id = uid("jrn"),
                ref = "JRN-STL-${System.currentTimeMillis() % 10000}",
                description = "Settlement $srcName -> Bank (MDR ${formatRupiah(mdrFee)})",
                entries = lines
            )
            st.copy(
                settlementLogs = listOf(log) + st.settlementLogs,
                journalEntries = listOf(journal) + st.journalEntries
            )
        }
        showToast("Settlement $sourceType cair ${formatRupiah(net)} diposting")
    }

    fun addManualJournal(description: String, debitCode: String, creditCode: String, amount: Long) {
        if (amount <= 0 || description.isBlank()) return
        persist { st ->
            val dName = st.coaAccounts.firstOrNull { it.code == debitCode }?.name ?: debitCode
            val cName = st.coaAccounts.firstOrNull { it.code == creditCode }?.name ?: creditCode
            val entry = JournalEntry(
                id = uid("jrn"),
                ref = "JRN-MAN-${System.currentTimeMillis() % 10000}",
                description = description.trim(),
                entries = listOf(
                    JournalLine(debitCode, dName, debit = amount),
                    JournalLine(creditCode, cName, credit = amount)
                )
            )
            st.copy(journalEntries = listOf(entry) + st.journalEntries)
        }
        showToast("Jurnal manual ${formatRupiah(amount)} tersimpan")
    }

    // -------------------------------------------------------------------------
    // ATTENDANCE
    // -------------------------------------------------------------------------
    fun clockAttendance(type: String, note: String) {
        val user = _uiState.value.currentUser ?: return
        persist { st ->
            val log = AttendanceLog(
                id = uid("att"),
                userId = user.id,
                userName = user.name,
                role = user.role,
                type = type,
                note = note
            )
            st.copy(attendanceLogs = listOf(log) + st.attendanceLogs)
        }
        showToast("Absensi ${if (type == "CLOCK_IN") "MASUK" else "PULANG"} tercatat untuk ${user.name}")
    }

    // -------------------------------------------------------------------------
    // RBAC & USERS
    // -------------------------------------------------------------------------
    fun addUser(name: String, username: String, pin: String, role: String) {
        if (name.isBlank() || username.isBlank() || pin.isBlank()) return
        persist { st ->
            val u = UserAccount(uid("usr"), username.trim().lowercase(), pin.trim(), name.trim(), role, true)
            st.copy(users = st.users + u)
        }
        showToast("User '$username' ($role) ditambahkan")
    }

    fun toggleUserActive(userId: String) {
        persist { st ->
            st.copy(users = st.users.map { if (it.id == userId && it.username != "owner") it.copy(active = !it.active) else it })
        }
    }

    fun toggleRolePermission(role: String, permKey: String) {
        if (role == "Owner") return
        persist { st ->
            val roleMap = (st.permissions[role] ?: emptyMap()).toMutableMap()
            roleMap[permKey] = !(roleMap[permKey] ?: false)
            val all = st.permissions.toMutableMap()
            all[role] = roleMap
            st.copy(permissions = all)
        }
    }

    // -------------------------------------------------------------------------
    // SETTINGS & RESET
    // -------------------------------------------------------------------------
    fun updateConfig(updater: (StoreConfig) -> StoreConfig) {
        persist { st -> st.copy(config = updater(st.config)) }
        showToast("Pengaturan toko berhasil disimpan")
    }

    fun saveReportTemplate(template: ReportTemplate) {
        persist { st ->
            val updated = st.reportTemplates.toMutableMap()
            updated[template.reportId] = template
            st.copy(reportTemplates = updated)
        }
        showToast("Template desain laporan disimpan")
    }

    fun resetReportTemplate(reportId: String) {
        persist { st ->
            val updated = st.reportTemplates.toMutableMap()
            updated.remove(reportId)
            st.copy(reportTemplates = updated)
        }
        showToast("Template laporan dikembalikan ke default")
    }

    fun resetAllData() {
        viewModelScope.launch {
            val fresh = repository.resetState()
            _uiState.update {
                it.copy(
                    state = fresh,
                    cart = emptyList(),
                    selectedMemberId = null,
                    selectedPromoId = null,
                    selectedVoucherId = null,
                    activeTableIdForPos = null,
                    activeOpenBillIdForPos = null
                )
            }
            showToast("Seluruh data direset ke default awal Artur POS")
        }
    }

    // -------------------------------------------------------------------------
    // IN-APP AI OPERATIONAL ASSISTANT (Offline KB + Live Store Context)
    // -------------------------------------------------------------------------
    fun toggleAiSheet(open: Boolean) {
        _uiState.update { it.copy(showAiSheet = open) }
    }

    fun resetAiChat() {
        _uiState.update {
            it.copy(
                chatMessages = listOf(
                    ChatMessage(
                        id = uid("ai"),
                        isUser = false,
                        text = "Chat direset. Ada yang bisa saya bantu seputar operasional Artur POS hari ini?"
                    )
                )
            )
        }
    }

    fun askAiAssistant(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val userMsg = ChatMessage(uid("usr"), true, clean)
        val q = clean.lowercase()
        val st = _uiState.value.state

        val reply = when {
            q.contains("omzet") || q.contains("penjualan") || q.contains("ringkasan") || q.contains("hari ini") -> {
                val completed = st.transactions.filter { it.status == "COMPLETED" }
                val totalRev = completed.sumOf { it.grandTotal }
                val lowStock = st.products.count { it.stock <= it.minStock }
                val occupied = st.tables.count { it.status != "KOSONG" }
                "Ringkasan Toko ${st.config.storeName} (${st.config.businessMode}):\n" +
                    "• Total Omzet: ${formatRupiah(totalRev)} (${completed.size} transaksi)\n" +
                    "• Shift Aktif: ${if (activeShift() != null) "Shift #${activeShift()?.shiftNumber}" else "Belum dibuka"}\n" +
                    "• Meja Terisi/Booking: $occupied / ${st.tables.size}\n" +
                    "• Produk Stok Menipis: $lowStock item"
            }
            else -> {
                val best = SeedData.localAiKb.maxByOrNull { entry ->
                    entry.keywords.count { kw -> q.contains(kw) }
                }
                val score = best?.keywords?.count { kw -> q.contains(kw) } ?: 0
                if (best != null && score > 0) best.answer
                else "Saya siap membantu operasional ARTUR POS! Tanyakan seputar Shift Kasir, Petty Cash, Settlement QRIS/EDC, Resep BOM, Denah Meja & KDS, Printer Thermal, User RBAC, atau ketik 'ringkasan omzet'.\n\nSupport WA: 0877-2697-8535 (https://wa.me/6287726978535)."
            }
        }

        val botMsg = ChatMessage(uid("ai"), false, reply)
        _uiState.update { it.copy(chatMessages = it.chatMessages + userMsg + botMsg) }
    }
}
