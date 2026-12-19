package id.unsia.kasirku

import id.unsia.kasirku.model.AppliedFee
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.util.ReceiptFormatter
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptFormatterTest {

    @Test
    fun generateInvoiceNumber_startsWithInvPrefix() {
        val invoice = ReceiptFormatter.generateInvoiceNumber(1700000000000L)
        assertTrue(invoice.startsWith("INV-"))
    }

    @Test
    fun buildShareText_containsStoreItemDiscountAndAppliedFees() {
        val product = Product(
            id = 1L,
            sku = "KPI-002",
            name = "Americano Iced",
            category = "Kopi",
            costPrice = 8000L,
            price = 20000L,
            stock = 10
        )
        val item = CartItem(
            product = product,
            quantity = 2,
            discountType = CartItem.DISCOUNT_PERCENT,
            discountValue = 10L,
            discountLabel = "Happy Hour 10%"
        )
        val transaction = Transaction(
            id = 1L,
            invoiceNumber = "INV-20261207-100000",
            timestamp = 1700000000000L,
            paymentMethod = "Tunai",
            items = listOf(item),
            subtotal = 36000L,
            itemDiscountTotal = 4000L,
            discountPercent = 5,
            discountAmount = 1800L,
            discountLabel = "Member 5%",
            chargeTotal = 1710L,
            taxAmount = 3591L,
            appliedFees = listOf(
                AppliedFee("Service Charge", TaxChargeConfig.CATEGORY_CHARGE, "5%", 1710L),
                AppliedFee("PBJT / PB1 Restoran", TaxChargeConfig.CATEGORY_TAX, "10%", 3591L)
            ),
            grandTotal = 39501L,
            paidAmount = 50000L,
            changeAmount = 10499L
        )

        val receiptText = ReceiptFormatter.buildShareText(
            transaction = transaction,
            storeName = "Kopi Nusantara",
            storeAddress = "Jakarta"
        )

        assertTrue(receiptText.contains("KOPI NUSANTARA"))
        assertTrue(receiptText.contains("INV-20261207-100000"))
        assertTrue(receiptText.contains("Americano Iced x2"))
        assertTrue(receiptText.contains("Happy Hour 10%"))
        assertTrue(receiptText.contains("Member 5%"))
        assertTrue(receiptText.contains("Service Charge (5%)"))
        assertTrue(receiptText.contains("PBJT / PB1 Restoran (10%)"))
        assertTrue(receiptText.contains("Rp 39.501"))
    }
}
