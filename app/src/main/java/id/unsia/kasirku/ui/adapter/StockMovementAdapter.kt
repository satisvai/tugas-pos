package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemStockMovementBinding
import id.unsia.kasirku.model.StockMovement
import id.unsia.kasirku.util.ReceiptFormatter

class StockMovementAdapter : RecyclerView.Adapter<StockMovementAdapter.MovementViewHolder>() {

    private var items: List<StockMovement> = emptyList()

    fun submitList(newItems: List<StockMovement>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovementViewHolder {
        val binding = ItemStockMovementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MovementViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MovementViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class MovementViewHolder(
        private val binding: ItemStockMovementBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(movement: StockMovement) {
            val context = binding.root.context
            binding.tvMoveProduct.text = movement.productName
            binding.tvMoveNote.text = movement.note
            binding.tvMoveDate.text = ReceiptFormatter.formatDateTime(movement.timestamp)
            binding.tvMoveStockFlow.text = "Stok: ${movement.stockBefore} -> ${movement.stockAfter}"

            val deltaText = if (movement.quantityDelta >= 0) {
                "+${movement.quantityDelta}"
            } else {
                movement.quantityDelta.toString()
            }
            binding.tvMoveDelta.text = deltaText
            binding.tvMoveType.text = movement.type

            when (movement.type) {
                StockMovement.TYPE_IN -> {
                    binding.tvMoveType.setBackgroundResource(R.drawable.bg_pill_ok)
                    binding.tvMoveType.setTextColor(ContextCompat.getColor(context, R.color.status_ok))
                    binding.tvMoveDelta.setTextColor(ContextCompat.getColor(context, R.color.status_ok))
                }
                StockMovement.TYPE_OUT -> {
                    binding.tvMoveType.setBackgroundResource(R.drawable.bg_pill_danger)
                    binding.tvMoveType.setTextColor(ContextCompat.getColor(context, R.color.status_danger))
                    binding.tvMoveDelta.setTextColor(ContextCompat.getColor(context, R.color.status_danger))
                }
                else -> {
                    binding.tvMoveType.setBackgroundResource(R.drawable.bg_pill_info)
                    binding.tvMoveType.setTextColor(ContextCompat.getColor(context, R.color.status_info))
                    binding.tvMoveDelta.setTextColor(ContextCompat.getColor(context, R.color.status_info))
                }
            }
        }
    }
}
