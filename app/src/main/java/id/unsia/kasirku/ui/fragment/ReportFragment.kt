package id.unsia.kasirku.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.FragmentReportBinding
import id.unsia.kasirku.databinding.RowLowStockAlertBinding
import id.unsia.kasirku.databinding.RowTopProductBinding
import id.unsia.kasirku.ui.CategoryManageActivity
import id.unsia.kasirku.ui.DiscountManageActivity
import id.unsia.kasirku.ui.MainActivity
import id.unsia.kasirku.ui.TaxManageActivity
import id.unsia.kasirku.ui.dialog.StockDialogHelper
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.StorePreferences

class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: PosDatabaseHelper

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = PosDatabaseHelper(requireContext())
        setupBackofficeMenu()
        setupStoreSettings()
        loadReportData()
    }

    override fun onResume() {
        super.onResume()
        loadReportData()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadReportData()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBackofficeMenu() {
        binding.rowMenuCategories.setOnClickListener {
            startActivity(Intent(requireContext(), CategoryManageActivity::class.java))
        }
        binding.rowMenuDiscounts.setOnClickListener {
            startActivity(Intent(requireContext(), DiscountManageActivity::class.java))
        }
        binding.rowMenuTaxes.setOnClickListener {
            startActivity(Intent(requireContext(), TaxManageActivity::class.java))
        }
        binding.rowMenuInventory.setOnClickListener {
            (activity as? MainActivity)?.switchToTab(R.id.nav_inventory)
        }
    }

    private fun setupStoreSettings() {
        val ctx = requireContext()
        binding.etStoreName.setText(StorePreferences.getStoreName(ctx))
        binding.etStoreAddress.setText(StorePreferences.getStoreAddress(ctx))
        binding.switchDarkMode.isChecked = StorePreferences.isDarkMode(ctx)

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked != StorePreferences.isDarkMode(ctx)) {
                StorePreferences.setDarkMode(ctx, isChecked)
            }
        }

        binding.btnSaveStore.setOnClickListener {
            val name = binding.etStoreName.text?.toString().orEmpty()
            val address = binding.etStoreAddress.text?.toString().orEmpty()
            StorePreferences.saveStoreProfile(ctx, name, address)
            Snackbar.make(binding.root, R.string.msg_store_saved, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun loadReportData() {
        val transactions = dbHelper.getAllTransactions()
        val products = dbHelper.getAllProducts()
        val categories = dbHelper.getAllCategories()
        val topProducts = dbHelper.getTopSellingProducts(5)
        val activeTaxes = dbHelper.getAllTaxConfigs().count { it.isEnabled }
        val activeDiscounts = dbHelper.getAllDiscountConfigs().count { it.isEnabled }

        binding.tvMenuCatSub.text = getString(R.string.menu_cat_sub, categories.size)
        binding.tvMenuDiscSub.text = getString(R.string.menu_disc_sub, activeDiscounts)
        binding.tvMenuTaxSub.text = getString(R.string.menu_tax_sub, activeTaxes)
        binding.tvMenuInvSub.text = getString(R.string.menu_inv_sub, products.size)

        val revenue = transactions.sumOf { it.grandTotal }
        val totalCost = transactions.sumOf { PosCalculator.calculateTransactionCost(it) }
        val grossProfit = transactions.sumOf { PosCalculator.calculateTransactionGrossProfit(it) }

        binding.tvReportRevenue.text = CurrencyFormatter.formatRupiah(revenue)
        binding.tvReportTxCount.text = transactions.size.toString()
        binding.tvReportHpp.text = CurrencyFormatter.formatRupiah(totalCost)
        binding.tvReportProfit.text = CurrencyFormatter.formatRupiah(grossProfit)
        binding.tvReportProfit.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (grossProfit >= 0L) R.color.status_ok else R.color.status_danger
            )
        )

        renderLowStockAlerts(products.filter { it.isLowStock || it.isOutOfStock })
        renderTopProducts(topProducts)
    }

    private fun renderLowStockAlerts(lowProducts: List<id.unsia.kasirku.model.Product>) {
        binding.containerLowStock.removeAllViews()
        if (lowProducts.isEmpty()) {
            binding.tvEmptyLowStock.visibility = View.VISIBLE
            return
        }
        binding.tvEmptyLowStock.visibility = View.GONE

        lowProducts.forEach { product ->
            val rowBinding = RowLowStockAlertBinding.inflate(layoutInflater, binding.containerLowStock, false)
            rowBinding.tvAlertProductName.text = product.name
            rowBinding.tvAlertStockInfo.text = if (product.isOutOfStock) {
                getString(R.string.label_out_of_stock)
            } else {
                getString(R.string.label_stock_low_pill, product.stock)
            }
            rowBinding.tvAlertStockInfo.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (product.isOutOfStock) R.color.status_danger else R.color.status_warn
                )
            )
            rowBinding.btnQuickRestock.setOnClickListener {
                StockDialogHelper.showStockInDialog(
                    context = requireContext(),
                    anchorView = binding.root,
                    dbHelper = dbHelper,
                    product = product,
                    onSaved = { loadReportData() }
                )
            }
            binding.containerLowStock.addView(rowBinding.root)
        }
    }

    private fun renderTopProducts(topProducts: List<id.unsia.kasirku.model.TopProductStat>) {
        binding.containerTopProducts.removeAllViews()
        if (topProducts.isEmpty()) {
            binding.tvEmptyTopProducts.visibility = View.VISIBLE
            return
        }
        binding.tvEmptyTopProducts.visibility = View.GONE

        topProducts.forEachIndexed { index, stat ->
            val rowBinding = RowTopProductBinding.inflate(layoutInflater, binding.containerTopProducts, false)
            rowBinding.tvRank.text = "${index + 1}"
            rowBinding.tvTopName.text = stat.productName
            rowBinding.tvTopMeta.text = "${stat.category} • ${stat.totalSold} terjual"
            rowBinding.tvTopRevenue.text = CurrencyFormatter.formatRupiah(stat.totalRevenue)
            binding.containerTopProducts.addView(rowBinding.root)
        }
    }
}
