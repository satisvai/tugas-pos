package id.unsia.kasirku.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.ActivityProductFormBinding
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.util.CurrencyFormatter
import id.unsia.kasirku.util.PosCalculator
import id.unsia.kasirku.util.ProductImageLoader

class ProductFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductFormBinding
    private lateinit var dbHelper: PosDatabaseHelper

    private var editingProduct: Product? = null
    private var categories: List<String> = emptyList()
    private var selectedImagePath: String = ""

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val saved = ProductImageLoader.saveFromUri(this, uri)
        if (saved != null) {
            selectedImagePath = saved
            renderPhotoPreview()
        } else {
            Snackbar.make(binding.root, R.string.msg_photo_failed, Snackbar.LENGTH_SHORT).show()
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap == null) return@registerForActivityResult
        val saved = ProductImageLoader.saveFromBitmap(this, bitmap)
        if (saved != null) {
            selectedImagePath = saved
            renderPhotoPreview()
        } else {
            Snackbar.make(binding.root, R.string.msg_photo_failed, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        editingProduct = IntentCompat.getParcelableExtra(
            intent,
            EXTRA_EDIT_PRODUCT,
            Product::class.java
        )

        setupToolbar()
        setupCategoryDropdown()
        setupMarginPreview()
        setupPhotoActions()
        populateFormIfEditing()
        renderPhotoPreview()
        setupActions()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarProductForm)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarProductForm.title = if (editingProduct != null) {
            getString(R.string.title_edit_product)
        } else {
            getString(R.string.title_add_product)
        }
        binding.toolbarProductForm.setNavigationOnClickListener { finish() }
    }

    private fun setupCategoryDropdown() {
        categories = dbHelper.getAllCategories().map { it.name }.ifEmpty { listOf("Umum") }
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setText(categories.first(), false)
    }

    private fun setupMarginPreview() {
        val updatePreview = {
            val cost = CurrencyFormatter.parseAmount(binding.etProductCost.text?.toString().orEmpty())
            val sell = CurrencyFormatter.parseAmount(binding.etProductPrice.text?.toString().orEmpty())
            if (sell > 0L) {
                val margin = PosCalculator.calculateMargin(cost, sell)
                val percent = PosCalculator.calculateMarginPercent(cost, sell)
                binding.tvMarginPreview.visibility = View.VISIBLE
                binding.tvMarginPreview.text = getString(
                    R.string.label_margin_preview,
                    CurrencyFormatter.formatRupiah(margin),
                    percent
                )
                binding.tvMarginPreview.setTextColor(
                    ContextCompat.getColor(
                        this,
                        if (margin >= 0L) R.color.status_ok else R.color.status_danger
                    )
                )
            } else {
                binding.tvMarginPreview.visibility = View.GONE
            }
        }
        binding.etProductCost.doAfterTextChanged { updatePreview() }
        binding.etProductPrice.doAfterTextChanged { updatePreview() }
    }

    private fun setupPhotoActions() {
        binding.btnPickGallery.setOnClickListener {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        binding.btnTakeCamera.setOnClickListener {
            takePictureLauncher.launch(null)
        }
        binding.btnRemovePhoto.setOnClickListener {
            selectedImagePath = ""
            renderPhotoPreview()
        }
    }

    private fun renderPhotoPreview() {
        ProductImageLoader.loadInto(
            imageView = binding.ivProductPreview,
            fallbackView = binding.layoutPhotoPlaceholder,
            imagePath = selectedImagePath
        )
        binding.btnRemovePhoto.visibility = if (selectedImagePath.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun populateFormIfEditing() {
        val product = editingProduct ?: return
        selectedImagePath = product.imagePath
        binding.etProductSku.setText(product.sku)
        binding.etProductName.setText(product.name)
        binding.actvCategory.setText(product.category, false)
        binding.etProductCost.setText(product.costPrice.toString())
        binding.etProductPrice.setText(product.price.toString())
        binding.etProductMinStock.setText(product.minStock.toString())
        binding.etProductDefaultDiscount.setText(product.defaultDiscountPercent.toString())

        binding.tilProductStock.visibility = View.GONE
        binding.btnSaveProduct.text = getString(R.string.action_save_changes)
        binding.btnDeleteProduct.visibility = View.VISIBLE
    }

    private fun setupActions() {
        binding.btnSaveProduct.setOnClickListener { saveProduct() }
        binding.btnDeleteProduct.setOnClickListener { confirmDelete() }
    }

    private fun saveProduct() {
        val sku = binding.etProductSku.text?.toString().orEmpty().trim().uppercase()
        val name = binding.etProductName.text?.toString().orEmpty().trim()
        val category = binding.actvCategory.text?.toString().orEmpty().trim().ifBlank {
            categories.firstOrNull() ?: "Umum"
        }
        val costRaw = binding.etProductCost.text?.toString().orEmpty().trim()
        val costPrice = if (costRaw.isEmpty()) 0L else CurrencyFormatter.parseAmount(costRaw)
        val sellPrice = CurrencyFormatter.parseAmount(binding.etProductPrice.text?.toString().orEmpty())
        val minStock = binding.etProductMinStock.text?.toString().orEmpty().trim().toIntOrNull() ?: 5
        val defaultDiscount = (binding.etProductDefaultDiscount.text?.toString().orEmpty().trim().toIntOrNull() ?: 0).coerceIn(0, 100)
        val initialStock = binding.etProductStock.text?.toString().orEmpty().trim().toIntOrNull() ?: -1

        binding.tilProductName.error = null
        binding.tilProductPrice.error = null
        binding.tilProductStock.error = null

        var hasError = false
        if (name.isEmpty()) {
            binding.tilProductName.error = getString(R.string.error_product_name_required)
            hasError = true
        }
        if (sellPrice <= 0L) {
            binding.tilProductPrice.error = getString(R.string.error_product_price_invalid)
            hasError = true
        }
        if (editingProduct == null && initialStock < 0) {
            binding.tilProductStock.error = getString(R.string.error_product_stock_invalid)
            hasError = true
        }
        if (hasError) return

        val existing = editingProduct
        val resultMessage: String
        if (existing != null) {
            dbHelper.updateProduct(
                existing.copy(
                    sku = sku,
                    name = name,
                    category = category,
                    costPrice = costPrice,
                    price = sellPrice,
                    minStock = minStock.coerceAtLeast(1),
                    defaultDiscountPercent = defaultDiscount,
                    imagePath = selectedImagePath
                )
            )
            resultMessage = getString(R.string.msg_product_updated)
        } else {
            dbHelper.insertProduct(
                Product(
                    sku = sku,
                    name = name,
                    category = category,
                    costPrice = costPrice,
                    price = sellPrice,
                    stock = initialStock,
                    minStock = minStock.coerceAtLeast(1),
                    defaultDiscountPercent = defaultDiscount,
                    imagePath = selectedImagePath
                )
            )
            resultMessage = getString(R.string.msg_product_added)
        }

        val data = Intent().putExtra(EXTRA_RESULT_MESSAGE, resultMessage)
        setResult(RESULT_OK, data)
        finish()
    }

    private fun confirmDelete() {
        val product = editingProduct ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_product_title)
            .setMessage(getString(R.string.dialog_delete_product_message, product.name))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                dbHelper.deleteProduct(product.id)
                val data = Intent().putExtra(EXTRA_RESULT_MESSAGE, getString(R.string.msg_product_deleted))
                setResult(RESULT_OK, data)
                finish()
            }
            .show()
    }

    companion object {
        const val EXTRA_EDIT_PRODUCT = "extra_edit_product"
        const val EXTRA_RESULT_MESSAGE = "extra_result_message"
    }
}
