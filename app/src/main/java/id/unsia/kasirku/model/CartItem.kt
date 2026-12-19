package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class CartItem(
    val product: Product,
    val quantity: Int,
    val discountType: String = DISCOUNT_NONE,
    val discountValue: Long = 0L,
    val discountLabel: String = ""
) : Parcelable {
    val grossSubtotal: Long
        get() = product.price * quantity

    val discountAmount: Long
        get() {
            val gross = grossSubtotal
            if (gross <= 0L || discountValue <= 0L) return 0L
            return when (discountType) {
                DISCOUNT_PERCENT -> {
                    val safePercent = discountValue.coerceIn(0L, 100L)
                    (gross * safePercent) / 100L
                }
                DISCOUNT_FIXED -> discountValue.coerceIn(0L, gross)
                else -> 0L
            }
        }

    val subtotal: Long
        get() = (grossSubtotal - discountAmount).coerceAtLeast(0L)

    val hasDiscount: Boolean
        get() = discountAmount > 0L

    companion object {
        const val DISCOUNT_NONE = "NONE"
        const val DISCOUNT_PERCENT = "PERCENT"
        const val DISCOUNT_FIXED = "FIXED"
    }
}
