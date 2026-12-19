package id.unsia.kasirku

import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.util.PosCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosCalculatorTest {

    private val kopiSusu = Product(
        id = 1L,
        sku = "KPI-001",
        name = "Kopi Susu Gula Aren",
        category = "Kopi",
        costPrice = 11000L,
        price = 20000L,
        stock = 20
    )

    private val croissant = Product(
        id = 2L,
        sku = "MKN-001",
        name = "Croissant Butter",
        category = "Makanan",
        costPrice = 9000L,
        price = 15000L,
        stock = 10
    )

    @Test
    fun calculateSummary_defaultFnbPbjt10Percent_computesSubtotalTaxAndGrandTotal() {
        val items = listOf(
            CartItem(kopiSusu, 2),
            CartItem(croissant, 1)
        )

        val summary = PosCalculator.calculateSummary(items, discountPercent = 0)

        assertEquals(55000L, summary.subtotal)
        assertEquals(0L, summary.discountAmount)
        assertEquals(5500L, summary.taxAmount)
        assertEquals(60500L, summary.grandTotal)
    }

    @Test
    fun calculateSummary_fnbServiceCharge5AndPbjt10_taxAppliesAfterServiceCharge() {
        val items = listOf(CartItem(kopiSusu, 5))
        val taxes = listOf(
            TaxChargeConfig(
                name = "Service Charge",
                category = TaxChargeConfig.CATEGORY_CHARGE,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 5.0,
                isEnabled = true
            ),
            TaxChargeConfig(
                name = "PBJT / PB1 Restoran",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 10.0,
                isEnabled = true
            )
        )

        val summary = PosCalculator.calculateSummary(items = items, taxConfigs = taxes)

        assertEquals(100000L, summary.netSales)
        assertEquals(5000L, summary.chargeTotal)
        assertEquals(10500L, summary.taxAmount)
        assertEquals(115500L, summary.grandTotal)
        assertEquals(2, summary.appliedFees.size)
    }

    @Test
    fun calculateSummary_perItemAndPerTransactionDiscounts_stackCorrectly() {
        val discountedKopi = CartItem(
            product = kopiSusu,
            quantity = 2,
            discountType = CartItem.DISCOUNT_PERCENT,
            discountValue = 10L,
            discountLabel = "Happy Hour 10%"
        )
        val discountedCroissant = CartItem(
            product = croissant,
            quantity = 1,
            discountType = CartItem.DISCOUNT_FIXED,
            discountValue = 3000L,
            discountLabel = "Potongan 3rb"
        )

        val summary = PosCalculator.calculateSummary(
            items = listOf(discountedKopi, discountedCroissant),
            transactionDiscountType = CartItem.DISCOUNT_FIXED,
            transactionDiscountValue = 8000L,
            transactionDiscountLabel = "Voucher 8rb",
            taxConfigs = PosCalculator.defaultFnbTaxList()
        )

        assertEquals(55000L, summary.grossSubtotal)
        assertEquals(7000L, summary.itemDiscountTotal)
        assertEquals(48000L, summary.subtotal)
        assertEquals(8000L, summary.discountAmount)
        assertEquals(40000L, summary.netSales)
        assertEquals(4000L, summary.taxAmount)
        assertEquals(44000L, summary.grandTotal)
    }

    @Test
    fun calculateSummary_clampsOutOfBoundsDiscountPercent() {
        val items = listOf(CartItem(kopiSusu, 1))

        val overMax = PosCalculator.calculateSummary(items, discountPercent = 150)
        val underMin = PosCalculator.calculateSummary(items, discountPercent = -10)

        assertEquals(100, overMax.discountPercent)
        assertEquals(0L, overMax.grandTotal)
        assertEquals(0, underMin.discountPercent)
        assertEquals(22000L, underMin.grandTotal)
    }

    @Test
    fun calculateSummary_fixedChargeAndDisabledTax_onlyAppliesEnabledConfigs() {
        val items = listOf(CartItem(kopiSusu, 1))
        val taxes = listOf(
            TaxChargeConfig(
                name = "Biaya Kemasan",
                category = TaxChargeConfig.CATEGORY_CHARGE,
                valueType = TaxChargeConfig.VALUE_FIXED,
                value = 2000.0,
                isEnabled = true
            ),
            TaxChargeConfig(
                name = "PPN 11%",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 11.0,
                isEnabled = false
            )
        )

        val summary = PosCalculator.calculateSummary(items = items, taxConfigs = taxes)

        assertEquals(2000L, summary.chargeTotal)
        assertEquals(0L, summary.taxAmount)
        assertEquals(22000L, summary.grandTotal)
    }

    @Test
    fun calculateSummary_inclusiveTax_reportsTaxWithoutInflatingGrandTotal() {
        val items = listOf(CartItem(kopiSusu, 1))
        val taxes = listOf(
            TaxChargeConfig(
                name = "PBJT Inklusif",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 10.0,
                isInclusive = true,
                isEnabled = true
            )
        )

        val summary = PosCalculator.calculateSummary(items = items, taxConfigs = taxes)

        assertEquals(20000L, summary.grandTotal)
        assertEquals(1818L, summary.taxAmount)
        assertTrue(summary.appliedFees.first().isInclusive)
    }

    @Test
    fun calculateChange_returnsZeroWhenPaidLessThanTotal() {
        assertEquals(0L, PosCalculator.calculateChange(grandTotal = 50000L, paidAmount = 40000L))
        assertEquals(15000L, PosCalculator.calculateChange(grandTotal = 35000L, paidAmount = 50000L))
    }

    @Test
    fun isPaymentSufficient_validatesPaidAmountAgainstGrandTotal() {
        assertTrue(PosCalculator.isPaymentSufficient(grandTotal = 25000L, paidAmount = 25000L))
        assertTrue(PosCalculator.isPaymentSufficient(grandTotal = 25000L, paidAmount = 50000L))
        assertFalse(PosCalculator.isPaymentSufficient(grandTotal = 25000L, paidAmount = 20000L))
        assertFalse(PosCalculator.isPaymentSufficient(grandTotal = 0L, paidAmount = 10000L))
    }

    @Test
    fun totalItemCount_sumsQuantitiesAcrossItems() {
        val items = listOf(
            CartItem(kopiSusu, 3),
            CartItem(croissant, 2)
        )

        assertEquals(5, PosCalculator.totalItemCount(items))
    }

    @Test
    fun calculateMarginAndPercent_computesUnitProfitAccurately() {
        assertEquals(9000L, PosCalculator.calculateMargin(costPrice = 11000L, sellPrice = 20000L))
        assertEquals(45, PosCalculator.calculateMarginPercent(costPrice = 11000L, sellPrice = 20000L))
        assertEquals(0, PosCalculator.calculateMarginPercent(costPrice = 10000L, sellPrice = 0L))
    }

    @Test
    fun calculateInventoryAssetValue_sumsCostTimesStock() {
        val value = PosCalculator.calculateInventoryAssetValue(listOf(kopiSusu, croissant))
        assertEquals(310000L, value)
    }

    @Test
    fun calculateTransactionGrossProfit_subtractsCostAndDiscountFromSubtotal() {
        val tx = Transaction(
            id = 1L,
            invoiceNumber = "INV-TEST",
            timestamp = 1700000000000L,
            paymentMethod = "Tunai",
            items = listOf(CartItem(kopiSusu, 2), CartItem(croissant, 1)),
            subtotal = 55000L,
            discountPercent = 10,
            discountAmount = 5500L,
            taxAmount = 4950L,
            grandTotal = 54450L,
            paidAmount = 60000L,
            changeAmount = 5550L
        )

        assertEquals(31000L, PosCalculator.calculateTransactionCost(tx))
        assertEquals(18500L, PosCalculator.calculateTransactionGrossProfit(tx))
    }
}
