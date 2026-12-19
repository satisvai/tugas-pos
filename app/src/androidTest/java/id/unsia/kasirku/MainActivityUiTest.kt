package id.unsia.kasirku

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.unsia.kasirku.ui.MainActivity
import org.hamcrest.Matcher
import org.hamcrest.Matchers.containsString
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityUiTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun addProductShowsCartBarWithItemCount() {
        onView(withId(R.id.rvProducts)).perform(
            RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnAddInitial)
            )
        )

        onView(withId(R.id.cardCartBar)).check(matches(isDisplayed()))
        onView(withId(R.id.tvCartCount)).check(matches(withText(containsString("1 item"))))
    }

    @Test
    fun searchProductFiltersCatalog() {
        onView(withId(R.id.etSearch)).perform(replaceText("Croissant"), closeSoftKeyboard())

        onView(withText("Croissant Butter")).check(matches(isDisplayed()))
    }

    @Test
    fun inventoryTabAllowsRecordingStockIn() {
        onView(withId(R.id.nav_inventory)).perform(click())
        onView(withId(R.id.rvInventory)).check(matches(isDisplayed()))

        onView(withId(R.id.rvInventory)).perform(
            RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnStockIn)
            )
        )

        onView(withId(R.id.chipAdd10)).perform(click())
        onView(withId(android.R.id.button1)).perform(click())
        onView(withId(R.id.rvInventory)).check(matches(isDisplayed()))
    }

    @Test
    fun fullCheckoutFlowNavigatesToReceiptScreen() {
        onView(withId(R.id.rvProducts)).perform(
            RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnAddInitial)
            )
        )

        onView(withId(R.id.btnCheckout)).perform(click())
        onView(withId(R.id.chipExactCash)).perform(click())
        onView(withId(R.id.btnConfirmPayment)).perform(click())
        onView(withId(android.R.id.button1)).perform(click())

        onView(withId(R.id.tvReceiptStatus)).check(matches(isDisplayed()))
        onView(withText(R.string.receipt_success_title)).check(matches(isDisplayed()))
    }

    @Test
    fun manageTabOpensBackofficeTaxAndCategoryScreens() {
        onView(withId(R.id.nav_report)).perform(click())
        onView(withId(R.id.rowMenuTaxes)).perform(click())
        onView(withText("PBJT / PB1 Restoran")).check(matches(isDisplayed()))
    }

    private fun clickChildViewWithId(viewId: Int): ViewAction {
        return object : ViewAction {
            override fun getConstraints(): Matcher<View>? = null

            override fun getDescription(): String = "Click child view with id $viewId"

            override fun perform(uiController: UiController, view: View) {
                val target = view.findViewById<View>(viewId)
                target.performClick()
            }
        }
    }
}
