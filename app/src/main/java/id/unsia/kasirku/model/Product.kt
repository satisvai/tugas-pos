package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Product(
    val id: Long = 0L,
    val sku: String = "",
    val name: String,
    val category: String,
    val costPrice: Long = 0L,
    val price: Long,
    val stock: Int,
    val minStock: Int = 5,
    val defaultDiscountPercent: Int = 0,
    val imagePath: String = ""
) : Parcelable {
    val profitPerUnit: Long
        get() = price - costPrice

    val isLowStock: Boolean
        get() = stock in 1..minStock

    val isOutOfStock: Boolean
        get() = stock <= 0

    val initials: String
        get() {
            val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                words.isEmpty() -> "PR"
                words.size == 1 -> words[0].take(2).uppercase()
                else -> "${words[0].first()}${words[1].first()}".uppercase()
            }
        }
}
