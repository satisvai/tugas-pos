package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Transaction(
    val id: Long = 0L,
    val invoiceNumber: String,
    val timestamp: Long,
    val paymentMethod: String,
    val items: List<CartItem>,
    val subtotal: Long,
    val itemDiscountTotal: Long = 0L,
    val discountPercent: Int = 0,
    val discountAmount: Long = 0L,
    val discountLabel: String = "",
    val chargeTotal: Long = 0L,
    val taxAmount: Long = 0L,
    val appliedFees: List<AppliedFee> = emptyList(),
    val grandTotal: Long,
    val paidAmount: Long,
    val changeAmount: Long
) : Parcelable
