package id.unsia.kasirku.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.ActivityTaxManageBinding
import id.unsia.kasirku.databinding.DialogAddTaxBinding
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.ui.adapter.TaxConfigAdapter

class TaxManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaxManageBinding
    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var adapter: TaxConfigAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaxManageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        setupToolbar()
        setupList()
        binding.btnAddTax.setOnClickListener { showAddTaxDialog() }
        loadTaxes()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarTax)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarTax.setNavigationOnClickListener { finish() }
    }

    private fun setupList() {
        adapter = TaxConfigAdapter(
            onToggle = { cfg, enabled ->
                dbHelper.setTaxConfigEnabled(cfg.id, enabled)
            },
            onDelete = { cfg ->
                dbHelper.deleteTaxConfig(cfg.id)
                loadTaxes()
                Snackbar.make(binding.root, R.string.msg_tax_deleted, Snackbar.LENGTH_SHORT).show()
            }
        )
        binding.rvTaxes.apply {
            layoutManager = LinearLayoutManager(this@TaxManageActivity)
            adapter = this@TaxManageActivity.adapter
        }
    }

    private fun loadTaxes() {
        val list = dbHelper.getAllTaxConfigs()
        adapter.submitList(list)
        binding.tvEmptyTaxes.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddTaxDialog() {
        val dlgBinding = DialogAddTaxBinding.inflate(LayoutInflater.from(this))
        dlgBinding.chipCategoryTax.setOnCheckedChangeListener { _, isChecked ->
            dlgBinding.chipGroupTaxMode.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.action_add_tax_charge)
            .setView(dlgBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_add, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dlgBinding.etTaxName.text?.toString().orEmpty().trim()
                val rawValue = dlgBinding.etTaxValue.text?.toString().orEmpty().trim().replace(',', '.')
                val parsedValue = rawValue.toDoubleOrNull() ?: 0.0
                val isPercent = dlgBinding.chipTaxPercent.isChecked

                dlgBinding.tilTaxName.error = null
                dlgBinding.tilTaxValue.error = null

                if (name.isEmpty()) {
                    dlgBinding.tilTaxName.error = getString(R.string.error_name_required)
                    return@setOnClickListener
                }
                if (parsedValue <= 0.0) {
                    dlgBinding.tilTaxValue.error = getString(R.string.error_value_invalid)
                    return@setOnClickListener
                }
                if (isPercent && parsedValue > 100.0) {
                    dlgBinding.tilTaxValue.error = getString(R.string.error_percent_range)
                    return@setOnClickListener
                }

                val isTax = dlgBinding.chipCategoryTax.isChecked
                val category = if (isTax) TaxChargeConfig.CATEGORY_TAX else TaxChargeConfig.CATEGORY_CHARGE
                val valueType = if (isPercent) TaxChargeConfig.VALUE_PERCENT else TaxChargeConfig.VALUE_FIXED
                val isInclusive = isTax && isPercent && dlgBinding.chipTaxInclusive.isChecked

                dbHelper.insertTaxConfig(
                    TaxChargeConfig(
                        name = name,
                        category = category,
                        valueType = valueType,
                        value = parsedValue,
                        isInclusive = isInclusive,
                        isEnabled = true
                    )
                )
                dialog.dismiss()
                loadTaxes()
                Snackbar.make(binding.root, R.string.msg_tax_added, Snackbar.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }
}
