package id.unsia.kasirku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ItemCategoryBinding
import id.unsia.kasirku.model.Category

class CategoryAdapter(
    private val onEdit: (Category) -> Unit,
    private val onDelete: (Category) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    private var items: List<Category> = emptyList()

    fun submitList(newItems: List<Category>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CategoryViewHolder(
        private val binding: ItemCategoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(category: Category) {
            val ctx = binding.root.context
            binding.tvCatName.text = category.name
            binding.tvCatCount.text = ctx.getString(R.string.label_category_product_count, category.productCount)
            binding.btnEditCat.setOnClickListener { onEdit(category) }
            binding.btnDeleteCat.setOnClickListener { onDelete(category) }
        }
    }
}
