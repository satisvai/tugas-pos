package id.unsia.kasirku.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.ActivityCheckoutBinding
import id.unsia.kasirku.databinding.RowFeeLineBinding
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.ui.adapter.ReceiptItemAdapter
import id.unsia.kasirku.ui.dialog.DiscountDialogHelper
import id.unsia.kasirku.ui.dialog.DiscountSelection
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.PosLogger
import id.unsia.kasirku.util.PriceSummary
import id.unsia.kasirku.util.ReceiptFormatter

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var orderAdapter: ReceiptItemAdapter

    private val cartItems = mutableListOf<CartItem>()
    private var enabledTaxConfigs: List<TaxChargeConfig> = emptyList()
    private var txDiscountSelection = DiscountSelection(CartItem.DISCOUNT_NONE, 0L, "")
    private var selectedPaymentMethod: String = METHOD_CASH
    private var currentSummary: PriceSummary = PosCalculator.calculateSummary(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        val incoming = IntentCompat.getParcelableArrayListExtra(
            intent,
            EXTRA_CART_ITEMS,
            CartItem::class.java
        ).orEmpty()

        if (incoming.isEmpty()) {
            finish()
            return
        }
        cartItems.addAll(incoming)

        setupToolbar()
        setupOrderList()
        setupPaymentMethodChips()
        setupCashInputAndQuickButtons()
        setupPayButton()
        loadBackofficeConfigs()
        recalculateSummary()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarCheckout)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarCheckout.setNavigationOnClickListener { finish() }
    }

    private fun setupOrderList() {
        orderAdapter = ReceiptItemAdapter(cartItems) { index, item ->
            val presets = dbHelper.getEnabledItemDiscounts()
            DiscountDialogHelper.showMasterDiscountPicker(
                context = this,
                title = getString(R.string.dialog_item_discount_title, item.product.name),
                presets = presets,
                currentLabel = item.discountLabel
            ) { selection ->
                cartItems[index] = item.copy(
                    discountType = selection.type,
                    discountValue = selection.value,
                    discountLabel = selection.label
                )
                orderAdapter.submitList(cartItems.toList())
                recalculateSummary()
            }
        }
        binding.rvOrderItems.apply {
            layoutManager = LinearLayoutManager(this@CheckoutActivity)
            adapter = orderAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun loadBackofficeConfigs() {
        enabledTaxConfigs = dbHelper.getEnabledTaxConfigs()
        buildTransactionDiscountChips()
    }

    private fun buildTransactionDiscountChips() {
        binding.chipGroupDiscount.removeAllViews()
        val presets = dbHelper.getEnabledTransactionDiscounts()
        if (presets.isEmpty()) {
            binding.sectionTxDiscount.visibility = View.GONE
            return
        }
        binding.sectionTxDiscount.visibility = View.VISIBLE

        val noneChip = createFilterChip(getString(R.string.label_discount_0)).apply {
            isChecked = txDiscountSelection.type == CartItem.DISCOUNT_NONE
            setOnClickListener {
                txDiscountSelection = DiscountSelection(CartItem.DISCOUNT_NONE, 0L, "")
                recalculateSummary()
            }
        }
        binding.chipGroupDiscount.addView(noneChip)

        presets.forEach { preset ->
            val valueStr = if (preset.valueType == DiscountConfig.VALUE_PERCENT) {
                "${preset.value}%"
            } else {
                CurrencyFormatter.formatRupiah(preset.value)
            }
            val chip = createFilterChip("${preset.name} ($valueStr)").apply {
                isChecked = txDiscountSelection.label == preset.name
                setOnClickListener {
                    val type = if (preset.valueType == DiscountConfig.VALUE_PERCENT) {
                        CartItem.DISCOUNT_PERCENT
                    } else {
                        CartItem.DISCOUNT_FIXED
                    }
                    txDiscountSelection = DiscountSelection(type, preset.value, preset.name)
                    recalculateSummary()
                }
            }
            binding.chipGroupDiscount.addView(chip)
        }
    }

    private fun createFilterChip(label: String): Chip {
        return Chip(this).apply {
            id = View.generateViewId()
            text = label
            isCheckable = true
            isCheckedIconVisible = true
        }
    }

    private fun setupPaymentMethodChips() {
        binding.chipGroupPayment.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedPaymentMethod = when (checkedIds.firstOrNull()) {
                R.id.chipMethodQris -> METHOD_QRIS
                R.id.chipMethodTransfer -> METHOD_TRANSFER
                else -> METHOD_CASH
            }
            val isCash = selectedPaymentMethod == METHOD_CASH
            binding.layoutCashSection.visibility = if (isCash) View.VISIBLE else View.GONE
            if (!isCash) {
                binding.etPaidAmount.setText(currentSummary.grandTotal.toString())
            }
            updatePaymentFeedback()
        }
    }

    private fun setupCashInputAndQuickButtons() {
        binding.etPaidAmount.doAfterTextChanged {
            updatePaymentFeedback()
        }

        binding.chipExactCash.setOnClickListener {
            binding.etPaidAmount.setText(currentSummary.grandTotal.toString())
        }
        binding.chipCash20k.setOnClickListener {
            binding.etPaidAmount.setText("20000")
        }
        binding.chipCash50k.setOnClickListener {
            binding.etPaidAmount.setText("50000")
        }
        binding.chipCash100k.setOnClickListener {
            binding.etPaidAmount.setText("100000")
        }
    }

    private fun setupPayButton() {
        binding.btnConfirmPayment.setOnClickListener {
            val paidAmount = getEffectivePaidAmount()
            if (!PosCalculator.isPaymentSufficient(currentSummary.grandTotal, paidAmount)) {
                Snackbar.make(binding.root, R.string.msg_payment_insufficient, Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val change = PosCalculator.calculateChange(currentSummary.grandTotal, paidAmount)
            val confirmMessage = getString(
                R.string.dialog_confirm_payment_message,
                selectedPaymentMethod,
                CurrencyFormatter.formatRupiah(currentSummary.grandTotal),
                CurrencyFormatter.formatRupiah(paidAmount),
                CurrencyFormatter.formatRupiah(change)
            )

            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_confirm_payment_title)
                .setMessage(confirmMessage)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_pay_now) { _, _ ->
                    completeTransaction(paidAmount, change)
                }
                .show()
        }
    }

    private fun recalculateSummary() {
        currentSummary = PosCalculator.calculateSummary(
            items = cartItems,
            transactionDiscountType = txDiscountSelection.type,
            transactionDiscountValue = txDiscountSelection.value,
            transactionDiscountLabel = txDiscountSelection.label,
            taxConfigs = enabledTaxConfigs
        )
        PosLogger.d("Checkout summary: net=${currentSummary.netSales}, tax=${currentSummary.taxAmount}, total=${currentSummary.grandTotal}")

        binding.tvSubtotal.text = CurrencyFormatter.formatRupiah(currentSummary.subtotal)

        if (currentSummary.itemDiscountTotal > 0L) {
            binding.rowItemDiscount.visibility = View.VISIBLE
            binding.tvItemDiscountTotal.text = "-${CurrencyFormatter.formatRupiah(currentSummary.itemDiscountTotal)}"
        } else {
            binding.rowItemDiscount.visibility = View.GONE
        }

        if (currentSummary.discountAmount > 0L) {
            binding.rowTxDiscount.visibility = View.VISIBLE
            binding.tvDiscountLabel.text = currentSummary.discountLabel.ifBlank {
                getString(R.string.label_discount_percent, currentSummary.discountPercent)
            }
            binding.tvDiscountAmount.text = "-${CurrencyFormatter.formatRupiah(currentSummary.discountAmount)}"
        } else {
            binding.rowTxDiscount.visibility = View.GONE
        }

        binding.containerAppliedFees.removeAllViews()
        currentSummary.appliedFees.forEach { fee ->
            val feeBinding = RowFeeLineBinding.inflate(layoutInflater, binding.containerAppliedFees, false)
            feeBinding.tvFeeName.text = "${fee.name} (${fee.rateLabel})"
            feeBinding.tvFeeAmount.text = CurrencyFormatter.formatRupiah(fee.amount)
            binding.containerAppliedFees.addView(feeBinding.root)
        }

        binding.tvGrandTotal.text = CurrencyFormatter.formatRupiah(currentSummary.grandTotal)

        if (selectedPaymentMethod != METHOD_CASH) {
            binding.etPaidAmount.setText(currentSummary.grandTotal.toString())
        }
        updatePaymentFeedback()
    }

    private fun getEffectivePaidAmount(): Long {
        return if (selectedPaymentMethod == METHOD_CASH) {
            CurrencyFormatter.parseAmount(binding.etPaidAmount.text?.toString().orEmpty())
        } else {
            currentSummary.grandTotal
        }
    }

    private fun updatePaymentFeedback() {
        val paidAmount = getEffectivePaidAmount()
        val sufficient = PosCalculator.isPaymentSufficient(currentSummary.grandTotal, paidAmount)
        val change = PosCalculator.calculateChange(currentSummary.grandTotal, paidAmount)

        if (paidAmount == 0L && selectedPaymentMethod == METHOD_CASH) {
            binding.tvChangeAmount.text = CurrencyFormatter.formatRupiah(0L)
            binding.tvChangeAmount.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        } else if (sufficient) {
            binding.tvChangeAmount.text = CurrencyFormatter.formatRupiah(change)
            binding.tvChangeAmount.setTextColor(ContextCompat.getColor(this, R.color.status_ok))
        } else {
            val shortage = currentSummary.grandTotal - paidAmount
            binding.tvChangeAmount.text = getString(
                R.string.label_payment_shortage,
                CurrencyFormatter.formatRupiah(shortage)
            )
            binding.tvChangeAmount.setTextColor(ContextCompat.getColor(this, R.color.status_danger))
        }
    }

    private fun completeTransaction(paidAmount: Long, change: Long) {
        val now = System.currentTimeMillis()
        val transaction = Transaction(
            invoiceNumber = ReceiptFormatter.generateInvoiceNumber(now),
            timestamp = now,
            paymentMethod = selectedPaymentMethod,
            items = cartItems.toList(),
            subtotal = currentSummary.subtotal,
            itemDiscountTotal = currentSummary.itemDiscountTotal,
            discountPercent = currentSummary.discountPercent,
            discountAmount = currentSummary.discountAmount,
            discountLabel = currentSummary.discountLabel,
            chargeTotal = currentSummary.chargeTotal,
            taxAmount = currentSummary.taxAmount,
            appliedFees = currentSummary.appliedFees,
            grandTotal = currentSummary.grandTotal,
            paidAmount = paidAmount,
            changeAmount = change
        )

        val savedId = dbHelper.saveTransaction(transaction)
        val savedTransaction = transaction.copy(id = savedId)

        val receiptIntent = Intent(this, ReceiptActivity::class.java).apply {
            putExtra(ReceiptActivity.EXTRA_TRANSACTION, savedTransaction)
            putExtra(ReceiptActivity.EXTRA_FROM_CHECKOUT, true)
        }
        startActivity(receiptIntent)
        finish()
    }

    companion object {
        const val EXTRA_CART_ITEMS = "extra_cart_items"
        const val METHOD_CASH = "Tunai"
        const val METHOD_QRIS = "QRIS"
        const val METHOD_TRANSFER = "Transfer"
    }
}
