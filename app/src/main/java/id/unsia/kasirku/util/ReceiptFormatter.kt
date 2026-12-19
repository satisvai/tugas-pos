package id.unsia.kasirku.util

import id.unsia.kasirku.model.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptFormatter {
    private const val DATE_PATTERN = "dd MMM yyyy, HH:mm"

    fun formatDateTime(timestamp: Long): String {
        val formatter = SimpleDateFormat(DATE_PATTERN, Locale("id", "ID"))
        return formatter.format(Date(timestamp))
    }

    fun generateInvoiceNumber(timestamp: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        return "INV-${formatter.format(Date(timestamp))}"
    }

    fun buildShareText(
        transaction: Transaction,
        storeName: String = "KasirKu Store",
        storeAddress: String = ""
    ): String {
        val line = "--------------------------------"
        return buildString {
            appendLine(storeName.uppercase(Locale.getDefault()))
            if (storeAddress.isNotBlank()) {
                appendLine(storeAddress)
            }
            appendLine(line)
            appendLine("No. Invoice : ${transaction.invoiceNumber}")
            appendLine("Tanggal     : ${formatDateTime(transaction.timestamp)}")
            appendLine("Pembayaran  : ${transaction.paymentMethod}")
            appendLine(line)
            transaction.items.forEach { item ->
                appendLine("${item.product.name} x${item.quantity}")
                if (item.hasDiscount) {
                    val label = item.discountLabel.ifBlank { "Diskon Item" }
                    appendLine("  ${CurrencyFormatter.formatRupiah(item.grossSubtotal)} ($label -${CurrencyFormatter.formatRupiah(item.discountAmount)})")
                }
                appendLine("  ${CurrencyFormatter.formatRupiah(item.subtotal)}")
            }
            appendLine(line)
            appendLine("Subtotal    : ${CurrencyFormatter.formatRupiah(transaction.subtotal)}")
            if (transaction.itemDiscountTotal > 0L) {
                appendLine("Hemat Item  : -${CurrencyFormatter.formatRupiah(transaction.itemDiscountTotal)}")
            }
            if (transaction.discountAmount > 0L) {
                val discTitle = transaction.discountLabel.ifBlank { "Diskon (${transaction.discountPercent}%)" }
                appendLine("$discTitle : -${CurrencyFormatter.formatRupiah(transaction.discountAmount)}")
            }
            if (transaction.appliedFees.isNotEmpty()) {
                transaction.appliedFees.forEach { fee ->
                    appendLine("${fee.name} (${fee.rateLabel}) : ${CurrencyFormatter.formatRupiah(fee.amount)}")
                }
            } else if (transaction.taxAmount > 0L) {
                appendLine("Pajak       : ${CurrencyFormatter.formatRupiah(transaction.taxAmount)}")
            }
            appendLine("TOTAL       : ${CurrencyFormatter.formatRupiah(transaction.grandTotal)}")
            appendLine("Bayar       : ${CurrencyFormatter.formatRupiah(transaction.paidAmount)}")
            appendLine("Kembalian   : ${CurrencyFormatter.formatRupiah(transaction.changeAmount)}")
            appendLine(line)
            append("Terima kasih telah berbelanja!")
        }
    }
}
