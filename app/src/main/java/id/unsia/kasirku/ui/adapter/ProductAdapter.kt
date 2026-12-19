package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemProductBinding
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.ProductImageLoader

class ProductAdapter(
    private val onAddClick: (Product) -> Unit,
    private val onRemoveClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private var products: List<Product> = emptyList()
    private var cartQuantities: Map<Long, Int> = emptyMap()

    fun submitData(newProducts: List<Product>, newCartQuantities: Map<Long, Int>) {
        products = newProducts
        cartQuantities = newCartQuantities
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        val qty = cartQuantities[product.id] ?: 0
        holder.bind(product, qty)
    }

    override fun getItemCount(): Int = products.size

    inner class ProductViewHolder(
        private val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product, quantityInCart: Int) {
            val context = binding.root.context
            binding.tvInitials.text = product.initials
            ProductImageLoader.loadInto(
                imageView = binding.ivProductPhoto,
                fallbackView = binding.tvInitials,
                imagePath = product.imagePath
            )

            binding.tvProductName.text = product.name
            binding.tvProductMeta.text = "${product.category} • ${product.sku}"
            binding.tvProductPrice.text = CurrencyFormatter.formatRupiah(product.price)

            when {
                product.isOutOfStock -> {
                    binding.tvStockPill.text = context.getString(R.string.label_out_of_stock)
                    binding.tvStockPill.setBackgroundResource(R.drawable.bg_pill_danger)
                    binding.tvStockPill.setTextColor(ContextCompat.getColor(context, R.color.status_danger))
                }
                product.isLowStock -> {
                    binding.tvStockPill.text = context.getString(R.string.label_stock_low_pill, product.stock)
                    binding.tvStockPill.setBackgroundResource(R.drawable.bg_pill_warn)
                    binding.tvStockPill.setTextColor(ContextCompat.getColor(context, R.color.status_warn))
                }
                else -> {
                    binding.tvStockPill.text = context.getString(R.string.label_stock_pill, product.stock)
                    binding.tvStockPill.setBackgroundResource(R.drawable.bg_pill_ok)
                    binding.tvStockPill.setTextColor(ContextCompat.getColor(context, R.color.status_ok))
                }
            }

            val canAddMore = quantityInCart < product.stock

            if (quantityInCart > 0) {
                binding.btnAddInitial.visibility = View.GONE
                binding.layoutQtyStepper.visibility = View.VISIBLE
                binding.tvQtyCount.text = quantityInCart.toString()
                binding.btnPlus.isEnabled = canAddMore
                binding.cardProduct.strokeWidth = context.resources.getDimensionPixelSize(R.dimen.card_selected_stroke)
                binding.cardProduct.strokeColor = ContextCompat.getColor(context, R.color.brand_accent)
            } else {
                binding.btnAddInitial.visibility = View.VISIBLE
                binding.layoutQtyStepper.visibility = View.GONE
                binding.btnAddInitial.isEnabled = !product.isOutOfStock
                binding.btnAddInitial.text = if (product.isOutOfStock) {
                    context.getString(R.string.label_out_of_stock)
                } else {
                    context.getString(R.string.action_add)
                }
                binding.cardProduct.strokeWidth = context.resources.getDimensionPixelSize(R.dimen.card_default_stroke)
                binding.cardProduct.strokeColor = ContextCompat.getColor(context, R.color.surface_outline)
            }

            binding.cardProduct.setOnClickListener {
                if (!product.isOutOfStock) onAddClick(product)
            }
            binding.btnAddInitial.setOnClickListener { onAddClick(product) }
            binding.btnPlus.setOnClickListener { onAddClick(product) }
            binding.btnMinus.setOnClickListener { onRemoveClick(product) }
        }
    }
}
