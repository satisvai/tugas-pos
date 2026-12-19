package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AppliedFee(
    val name: String,
    val category: String,
    val rateLabel: String,
    val amount: Long,
    val isInclusive: Boolean = false
) : Parcelable
