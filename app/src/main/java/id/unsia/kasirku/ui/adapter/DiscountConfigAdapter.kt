package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemDiscountConfigBinding
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.util.CurrencyFormatter

class DiscountConfigAdapter(
    private val onToggle: (DiscountConfig, Boolean) -> Unit,
    private val onDelete: (DiscountConfig) -> Unit
) : RecyclerView.Adapter<DiscountConfigAdapter.DiscountViewHolder>() {

    private var items: List<DiscountConfig> = emptyList()

    fun submitList(newItems: List<DiscountConfig>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiscountViewHolder {
        val binding = ItemDiscountConfigBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DiscountViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiscountViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class DiscountViewHolder(
        private val binding: ItemDiscountConfigBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(config: DiscountConfig) {
            val ctx = binding.root.context
            binding.tvDiscName.text = config.name
            binding.tvDiscValue.text = if (config.valueType == DiscountConfig.VALUE_PERCENT) {
                "${config.value}%"
            } else {
                CurrencyFormatter.formatRupiah(config.value)
            }
            binding.tvDiscScope.text = when (config.scope) {
                DiscountConfig.SCOPE_ITEM -> ctx.getString(R.string.label_scope_item)
                DiscountConfig.SCOPE_TRANSACTION -> ctx.getString(R.string.label_scope_transaction)
                else -> ctx.getString(R.string.label_scope_both)
            }

            binding.switchDiscEnabled.setOnCheckedChangeListener(null)
            binding.switchDiscEnabled.isChecked = config.isEnabled
            binding.switchDiscEnabled.setOnCheckedChangeListener { _, checked ->
                onToggle(config, checked)
            }

            binding.btnDeleteDisc.setOnClickListener { onDelete(config) }
        }
    }
}
