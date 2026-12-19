package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemReceiptLineBinding
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.util.CurrencyFormatter

class ReceiptItemAdapter(
    private var items: List<CartItem>,
    private val onItemDiscountClick: ((Int, CartItem) -> Unit)? = null
) : RecyclerView.Adapter<ReceiptItemAdapter.ReceiptLineViewHolder>() {

    fun submitList(newItems: List<CartItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptLineViewHolder {
        val binding = ItemReceiptLineBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ReceiptLineViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReceiptLineViewHolder, position: Int) {
        holder.bind(position, items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ReceiptLineViewHolder(
        private val binding: ItemReceiptLineBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int, item: CartItem) {
            val ctx = binding.root.context
            binding.tvItemName.text = item.product.name
            binding.tvItemMeta.text = "${item.quantity} x ${CurrencyFormatter.formatRupiah(item.product.price)}"
            binding.tvItemSubtotal.text = CurrencyFormatter.formatRupiah(item.subtotal)

            if (item.hasDiscount) {
                binding.tvItemDiscountInfo.visibility = View.VISIBLE
                val label = item.discountLabel.ifBlank { "Diskon" }
                binding.tvItemDiscountInfo.text = "$label (-${CurrencyFormatter.formatRupiah(item.discountAmount)})"
            } else {
                binding.tvItemDiscountInfo.visibility = View.GONE
            }

            if (onItemDiscountClick != null) {
                binding.btnLineDiscount.visibility = View.VISIBLE
                binding.btnLineDiscount.text = if (item.hasDiscount) {
                    if (item.discountType == CartItem.DISCOUNT_PERCENT) "-${item.discountValue}%" else "Ubah"
                } else {
                    ctx.getString(R.string.action_item_discount)
                }
                binding.btnLineDiscount.setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        if (item.hasDiscount) R.color.status_ok else R.color.brand_accent
                    )
                )
                binding.btnLineDiscount.setOnClickListener {
                    onItemDiscountClick.invoke(position, item)
                }
            } else {
                binding.btnLineDiscount.visibility = View.GONE
            }
        }
    }
}
