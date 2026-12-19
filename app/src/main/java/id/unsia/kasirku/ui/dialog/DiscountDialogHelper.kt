package id.unsia.kasirku.ui.dialog

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.unsia.kasirku.R
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.util.CurrencyFormatter

data class DiscountSelection(
    val type: String,
    val value: Long,
    val label: String
)

object DiscountDialogHelper {

    fun showMasterDiscountPicker(
        context: Context,
        title: String,
        presets: List<DiscountConfig>,
        currentLabel: String,
        onSelected: (DiscountSelection) -> Unit
    ) {
        if (presets.isEmpty()) {
            MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(R.string.empty_item_discounts_hint)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }

        val labels = mutableListOf(context.getString(R.string.label_discount_0))
        presets.forEach { preset ->
            val valueStr = if (preset.valueType == DiscountConfig.VALUE_PERCENT) {
                "${preset.value}%"
            } else {
                CurrencyFormatter.formatRupiah(preset.value)
            }
            labels.add("${preset.name} ($valueStr)")
        }

        var checkedIndex = 0
        presets.forEachIndexed { idx, preset ->
            if (preset.name == currentLabel) {
                checkedIndex = idx + 1
            }
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setSingleChoiceItems(labels.toTypedArray(), checkedIndex) { dialog, which ->
                if (which == 0) {
                    onSelected(DiscountSelection(CartItem.DISCOUNT_NONE, 0L, ""))
                } else {
                    val chosen = presets[which - 1]
                    val type = if (chosen.valueType == DiscountConfig.VALUE_PERCENT) {
                        CartItem.DISCOUNT_PERCENT
                    } else {
                        CartItem.DISCOUNT_FIXED
                    }
                    onSelected(DiscountSelection(type, chosen.value, chosen.name))
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
