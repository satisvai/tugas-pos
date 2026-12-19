package id.unsia.kasirku.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.BottomSheetCartBinding
import id.unsia.kasirku.databinding.FragmentPosBinding
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.ui.CheckoutActivity
import id.unsia.kasirku.ui.adapter.CartSheetAdapter
import id.unsia.kasirku.ui.adapter.ProductAdapter
import id.unsia.kasirku.ui.dialog.DiscountDialogHelper
import id.unsia.kasirku.ui.dialog.DiscountSelection
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.PosLogger
import id.unsia.kasirku.util.StorePreferences

class PosFragment : Fragment() {

    private var _binding: FragmentPosBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var productAdapter: ProductAdapter

    private var allProducts: List<Product> = emptyList()
    private val cartQuantities = linkedMapOf<Long, Int>()
    private val cartDiscounts = mutableMapOf<Long, DiscountSelection>()
    private var selectedCategory: String = CATEGORY_ALL
    private var searchQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = PosDatabaseHelper(requireContext())
        setupProductList()
        setupSearch()
        setupCartBar()
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        refreshAll()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            refreshAll()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun clearCartSilently() {
        cartQuantities.clear()
        cartDiscounts.clear()
        if (_binding != null) {
            refreshAll()
        }
    }

    private fun refreshAll() {
        refreshStoreHeader()
        buildDynamicCategoryChips()
        loadProducts()
    }

    private fun refreshStoreHeader() {
        val ctx = requireContext()
        binding.tvStoreTitle.text = StorePreferences.getStoreName(ctx)
        binding.tvStoreSubtitle.text = StorePreferences.getStoreAddress(ctx)
    }

    private fun setupProductList() {
        productAdapter = ProductAdapter(
            onAddClick = { product -> incrementCart(product) },
            onRemoveClick = { product -> decrementCart(product) }
        )
        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = productAdapter
            setHasFixedSize(false)
        }
    }

    private fun setupSearch() {
        binding.etSearch.doAfterTextChanged { editable ->
            searchQuery = editable?.toString().orEmpty().trim()
            applyFilter()
        }
    }

    private fun buildDynamicCategoryChips() {
        val categories = dbHelper.getAllCategories().map { it.name }
        val names = listOf(CATEGORY_ALL) + categories
        if (selectedCategory != CATEGORY_ALL && names.none { it.equals(selectedCategory, ignoreCase = true) }) {
            selectedCategory = CATEGORY_ALL
        }

        binding.chipGroupCategory.setOnCheckedStateChangeListener(null)
        binding.chipGroupCategory.removeAllViews()

        names.forEach { catName ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = catName
                isCheckable = true
                isCheckedIconVisible = true
                isChecked = catName.equals(selectedCategory, ignoreCase = true)
            }
            binding.chipGroupCategory.addView(chip)
        }

        binding.chipGroupCategory.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            selectedCategory = if (checkedId != null) {
                group.findViewById<Chip>(checkedId)?.text?.toString() ?: CATEGORY_ALL
            } else {
                CATEGORY_ALL
            }
            applyFilter()
        }
    }

    private fun setupCartBar() {
        binding.layoutCartInfo.setOnClickListener {
            openCartBottomSheet()
        }

        binding.btnCheckout.setOnClickListener {
            launchCheckout()
        }
    }

    private fun launchCheckout() {
        val cartItems = buildCartItems()
        if (cartItems.isEmpty()) return

        PosLogger.d("Opening CheckoutActivity with ${cartItems.size} products")
        val intent = Intent(requireContext(), CheckoutActivity::class.java).apply {
            putParcelableArrayListExtra(CheckoutActivity.EXTRA_CART_ITEMS, ArrayList(cartItems))
        }
        startActivity(intent)
    }

    private fun openCartBottomSheet() {
        val items = buildCartItems()
        if (items.isEmpty()) return

        val sheet = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetCartBinding.inflate(layoutInflater)
        sheet.setContentView(sheetBinding.root)

        lateinit var cartAdapter: CartSheetAdapter

        fun updateSheetContent() {
            val latest = buildCartItems()
            if (latest.isEmpty()) {
                sheet.dismiss()
                return
            }
            cartAdapter.submitList(latest)
            val subtotal = latest.sumOf { it.subtotal }
            sheetBinding.tvSheetTotal.text = CurrencyFormatter.formatRupiah(subtotal)
        }

        cartAdapter = CartSheetAdapter(
            onAdd = { item ->
                incrementCart(item.product)
                updateSheetContent()
            },
            onRemove = { item ->
                decrementCart(item.product)
                updateSheetContent()
            },
            onDiscountClick = { item ->
                val presets = dbHelper.getEnabledItemDiscounts()
                DiscountDialogHelper.showMasterDiscountPicker(
                    context = requireContext(),
                    title = getString(R.string.dialog_item_discount_title, item.product.name),
                    presets = presets,
                    currentLabel = item.discountLabel
                ) { selection ->
                    if (selection.type == CartItem.DISCOUNT_NONE) {
                        cartDiscounts.remove(item.product.id)
                    } else {
                        cartDiscounts[item.product.id] = selection
                    }
                    refreshUi()
                    updateSheetContent()
                }
            }
        )

        sheetBinding.rvCartSheet.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = cartAdapter
        }

        sheetBinding.btnSheetClear.setOnClickListener {
            val backupQty = LinkedHashMap(cartQuantities)
            val backupDisc = HashMap(cartDiscounts)
            cartQuantities.clear()
            cartDiscounts.clear()
            refreshUi()
            sheet.dismiss()
            Snackbar.make(binding.root, R.string.msg_cart_cleared, Snackbar.LENGTH_LONG)
                .setAction(R.string.action_undo) {
                    cartQuantities.putAll(backupQty)
                    cartDiscounts.putAll(backupDisc)
                    refreshUi()
                }
                .show()
        }

        sheetBinding.btnSheetCheckout.setOnClickListener {
            sheet.dismiss()
            launchCheckout()
        }

        updateSheetContent()
        sheet.show()
    }

    private fun loadProducts() {
        allProducts = dbHelper.getAllProducts()
        pruneUnavailableCartItems()
        refreshUi()
    }

    private fun pruneUnavailableCartItems() {
        val stockById = allProducts.associate { it.id to it.stock }
        val iterator = cartQuantities.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val available = stockById[entry.key] ?: 0
            if (available <= 0) {
                cartDiscounts.remove(entry.key)
                iterator.remove()
            } else if (entry.value > available) {
                entry.setValue(available)
            }
        }
    }

    private fun incrementCart(product: Product) {
        val currentQty = cartQuantities[product.id] ?: 0
        if (currentQty >= product.stock) {
            Snackbar.make(binding.root, R.string.msg_stock_limit_reached, Snackbar.LENGTH_SHORT).show()
            return
        }
        cartQuantities[product.id] = currentQty + 1
        if (currentQty == 0 && product.defaultDiscountPercent > 0 && !cartDiscounts.containsKey(product.id)) {
            cartDiscounts[product.id] = DiscountSelection(
                type = CartItem.DISCOUNT_PERCENT,
                value = product.defaultDiscountPercent.toLong(),
                label = "Promo ${product.defaultDiscountPercent}%"
            )
        }
        refreshUi()
    }

    private fun decrementCart(product: Product) {
        val currentQty = cartQuantities[product.id] ?: 0
        if (currentQty <= 1) {
            cartQuantities.remove(product.id)
            cartDiscounts.remove(product.id)
        } else {
            cartQuantities[product.id] = currentQty - 1
        }
        refreshUi()
    }

    private fun applyFilter() {
        val filtered = allProducts.filter { product ->
            val matchesCategory = selectedCategory == CATEGORY_ALL ||
                product.category.equals(selectedCategory, ignoreCase = true)
            val matchesQuery = searchQuery.isEmpty() ||
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.sku.contains(searchQuery, ignoreCase = true) ||
                product.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        productAdapter.submitData(filtered, cartQuantities.toMap())
        binding.layoutEmptyProducts.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.rvProducts.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun refreshUi() {
        applyFilter()
        updateCartBar()
    }

    private fun updateCartBar() {
        val items = buildCartItems()
        if (items.isEmpty()) {
            binding.cardCartBar.visibility = View.GONE
            return
        }

        val totalQty = PosCalculator.totalItemCount(items)
        val subtotal = items.sumOf { it.subtotal }
        binding.cardCartBar.visibility = View.VISIBLE
        binding.tvCartCount.text = getString(R.string.label_cart_item_count, totalQty)
        binding.tvCartTotal.text = CurrencyFormatter.formatRupiah(subtotal)
    }

    private fun buildCartItems(): List<CartItem> {
        val productsById = allProducts.associateBy { it.id }
        return cartQuantities.mapNotNull { (productId, qty) ->
            val product = productsById[productId] ?: return@mapNotNull null
            if (qty <= 0) return@mapNotNull null
            val disc = cartDiscounts[productId]
            CartItem(
                product = product,
                quantity = qty,
                discountType = disc?.type ?: CartItem.DISCOUNT_NONE,
                discountValue = disc?.value ?: 0L,
                discountLabel = disc?.label.orEmpty()
            )
        }
    }

    companion object {
        const val CATEGORY_ALL = "Semua"
    }
}
