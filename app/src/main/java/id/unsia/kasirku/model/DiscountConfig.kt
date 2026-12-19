package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DiscountConfig(
    val id: Long = 0L,
    val name: String,
    val valueType: String = VALUE_PERCENT,
    val value: Long,
    val scope: String = SCOPE_BOTH,
    val isEnabled: Boolean = true
) : Parcelable {
    val badgeLabel: String
        get() = if (valueType == VALUE_PERCENT) {
            "$value%"
        } else {
            "Rp $value"
        }

    fun appliesToItem(): Boolean = scope == SCOPE_BOTH || scope == SCOPE_ITEM

    fun appliesToTransaction(): Boolean = scope == SCOPE_BOTH || scope == SCOPE_TRANSACTION

    companion object {
        const val VALUE_PERCENT = "PERCENT"
        const val VALUE_FIXED = "FIXED"
        const val SCOPE_BOTH = "BOTH"
        const val SCOPE_ITEM = "ITEM"
        const val SCOPE_TRANSACTION = "TRANSACTION"
    }
}
