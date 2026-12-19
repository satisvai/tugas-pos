package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemCartSheetBinding
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.util.CurrencyFormatter

class CartSheetAdapter(
    private val onAdd: (CartItem) -> Unit,
    private val onRemove: (CartItem) -> Unit,
    private val onDiscountClick: (CartItem) -> Unit
) : RecyclerView.Adapter<CartSheetAdapter.CartViewHolder>() {

    private var items: List<CartItem> = emptyList()

    fun submitList(newItems: List<CartItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartSheetBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CartViewHolder(
        private val binding: ItemCartSheetBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CartItem) {
            val ctx = binding.root.context
            binding.tvCartItemName.text = item.product.name
            binding.tvCartItemPrice.text = CurrencyFormatter.formatRupiah(item.product.price)
            binding.tvCartItemQty.text = item.quantity.toString()
            binding.tvCartItemSubtotal.text = CurrencyFormatter.formatRupiah(item.subtotal)
            binding.btnCartPlus.isEnabled = item.quantity < item.product.stock

            if (item.hasDiscount) {
                val badge = if (item.discountType == CartItem.DISCOUNT_PERCENT) {
                    "-${item.discountValue}%"
                } else {
                    "-${CurrencyFormatter.formatRupiah(item.discountAmount)}"
                }
                binding.btnCartItemDiscount.text = badge
                binding.btnCartItemDiscount.setTextColor(ContextCompat.getColor(ctx, R.color.status_ok))
            } else {
                binding.btnCartItemDiscount.text = ctx.getString(R.string.action_item_discount)
                binding.btnCartItemDiscount.setTextColor(ContextCompat.getColor(ctx, R.color.brand_accent))
            }

            binding.btnCartPlus.setOnClickListener { onAdd(item) }
            binding.btnCartMinus.setOnClickListener { onRemove(item) }
            binding.btnCartItemDiscount.setOnClickListener { onDiscountClick(item) }
        }
    }
}
