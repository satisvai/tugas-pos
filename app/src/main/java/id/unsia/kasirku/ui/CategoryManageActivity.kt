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
import id.unsia.kasirku.databinding.ActivityCategoryManageBinding
import id.unsia.kasirku.databinding.DialogCategoryBinding
import id.unsia.kasirku.model.Category
import id.unsia.kasirku.ui.adapter.CategoryAdapter

class CategoryManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoryManageBinding
    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var adapter: CategoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryManageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        setupToolbar()
        setupList()
        binding.btnAddCategory.setOnClickListener { showCategoryDialog(null) }
        loadCategories()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarCategory)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarCategory.setNavigationOnClickListener { finish() }
    }

    private fun setupList() {
        adapter = CategoryAdapter(
            onEdit = { category -> showCategoryDialog(category) },
            onDelete = { category -> confirmDelete(category) }
        )
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(this@CategoryManageActivity)
            adapter = this@CategoryManageActivity.adapter
        }
    }

    private fun loadCategories() {
        val list = dbHelper.getAllCategories()
        adapter.submitList(list)
        binding.tvEmptyCategories.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showCategoryDialog(existing: Category?) {
        val dlgBinding = DialogCategoryBinding.inflate(LayoutInflater.from(this))
        if (existing != null) {
            dlgBinding.etCategoryName.setText(existing.name)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (existing == null) R.string.dialog_add_category_title
                else R.string.dialog_edit_category_title
            )
            .setView(dlgBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(
                if (existing == null) R.string.action_add else R.string.action_save_changes,
                null
            )
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dlgBinding.etCategoryName.text?.toString().orEmpty().trim()
                if (name.isEmpty()) {
                    dlgBinding.tilCategoryName.error = getString(R.string.error_name_required)
                    return@setOnClickListener
                }
                dlgBinding.tilCategoryName.error = null

                if (existing == null) {
                    val inserted = dbHelper.insertCategory(name)
                    if (inserted == -1L) {
                        dlgBinding.tilCategoryName.error = getString(R.string.msg_category_exists)
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    loadCategories()
                    Snackbar.make(binding.root, R.string.msg_category_added, Snackbar.LENGTH_SHORT).show()
                } else {
                    val ok = dbHelper.renameCategory(existing.id, existing.name, name)
                    if (!ok) {
                        dlgBinding.tilCategoryName.error = getString(R.string.msg_category_exists)
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    loadCategories()
                    Snackbar.make(binding.root, R.string.msg_category_renamed, Snackbar.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(category: Category) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_delete_category_title)
            .setMessage(getString(R.string.dialog_delete_category_message, category.name))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                dbHelper.deleteCategory(category.id, category.name)
                loadCategories()
                Snackbar.make(binding.root, R.string.msg_category_deleted, Snackbar.LENGTH_SHORT).show()
            }
            .show()
    }
}
