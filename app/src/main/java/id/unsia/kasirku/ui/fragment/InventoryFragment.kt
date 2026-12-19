package id.unsia.kasirku.ui.fragment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.FragmentInventoryBinding
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.ui.ProductFormActivity
import id.unsia.kasirku.ui.StockHistoryActivity
import id.unsia.kasirku.ui.adapter.InventoryAdapter
import id.unsia.kasirku.ui.dialog.StockDialogHelper
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator

class InventoryFragment : Fragment() {

    private var _binding: FragmentInventoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var inventoryAdapter: InventoryAdapter

    private var allProducts: List<Product> = emptyList()
    private var searchQuery: String = ""
    private var filterMode: Int = FILTER_ALL

    private val productFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            loadInventory()
            val message = result.data?.getStringExtra(ProductFormActivity.EXTRA_RESULT_MESSAGE)
            if (!message.isNullOrBlank()) {
                Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInventoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = PosDatabaseHelper(requireContext())
        setupHeaderActions()
        setupList()
        setupFilters()
        loadInventory()
    }

    override fun onResume() {
        super.onResume()
        loadInventory()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadInventory()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupHeaderActions() {
        binding.btnOpenMutations.setOnClickListener {
            startActivity(Intent(requireContext(), StockHistoryActivity::class.java))
        }

        binding.btnAddProduct.setOnClickListener {
            productFormLauncher.launch(Intent(requireContext(), ProductFormActivity::class.java))
        }
    }

    private fun setupList() {
        inventoryAdapter = InventoryAdapter(
            onStockInClick = { product ->
                StockDialogHelper.showStockInDialog(
                    context = requireContext(),
                    anchorView = binding.root,
                    dbHelper = dbHelper,
                    product = product,
                    onSaved = { loadInventory() }
                )
            },
            onStockOutClick = { product ->
                StockDialogHelper.showStockOutDialog(
                    context = requireContext(),
                    anchorView = binding.root,
                    dbHelper = dbHelper,
                    product = product,
                    onSaved = { loadInventory() }
                )
            },
            onEditClick = { product ->
                val intent = Intent(requireContext(), ProductFormActivity::class.java).apply {
                    putExtra(ProductFormActivity.EXTRA_EDIT_PRODUCT, product)
                }
                productFormLauncher.launch(intent)
            }
        )

        binding.rvInventory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = inventoryAdapter
        }
    }

    private fun setupFilters() {
        binding.etSearchInventory.doAfterTextChanged { editable ->
            searchQuery = editable?.toString().orEmpty().trim()
            applyFilter()
        }

        binding.chipGroupStockFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            filterMode = when (checkedIds.firstOrNull()) {
                R.id.chipStockLow -> FILTER_LOW
                R.id.chipStockOut -> FILTER_OUT
                else -> FILTER_ALL
            }
            applyFilter()
        }
    }

    private fun loadInventory() {
        allProducts = dbHelper.getAllProducts()
        val lowCount = allProducts.count { it.isLowStock || it.isOutOfStock }
        val assetValue = PosCalculator.calculateInventoryAssetValue(allProducts)

        binding.tvAssetValue.text = CurrencyFormatter.formatRupiah(assetValue)
        binding.tvTotalSku.text = allProducts.size.toString()
        binding.tvLowStockCount.text = lowCount.toString()
        binding.tvLowStockCount.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (lowCount > 0) R.color.status_warn else R.color.status_ok
            )
        )

        applyFilter()
    }

    private fun applyFilter() {
        val filtered = allProducts.filter { product ->
            val matchesStock = when (filterMode) {
                FILTER_LOW -> product.isLowStock
                FILTER_OUT -> product.isOutOfStock
                else -> true
            }
            val matchesQuery = searchQuery.isEmpty() ||
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.sku.contains(searchQuery, ignoreCase = true) ||
                product.category.contains(searchQuery, ignoreCase = true)
            matchesStock && matchesQuery
        }

        inventoryAdapter.submitList(filtered)
        binding.layoutEmptyInventory.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.rvInventory.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    companion object {
        private const val FILTER_ALL = 0
        private const val FILTER_LOW = 1
        private const val FILTER_OUT = 2
    }
}
