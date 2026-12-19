package id.unsia.kasirku.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.LinearLayoutManager
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ActivityReceiptBinding
import id.unsia.kasirku.databinding.RowFeeLineBinding
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.ui.adapter.ReceiptItemAdapter
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosLogger
import id.unsia.kasirku.util.ReceiptFormatter
import id.unsia.kasirku.util.StorePreferences

class ReceiptActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReceiptBinding
    private var transaction: Transaction? = null
    private var fromCheckout: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)

        transaction = IntentCompat.getParcelableExtra(
            intent,
            EXTRA_TRANSACTION,
            Transaction::class.java
        )
        fromCheckout = intent.getBooleanExtra(EXTRA_FROM_CHECKOUT, false)

        val currentTransaction = transaction
        if (currentTransaction == null) {
            finish()
            return
        }

        setupToolbar()
        bindReceipt(currentTransaction)
        setupActions(currentTransaction)
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarReceipt)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarReceipt.setNavigationOnClickListener {
            if (fromCheckout) navigateToNewTransaction() else finish()
        }
    }

    private fun bindReceipt(tx: Transaction) {
        binding.tvReceiptStoreName.text = StorePreferences.getStoreName(this)
        binding.tvReceiptStoreAddress.text = StorePreferences.getStoreAddress(this)
        binding.tvReceiptInvoice.text = tx.invoiceNumber
        binding.tvReceiptDate.text = ReceiptFormatter.formatDateTime(tx.timestamp)
        binding.tvReceiptMethod.text = tx.paymentMethod

        binding.rvReceiptItems.apply {
            layoutManager = LinearLayoutManager(this@ReceiptActivity)
            adapter = ReceiptItemAdapter(tx.items)
            isNestedScrollingEnabled = false
        }

        binding.tvReceiptSubtotal.text = CurrencyFormatter.formatRupiah(tx.subtotal)

        if (tx.itemDiscountTotal > 0L) {
            binding.rowReceiptItemDiscount.visibility = View.VISIBLE
            binding.tvReceiptItemDiscount.text = "-${CurrencyFormatter.formatRupiah(tx.itemDiscountTotal)}"
        } else {
            binding.rowReceiptItemDiscount.visibility = View.GONE
        }

        if (tx.discountAmount > 0L) {
            binding.rowReceiptDiscount.visibility = View.VISIBLE
            binding.tvReceiptDiscountLabel.text = tx.discountLabel.ifBlank {
                getString(R.string.label_discount_percent, tx.discountPercent)
            }
            binding.tvReceiptDiscount.text = "-${CurrencyFormatter.formatRupiah(tx.discountAmount)}"
        } else {
            binding.rowReceiptDiscount.visibility = View.GONE
        }

        binding.containerReceiptFees.removeAllViews()
        if (tx.appliedFees.isNotEmpty()) {
            tx.appliedFees.forEach { fee ->
                val feeBinding = RowFeeLineBinding.inflate(layoutInflater, binding.containerReceiptFees, false)
                feeBinding.tvFeeName.text = "${fee.name} (${fee.rateLabel})"
                feeBinding.tvFeeAmount.text = CurrencyFormatter.formatRupiah(fee.amount)
                binding.containerReceiptFees.addView(feeBinding.root)
            }
        } else if (tx.taxAmount > 0L) {
            val feeBinding = RowFeeLineBinding.inflate(layoutInflater, binding.containerReceiptFees, false)
            feeBinding.tvFeeName.text = getString(R.string.label_type_tax)
            feeBinding.tvFeeAmount.text = CurrencyFormatter.formatRupiah(tx.taxAmount)
            binding.containerReceiptFees.addView(feeBinding.root)
        }

        binding.tvReceiptGrandTotal.text = CurrencyFormatter.formatRupiah(tx.grandTotal)
        binding.tvReceiptPaid.text = CurrencyFormatter.formatRupiah(tx.paidAmount)
        binding.tvReceiptChange.text = CurrencyFormatter.formatRupiah(tx.changeAmount)
    }

    private fun setupActions(tx: Transaction) {
        binding.btnShareReceipt.setOnClickListener {
            shareReceiptViaImplicitIntent(tx)
        }

        binding.btnNewTransaction.text = if (fromCheckout) {
            getString(R.string.action_new_transaction)
        } else {
            getString(R.string.action_back)
        }

        binding.btnNewTransaction.setOnClickListener {
            if (fromCheckout) navigateToNewTransaction() else finish()
        }
    }

    private fun shareReceiptViaImplicitIntent(tx: Transaction) {
        val shareBody = ReceiptFormatter.buildShareText(
            transaction = tx,
            storeName = StorePreferences.getStoreName(this),
            storeAddress = StorePreferences.getStoreAddress(this)
        )
        PosLogger.i("Launching implicit ACTION_SEND intent for ${tx.invoiceNumber}")
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Struk ${tx.invoiceNumber}")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.chooser_share_receipt)))
    }

    private fun navigateToNewTransaction() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_CLEAR_CART, true)
        }
        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_TRANSACTION = "extra_transaction"
        const val EXTRA_FROM_CHECKOUT = "extra_from_checkout"
    }
}
