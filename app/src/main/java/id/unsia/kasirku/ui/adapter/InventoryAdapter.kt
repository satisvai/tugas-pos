package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemInventoryBinding
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.ProductImageLoader

class InventoryAdapter(
    private val onStockInClick: (Product) -> Unit,
    private val onStockOutClick: (Product) -> Unit,
    private val onEditClick: (Product) -> Unit
) : RecyclerView.Adapter<InventoryAdapter.InventoryViewHolder>() {

    private var products: List<Product> = emptyList()

    fun submitList(newProducts: List<Product>) {
        products = newProducts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InventoryViewHolder {
        val binding = ItemInventoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return InventoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: InventoryViewHolder, position: Int) {
        holder.bind(products[position])
    }

    override fun getItemCount(): Int = products.size

    inner class InventoryViewHolder(
        private val binding: ItemInventoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            val context = binding.root.context
            binding.tvInvInitials.text = product.initials
            ProductImageLoader.loadInto(
                imageView = binding.ivInvPhoto,
                fallbackView = binding.tvInvInitials,
                imagePath = product.imagePath
            )
            binding.tvInvName.text = product.name
            binding.tvInvSkuCategory.text = "${product.sku} • ${product.category}"

            binding.tvInvCostPrice.text = context.getString(
                R.string.label_cost_price_short,
                CurrencyFormatter.formatRupiah(product.costPrice)
            )
            binding.tvInvSellPrice.text = context.getString(
                R.string.label_sell_price_short,
                CurrencyFormatter.formatRupiah(product.price)
            )

            val marginAmount = PosCalculator.calculateMargin(product.costPrice, product.price)
            val marginPercent = PosCalculator.calculateMarginPercent(product.costPrice, product.price)
            binding.tvInvMargin.text = context.getString(
                R.string.label_margin_pill,
                CurrencyFormatter.formatRupiah(marginAmount),
                marginPercent
            )
            binding.tvInvMargin.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (marginAmount >= 0L) R.color.status_ok else R.color.status_danger
                )
            )

            when {
                product.isOutOfStock -> {
                    binding.tvInvStockBadge.text = context.getString(R.string.label_out_of_stock)
                    binding.tvInvStockBadge.setBackgroundResource(R.drawable.bg_pill_danger)
                    binding.tvInvStockBadge.setTextColor(ContextCompat.getColor(context, R.color.status_danger))
                }
                product.isLowStock -> {
                    binding.tvInvStockBadge.text = context.getString(R.string.label_stock_low_pill, product.stock)
                    binding.tvInvStockBadge.setBackgroundResource(R.drawable.bg_pill_warn)
                    binding.tvInvStockBadge.setTextColor(ContextCompat.getColor(context, R.color.status_warn))
                }
                else -> {
                    binding.tvInvStockBadge.text = context.getString(R.string.label_stock_pill, product.stock)
                    binding.tvInvStockBadge.setBackgroundResource(R.drawable.bg_pill_ok)
                    binding.tvInvStockBadge.setTextColor(ContextCompat.getColor(context, R.color.status_ok))
                }
            }

            binding.btnStockOut.isEnabled = product.stock > 0
            binding.btnStockIn.setOnClickListener { onStockInClick(product) }
            binding.btnStockOut.setOnClickListener { onStockOutClick(product) }
            binding.btnEditProduct.setOnClickListener { onEditClick(product) }
        }
    }
}
