package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemHistoryBinding
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.ReceiptFormatter

class HistoryAdapter(
    private val onTransactionClick: (Transaction) -> Unit,
    private val onDeleteClick: (Transaction) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private var transactions: List<Transaction> = emptyList()

    fun submitList(newTransactions: List<Transaction>) {
        transactions = newTransactions
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(transactions[position])
    }

    override fun getItemCount(): Int = transactions.size

    inner class HistoryViewHolder(
        private val binding: ItemHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: Transaction) {
            val context = binding.root.context
            val itemCount = PosCalculator.totalItemCount(transaction.items)
            val profit = PosCalculator.calculateTransactionGrossProfit(transaction)

            binding.tvInvoiceNumber.text = transaction.invoiceNumber
            binding.tvTransactionDate.text = ReceiptFormatter.formatDateTime(transaction.timestamp)
            binding.tvPaymentBadge.text = transaction.paymentMethod
            binding.tvItemSummary.text = "$itemCount item"
            binding.tvProfitBadge.text = "Laba ${CurrencyFormatter.formatRupiah(profit)}"
            binding.tvProfitBadge.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (profit >= 0L) R.color.status_ok else R.color.status_danger
                )
            )
            binding.tvGrandTotal.text = CurrencyFormatter.formatRupiah(transaction.grandTotal)

            binding.root.setOnClickListener { onTransactionClick(transaction) }
            binding.btnDeleteHistory.setOnClickListener { onDeleteClick(transaction) }
        }
    }
}
