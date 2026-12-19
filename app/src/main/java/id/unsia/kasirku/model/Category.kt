package id.unsia.kasirku.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Category(
    val id: Long = 0L,
    val name: String,
    val productCount: Int = 0
) : Parcelable
