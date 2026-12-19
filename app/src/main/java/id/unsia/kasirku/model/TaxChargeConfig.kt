package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class TaxChargeConfig(
    val id: Long = 0L,
    val name: String,
    val category: String = CATEGORY_TAX,
    val valueType: String = VALUE_PERCENT,
    val value: Double,
    val isInclusive: Boolean = false,
    val isEnabled: Boolean = true
) : Parcelable {
    val rateLabel: String
        get() {
            val base = if (valueType == VALUE_PERCENT) {
                val formatted = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
                "$formatted%"
            } else {
                "Rp ${value.toLong()}"
            }
            return if (isInclusive && category == CATEGORY_TAX) "$base inklusif" else base
        }

    companion object {
        const val CATEGORY_TAX = "TAX"
        const val CATEGORY_CHARGE = "CHARGE"
        const val VALUE_PERCENT = "PERCENT"
        const val VALUE_FIXED = "FIXED"
    }
}
