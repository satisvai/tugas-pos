package id.unsia.kasirku.util

import id.unsia.kasirku.model.AppliedFee
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.model.Transaction
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class PriceSummary(
    val grossSubtotal: Long,
    val itemDiscountTotal: Long,
    val subtotal: Long,
    val discountPercent: Int,
    val discountAmount: Long,
    val discountLabel: String,
    val netSales: Long,
    val chargeTotal: Long,
    val taxAmount: Long,
    val appliedFees: List<AppliedFee>,
    val grandTotal: Long
)

object PosCalculator {
    const val DEFAULT_FNB_TAX_RATE = 10.0

    fun calculateSummary(
        items: List<CartItem>,
        transactionDiscountType: String = CartItem.DISCOUNT_NONE,
        transactionDiscountValue: Long = 0L,
        transactionDiscountLabel: String = "",
        taxConfigs: List<TaxChargeConfig> = defaultFnbTaxList()
    ): PriceSummary {
        val grossSubtotal = items.sumOf { it.grossSubtotal }
        val itemDiscountTotal = items.sumOf { it.discountAmount }
        val subtotalAfterItems = (grossSubtotal - itemDiscountTotal).coerceAtLeast(0L)

        val safePercent: Int
        val txDiscountAmount: Long
        when (transactionDiscountType) {
            CartItem.DISCOUNT_PERCENT -> {
                safePercent = transactionDiscountValue.toInt().coerceIn(0, 100)
                txDiscountAmount = (subtotalAfterItems * safePercent) / 100L
            }
            CartItem.DISCOUNT_FIXED -> {
                safePercent = 0
                txDiscountAmount = transactionDiscountValue.coerceIn(0L, subtotalAfterItems)
            }
            else -> {
                safePercent = 0
                txDiscountAmount = 0L
            }
        }

        val netSales = (subtotalAfterItems - txDiscountAmount).coerceAtLeast(0L)
        val enabledConfigs = taxConfigs.filter { it.isEnabled }
        val appliedFees = mutableListOf<AppliedFee>()

        var chargeTotal = 0L
        enabledConfigs
            .filter { it.category == TaxChargeConfig.CATEGORY_CHARGE }
            .forEach { cfg ->
                val amount = computeExclusiveFee(netSales, cfg)
                if (amount > 0L) {
                    chargeTotal += amount
                    appliedFees.add(AppliedFee(cfg.name, cfg.category, cfg.rateLabel, amount, false))
                }
            }

        val taxableBase = netSales + chargeTotal
        var exclusiveTaxTotal = 0L
        var totalTaxReported = 0L

        enabledConfigs
            .filter { it.category == TaxChargeConfig.CATEGORY_TAX }
            .forEach { cfg ->
                val amount = if (cfg.isInclusive && cfg.valueType == TaxChargeConfig.VALUE_PERCENT) {
                    computeInclusiveTax(taxableBase, cfg.value)
                } else {
                    computeExclusiveFee(taxableBase, cfg)
                }
                if (amount > 0L) {
                    totalTaxReported += amount
                    if (!cfg.isInclusive) {
                        exclusiveTaxTotal += amount
                    }
                    appliedFees.add(
                        AppliedFee(cfg.name, cfg.category, cfg.rateLabel, amount, cfg.isInclusive)
                    )
                }
            }

        val grandTotal = netSales + chargeTotal + exclusiveTaxTotal

        return PriceSummary(
            grossSubtotal = grossSubtotal,
            itemDiscountTotal = itemDiscountTotal,
            subtotal = subtotalAfterItems,
            discountPercent = safePercent,
            discountAmount = txDiscountAmount,
            discountLabel = transactionDiscountLabel,
            netSales = netSales,
            chargeTotal = chargeTotal,
            taxAmount = totalTaxReported,
            appliedFees = appliedFees,
            grandTotal = grandTotal
        )
    }

    fun calculateSummary(items: List<CartItem>, discountPercent: Int): PriceSummary {
        val type = if (discountPercent > 0) CartItem.DISCOUNT_PERCENT else CartItem.DISCOUNT_NONE
        return calculateSummary(
            items = items,
            transactionDiscountType = type,
            transactionDiscountValue = discountPercent.toLong(),
            transactionDiscountLabel = if (discountPercent > 0) "Diskon $discountPercent%" else "",
            taxConfigs = defaultFnbTaxList()
        )
    }

    fun calculateSummaryWithDiscountConfig(
        items: List<CartItem>,
        discount: DiscountConfig?,
        taxConfigs: List<TaxChargeConfig>
    ): PriceSummary {
        if (discount == null) {
            return calculateSummary(items = items, taxConfigs = taxConfigs)
        }
        val type = if (discount.valueType == DiscountConfig.VALUE_PERCENT) {
            CartItem.DISCOUNT_PERCENT
        } else {
            CartItem.DISCOUNT_FIXED
        }
        return calculateSummary(
            items = items,
            transactionDiscountType = type,
            transactionDiscountValue = discount.value,
            transactionDiscountLabel = discount.name,
            taxConfigs = taxConfigs
        )
    }

    private fun computeExclusiveFee(baseAmount: Long, config: TaxChargeConfig): Long {
        if (baseAmount <= 0L || config.value <= 0.0) return 0L
        return if (config.valueType == TaxChargeConfig.VALUE_PERCENT) {
            val safeRate = config.value.coerceIn(0.0, 100.0)
            (baseAmount * (safeRate / 100.0)).roundToLong()
        } else {
            config.value.roundToLong().coerceAtLeast(0L)
        }
    }

    private fun computeInclusiveTax(baseAmount: Long, ratePercent: Double): Long {
        if (baseAmount <= 0L || ratePercent <= 0.0) return 0L
        val safeRate = ratePercent.coerceIn(0.0, 100.0)
        return (baseAmount - (baseAmount / (1.0 + safeRate / 100.0))).roundToLong()
    }

    fun defaultFnbTaxList(): List<TaxChargeConfig> {
        return listOf(
            TaxChargeConfig(
                name = "PBJT / PB1 Restoran",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = DEFAULT_FNB_TAX_RATE,
                isInclusive = false,
                isEnabled = true
            )
        )
    }

    fun calculateChange(grandTotal: Long, paidAmount: Long): Long {
        return (paidAmount - grandTotal).coerceAtLeast(0L)
    }

    fun isPaymentSufficient(grandTotal: Long, paidAmount: Long): Boolean {
        return grandTotal > 0L && paidAmount >= grandTotal
    }

    fun totalItemCount(items: List<CartItem>): Int {
        return items.sumOf { it.quantity }
    }

    fun calculateMargin(costPrice: Long, sellPrice: Long): Long {
        return sellPrice - costPrice
    }

    fun calculateMarginPercent(costPrice: Long, sellPrice: Long): Int {
        if (sellPrice <= 0L) return 0
        return (((sellPrice - costPrice).toDouble() / sellPrice.toDouble()) * 100.0).roundToInt()
    }

    fun calculateInventoryAssetValue(products: List<Product>): Long {
        return products.sumOf { product ->
            val unitValue = if (product.costPrice > 0L) product.costPrice else product.price
            unitValue * product.stock.coerceAtLeast(0)
        }
    }

    fun calculateTransactionGrossProfit(transaction: Transaction): Long {
        val totalCost = calculateTransactionCost(transaction)
        val netSales = (transaction.subtotal - transaction.discountAmount).coerceAtLeast(0L)
        return netSales - totalCost
    }

    fun calculateTransactionCost(transaction: Transaction): Long {
        return transaction.items.sumOf { it.product.costPrice * it.quantity }
    }
}
