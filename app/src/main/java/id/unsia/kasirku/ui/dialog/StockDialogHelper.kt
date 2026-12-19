package id.unsia.kasirku.ui.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.DialogStockInBinding
import id.unsia.kasirku.databinding.DialogStockOutBinding
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.util.CurrencyFormatter

object StockDialogHelper {

    fun showStockInDialog(
        context: Context,
        anchorView: View,
        dbHelper: PosDatabaseHelper,
        product: Product,
        onSaved: () -> Unit
    ) {
        val binding = DialogStockInBinding.inflate(LayoutInflater.from(context))
        binding.tvStockInSubtitle.text = context.getString(R.string.dialog_stock_in_subtitle, product.stock)
        binding.etUpdateCostPrice.setText(product.costPrice.toString())
        binding.etUpdateSellPrice.setText(product.price.toString())

        binding.chipAdd5.setOnClickListener { binding.etQtyIn.setText("5") }
        binding.chipAdd10.setOnClickListener { binding.etQtyIn.setText("10") }
        binding.chipAdd25.setOnClickListener { binding.etQtyIn.setText("25") }
        binding.chipAdd50.setOnClickListener { binding.etQtyIn.setText("50") }

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.dialog_stock_in_title, product.name))
            .setView(binding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_confirm_stock_in, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val qty = binding.etQtyIn.text?.toString().orEmpty().trim().toIntOrNull() ?: 0
                if (qty <= 0) {
                    binding.tilQtyIn.error = context.getString(R.string.error_qty_invalid)
                    return@setOnClickListener
                }
                binding.tilQtyIn.error = null
                val newCost = CurrencyFormatter.parseAmount(binding.etUpdateCostPrice.text?.toString().orEmpty())
                val newSell = CurrencyFormatter.parseAmount(binding.etUpdateSellPrice.text?.toString().orEmpty())
                val note = binding.etStockInNote.text?.toString().orEmpty()

                dbHelper.recordStockIn(
                    productId = product.id,
                    addedQuantity = qty,
                    updatedCostPrice = newCost.takeIf { it > 0L },
                    updatedSellPrice = newSell.takeIf { it > 0L },
                    note = note
                )
                dialog.dismiss()
                onSaved()
                Snackbar.make(
                    anchorView,
                    context.getString(R.string.msg_stock_in_saved, qty),
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }
        dialog.show()
    }

    fun showStockOutDialog(
        context: Context,
        anchorView: View,
        dbHelper: PosDatabaseHelper,
        product: Product,
        onSaved: () -> Unit
    ) {
        val binding = DialogStockOutBinding.inflate(LayoutInflater.from(context))
        binding.tilQtyOut.hint = context.getString(R.string.hint_qty_out, product.stock)

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.dialog_stock_out_title, product.name))
            .setView(binding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_confirm_stock_out, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val qty = binding.etQtyOut.text?.toString().orEmpty().trim().toIntOrNull() ?: 0
                if (qty <= 0 || qty > product.stock) {
                    binding.tilQtyOut.error = context.getString(R.string.error_qty_invalid)
                    return@setOnClickListener
                }
                binding.tilQtyOut.error = null
                val note = binding.etStockOutNote.text?.toString().orEmpty()
                dbHelper.recordStockOut(product.id, qty, note)
                dialog.dismiss()
                onSaved()
                Snackbar.make(
                    anchorView,
                    context.getString(R.string.msg_stock_out_saved, qty),
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }
        dialog.show()
    }
}
