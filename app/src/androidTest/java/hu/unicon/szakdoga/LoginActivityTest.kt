package hu.unicon.szakdoga

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoginActivityTest {

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        UserSession.logout(context)
        DataSourcePreferences.setMode(context, DataSourceMode.LOCAL_SQLITE)
        RepositoryProvider.reset()
    }

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        UserSession.logout(context)
        RepositoryProvider.reset()
    }

    @Test
    fun loginUI_elementsAreDisplayed() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.usernameEditText)).check(matches(isDisplayed()))
            onView(withId(R.id.btnLogin)).check(matches(isDisplayed()))
            onView(withId(R.id.btnQuickAdmin)).check(matches(isDisplayed()))
            onView(withId(R.id.btnQuickMuszi)).check(matches(isDisplayed()))
            onView(withId(R.id.btnQuickWorker)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun quickLoginAdmin_navigatesToMainAndShowsAdminConfigButton() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.btnQuickAdmin)).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.userBadgeTextView)).check(matches(withSubstring("(Admin)")))
            onView(withId(R.id.load_config_button)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun quickLoginWorker_hidesAdminConfigButton_rbac() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.btnQuickWorker)).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.userBadgeTextView)).check(matches(withSubstring("(Dolgozó)")))
            onView(withId(R.id.load_config_button)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }

    @Test
    fun quickLoginMuszakvezeto_displaysMuszakvezetoBadge_regressionB2() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.btnQuickMuszi)).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.userBadgeTextView)).check(matches(withSubstring("(Műszakvezető)")))
            onView(withId(R.id.load_config_button)).check(matches(withEffectiveVisibility(Visibility.GONE)))
        }
    }

    @Test
    fun manualLogin_typeUsernameAndClick_navigatesToMain() {
        ActivityScenario.launch(LoginActivity::class.java).use {
            onView(withId(R.id.usernameEditText))
                .perform(typeText("admin"), closeSoftKeyboard())
            onView(withId(R.id.btnLogin)).perform(click())
            Thread.sleep(500)
            onView(withId(R.id.userBadgeTextView)).check(matches(withSubstring("Rendszergazda")))
        }
    }
}
