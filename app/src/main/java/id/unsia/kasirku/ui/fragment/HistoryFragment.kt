package id.unsia.kasirku.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.FragmentHistoryBinding
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.ui.CheckoutActivity
import id.unsia.kasirku.ui.ReceiptActivity
import id.unsia.kasirku.ui.adapter.HistoryAdapter
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var historyAdapter: HistoryAdapter

    private var allTransactions: List<Transaction> = emptyList()
    private var selectedMethod: String = METHOD_ALL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = PosDatabaseHelper(requireContext())
        setupList()
        setupFilters()
        binding.btnClearAllHistory.setOnClickListener { confirmClearAll() }
        loadHistory()
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadHistory()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupList() {
        historyAdapter = HistoryAdapter(
            onTransactionClick = { tx -> openReceipt(tx) },
            onDeleteClick = { tx -> confirmDeleteSingle(tx) }
        )
        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }
    }

    private fun setupFilters() {
        binding.chipGroupHistoryMethod.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedMethod = when (checkedIds.firstOrNull()) {
                R.id.chipHistoryCash -> CheckoutActivity.METHOD_CASH
                R.id.chipHistoryQris -> CheckoutActivity.METHOD_QRIS
                R.id.chipHistoryTransfer -> CheckoutActivity.METHOD_TRANSFER
                else -> METHOD_ALL
            }
            applyFilter()
        }
    }

    private fun loadHistory() {
        allTransactions = dbHelper.getAllTransactions()
        val totalRevenue = allTransactions.sumOf { it.grandTotal }
        val totalProfit = allTransactions.sumOf { PosCalculator.calculateTransactionGrossProfit(it) }

        binding.tvHistoryRevenue.text = CurrencyFormatter.formatRupiah(totalRevenue)
        binding.tvHistoryProfit.text = CurrencyFormatter.formatRupiah(totalProfit)
        binding.btnClearAllHistory.visibility = if (allTransactions.isEmpty()) View.GONE else View.VISIBLE

        applyFilter()
    }

    private fun applyFilter() {
        val filtered = if (selectedMethod == METHOD_ALL) {
            allTransactions
        } else {
            allTransactions.filter { it.paymentMethod.equals(selectedMethod, ignoreCase = true) }
        }

        historyAdapter.submitList(filtered)
        binding.layoutEmptyHistory.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.rvHistory.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun openReceipt(transaction: Transaction) {
        val intent = Intent(requireContext(), ReceiptActivity::class.java).apply {
            putExtra(ReceiptActivity.EXTRA_TRANSACTION, transaction)
            putExtra(ReceiptActivity.EXTRA_FROM_CHECKOUT, false)
        }
        startActivity(intent)
    }

    private fun confirmDeleteSingle(transaction: Transaction) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_delete_history_title)
            .setMessage(getString(R.string.dialog_delete_history_message, transaction.invoiceNumber))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                dbHelper.deleteTransaction(transaction.id)
                loadHistory()
                Snackbar.make(binding.root, R.string.msg_history_deleted, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun confirmClearAll() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_clear_all_history_title)
            .setMessage(R.string.dialog_clear_all_history_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                dbHelper.clearAllTransactions()
                loadHistory()
                Snackbar.make(binding.root, R.string.msg_all_history_cleared, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }

    companion object {
        private const val METHOD_ALL = "Semua"
    }
}
