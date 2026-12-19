package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class StockMovement(
    val id: Long = 0L,
    val productId: Long,
    val productName: String,
    val type: String,
    val quantityDelta: Int,
    val stockBefore: Int,
    val stockAfter: Int,
    val unitCost: Long,
    val note: String,
    val timestamp: Long
) : Parcelable {
    companion object {
        const val TYPE_IN = "MASUK"
        const val TYPE_OUT = "KELUAR"
        const val TYPE_SALE = "TERJUAL"
    }
}
