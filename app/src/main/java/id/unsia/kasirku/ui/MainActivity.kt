package id.unsia.kasirku.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import id.unsia.kasirku.R
import id.unsia.kasirku.databinding.ActivityMainBinding
import id.unsia.kasirku.ui.fragment.HistoryFragment
import id.unsia.kasirku.ui.fragment.InventoryFragment
import id.unsia.kasirku.ui.fragment.PosFragment
import id.unsia.kasirku.ui.fragment.ReportFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentTabId: Int = R.id.nav_pos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        currentTabId = savedInstanceState?.getInt(KEY_SELECTED_TAB, R.id.nav_pos) ?: R.id.nav_pos
        setupBottomNavigation()

        if (savedInstanceState == null) {
            showFragment(PosFragment(), TAG_POS)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED_TAB, currentTabId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_CLEAR_CART, false)) {
            binding.bottomNav.selectedItemId = R.id.nav_pos
            val posFragment = supportFragmentManager.findFragmentByTag(TAG_POS) as? PosFragment
            posFragment?.clearCartSilently()
        }
    }

    fun switchToTab(menuItemId: Int) {
        binding.bottomNav.selectedItemId = menuItemId
    }

    private fun setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            currentTabId = item.itemId
            when (item.itemId) {
                R.id.nav_pos -> showFragment(PosFragment(), TAG_POS)
                R.id.nav_inventory -> showFragment(InventoryFragment(), TAG_INVENTORY)
                R.id.nav_history -> showFragment(HistoryFragment(), TAG_HISTORY)
                R.id.nav_report -> showFragment(ReportFragment(), TAG_REPORT)
                else -> return@setOnItemSelectedListener false
            }
            true
        }
    }

    private fun showFragment(fragment: Fragment, tag: String) {
        val existing = supportFragmentManager.findFragmentByTag(tag)
        val transaction = supportFragmentManager.beginTransaction()
        supportFragmentManager.fragments.forEach { active ->
            if (active != existing) {
                transaction.hide(active)
            }
        }
        if (existing != null) {
            transaction.show(existing)
        } else {
            transaction.add(R.id.fragmentContainer, fragment, tag)
        }
        transaction.commit()
    }

    companion object {
        const val EXTRA_CLEAR_CART = "extra_clear_cart"
        private const val KEY_SELECTED_TAB = "key_selected_tab"
        private const val TAG_POS = "tab_pos"
        private const val TAG_INVENTORY = "tab_inventory"
        private const val TAG_HISTORY = "tab_history"
        private const val TAG_REPORT = "tab_report"
    }
}
