package hu.unicon.szakdoga

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MaterialSearchUITest {

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        DataSourcePreferences.setMode(context, DataSourceMode.LOCAL_SQLITE)
        RepositoryProvider.reset()
    }

    @Test
    fun materialSearchUI_elementsAreDisplayed() {
        ActivityScenario.launch(MaterialSearch::class.java).use {
            onView(withId(R.id.searchEditText)).check(matches(isDisplayed()))
            onView(withId(R.id.materialsRecyclerView)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun searchMaterial_knownSku_displaysMatchingThread() {
        ActivityScenario.launch(MaterialSearch::class.java).use {
            onView(withId(R.id.searchEditText))
                .perform(replaceText("GUT-120-RED"), closeSoftKeyboard())
            Thread.sleep(600)
            onView(withId(R.id.materialsRecyclerView))
                .check(matches(hasDescendant(withSubstring("Aman Gütermann 120"))))
        }
    }

    @Test
    fun searchMaterial_nonExistentQuery_showsEmptyState() {
        ActivityScenario.launch(MaterialSearch::class.java).use {
            onView(withId(R.id.searchEditText))
                .perform(replaceText("NINCS_ILYEN_CERNA_XYZ_999"), closeSoftKeyboard())
            Thread.sleep(600)
            onView(withId(R.id.emptyStateTextView)).check(matches(isDisplayed()))
        }
    }
}
