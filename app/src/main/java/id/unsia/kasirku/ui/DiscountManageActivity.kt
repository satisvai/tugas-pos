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
import id.unsia.kasirku.databinding.ActivityDiscountManageBinding
import id.unsia.kasirku.databinding.DialogAddDiscountBinding
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.ui.adapter.DiscountConfigAdapter
import id.unsia.kasirku.util.CurrencyFormatter

class DiscountManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDiscountManageBinding
    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var adapter: DiscountConfigAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiscountManageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        setupToolbar()
        setupList()
        binding.btnAddDiscount.setOnClickListener { showAddDiscountDialog() }
        loadDiscounts()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarDiscount)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarDiscount.setNavigationOnClickListener { finish() }
    }

    private fun setupList() {
        adapter = DiscountConfigAdapter(
            onToggle = { cfg, enabled ->
                dbHelper.setDiscountConfigEnabled(cfg.id, enabled)
            },
            onDelete = { cfg ->
                dbHelper.deleteDiscountConfig(cfg.id)
                loadDiscounts()
                Snackbar.make(binding.root, R.string.msg_discount_deleted, Snackbar.LENGTH_SHORT).show()
            }
        )
        binding.rvDiscounts.apply {
            layoutManager = LinearLayoutManager(this@DiscountManageActivity)
            adapter = this@DiscountManageActivity.adapter
        }
    }

    private fun loadDiscounts() {
        val list = dbHelper.getAllDiscountConfigs()
        adapter.submitList(list)
        binding.tvEmptyDiscounts.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddDiscountDialog() {
        val dlgBinding = DialogAddDiscountBinding.inflate(LayoutInflater.from(this))
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.action_add_discount)
            .setView(dlgBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_add, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dlgBinding.etDiscountName.text?.toString().orEmpty().trim()
                val rawValue = CurrencyFormatter.parseAmount(dlgBinding.etDiscountValue.text?.toString().orEmpty())
                val isPercent = dlgBinding.chipDiscPercent.isChecked

                dlgBinding.tilDiscountName.error = null
                dlgBinding.tilDiscountValue.error = null

                if (name.isEmpty()) {
                    dlgBinding.tilDiscountName.error = getString(R.string.error_name_required)
                    return@setOnClickListener
                }
                if (rawValue <= 0L) {
                    dlgBinding.tilDiscountValue.error = getString(R.string.error_value_invalid)
                    return@setOnClickListener
                }
                if (isPercent && rawValue > 100L) {
                    dlgBinding.tilDiscountValue.error = getString(R.string.error_percent_range)
                    return@setOnClickListener
                }

                val scope = when {
                    dlgBinding.chipScopeItem.isChecked -> DiscountConfig.SCOPE_ITEM
                    dlgBinding.chipScopeTx.isChecked -> DiscountConfig.SCOPE_TRANSACTION
                    else -> DiscountConfig.SCOPE_BOTH
                }
                val valueType = if (isPercent) DiscountConfig.VALUE_PERCENT else DiscountConfig.VALUE_FIXED

                dbHelper.insertDiscountConfig(
                    DiscountConfig(
                        name = name,
                        valueType = valueType,
                        value = rawValue,
                        scope = scope,
                        isEnabled = true
                    )
                )
                dialog.dismiss()
                loadDiscounts()
                Snackbar.make(binding.root, R.string.msg_discount_added, Snackbar.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }
}
