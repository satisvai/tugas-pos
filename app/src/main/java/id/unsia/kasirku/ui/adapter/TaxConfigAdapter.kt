package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemTaxConfigBinding
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.util.CurrencyFormatter

class TaxConfigAdapter(
    private val onToggle: (TaxChargeConfig, Boolean) -> Unit,
    private val onDelete: (TaxChargeConfig) -> Unit
) : RecyclerView.Adapter<TaxConfigAdapter.TaxViewHolder>() {

    private var items: List<TaxChargeConfig> = emptyList()

    fun submitList(newItems: List<TaxChargeConfig>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaxViewHolder {
        val binding = ItemTaxConfigBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TaxViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaxViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class TaxViewHolder(
        private val binding: ItemTaxConfigBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(config: TaxChargeConfig) {
            val ctx = binding.root.context
            binding.tvConfigName.text = config.name
            val valueText = if (config.valueType == TaxChargeConfig.VALUE_PERCENT) {
                config.rateLabel
            } else {
                CurrencyFormatter.formatRupiah(config.value.toLong())
            }
            binding.tvConfigValue.text = valueText

            val isTax = config.category == TaxChargeConfig.CATEGORY_TAX
            binding.tvConfigCategory.text = if (isTax) {
                ctx.getString(R.string.label_type_tax)
            } else {
                ctx.getString(R.string.label_type_charge)
            }
            binding.tvConfigCategory.setBackgroundResource(
                if (isTax) R.drawable.bg_pill_info else R.drawable.bg_pill_warn
            )
            binding.tvConfigCategory.setTextColor(
                ContextCompat.getColor(ctx, if (isTax) R.color.status_info else R.color.status_warn)
            )

            binding.switchConfigEnabled.setOnCheckedChangeListener(null)
            binding.switchConfigEnabled.isChecked = config.isEnabled
            binding.switchConfigEnabled.setOnCheckedChangeListener { _, checked ->
                onToggle(config, checked)
            }

            binding.btnDeleteConfig.setOnClickListener { onDelete(config) }
        }
    }
}
