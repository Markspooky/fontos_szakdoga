package hu.unicon.szakdoga

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchPDFUITest {

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        DataSourcePreferences.setMode(context, DataSourceMode.LOCAL_SQLITE)
        RepositoryProvider.reset()
    }

    @Test
    fun pdfSearchUI_elementsAndRootFoldersAreDisplayed() {
        ActivityScenario.launch(SearchPDF::class.java).use {
            Thread.sleep(500)
            onView(withId(R.id.searchEditText)).check(matches(isDisplayed()))
            onView(withId(R.id.explorerRecyclerView)).check(matches(isDisplayed()))
            onView(withId(R.id.breadcrumbChipGroup)).check(matches(isDisplayed()))
            onView(withId(R.id.explorerRecyclerView))
                .check(matches(hasDescendant(withText("Tervek és Szabásminták"))))
        }
    }

    @Test
    fun folderNavigation_opensSubfolderUpdatesBreadcrumbAndNavigatesBack() {
        ActivityScenario.launch(SearchPDF::class.java).use {
            Thread.sleep(500)
            onView(withText("Tervek és Szabásminták")).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.breadcrumbChipGroup))
                .check(matches(hasDescendant(withSubstring("Tervek és Szabásminták"))))
            onView(withText("Vissza")).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.explorerRecyclerView))
                .check(matches(hasDescendant(withText("Műszaki Dokumentációk"))))
        }
    }

    @Test
    fun searchPdf_matchingQuery_displaysDocumentResult() {
        ActivityScenario.launch(SearchPDF::class.java).use {
            onView(withId(R.id.searchEditText))
                .perform(replaceText("Gütermann"), closeSoftKeyboard())
            Thread.sleep(600)
            onView(withId(R.id.explorerRecyclerView))
                .check(matches(hasDescendant(withSubstring("Cérna Specifikáció - Gütermann"))))
        }
    }
}
