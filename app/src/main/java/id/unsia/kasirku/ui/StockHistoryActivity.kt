package id.unsia.kasirku.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import id.unsia.kasirku.R
import id.unsia.kasirku.data.PosDatabaseHelper
import id.unsia.kasirku.databinding.ActivityStockHistoryBinding
import id.unsia.kasirku.model.StockMovement
import id.unsia.kasirku.ui.adapter.StockMovementAdapter

class StockHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStockHistoryBinding
    private lateinit var dbHelper: PosDatabaseHelper
    private lateinit var movementAdapter: StockMovementAdapter

    private var allMovements: List<StockMovement> = emptyList()
    private var selectedType: String = TYPE_ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStockHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = PosDatabaseHelper(this)
        setupToolbar()
        setupList()
        setupFilter()
        loadMovements()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbarStockHistory)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarStockHistory.setNavigationOnClickListener { finish() }
    }

    private fun setupList() {
        movementAdapter = StockMovementAdapter()
        binding.rvStockMovements.apply {
            layoutManager = LinearLayoutManager(this@StockHistoryActivity)
            adapter = movementAdapter
        }
    }

    private fun setupFilter() {
        binding.chipGroupMovementType.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedType = when (checkedIds.firstOrNull()) {
                R.id.chipMoveIn -> StockMovement.TYPE_IN
                R.id.chipMoveOut -> StockMovement.TYPE_OUT
                R.id.chipMoveSale -> StockMovement.TYPE_SALE
                else -> TYPE_ALL
            }
            applyFilter()
        }
    }

    private fun loadMovements() {
        allMovements = dbHelper.getAllStockMovements(150)
        applyFilter()
    }

    private fun applyFilter() {
        val filtered = if (selectedType == TYPE_ALL) {
            allMovements
        } else {
            allMovements.filter { it.type == selectedType }
        }
        movementAdapter.submitList(filtered)
        binding.layoutEmptyMovements.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.rvStockMovements.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    companion object {
        private const val TYPE_ALL = "ALL"
    }
}
