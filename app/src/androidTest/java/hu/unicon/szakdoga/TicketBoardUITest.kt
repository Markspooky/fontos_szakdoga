package hu.unicon.szakdoga

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.swipeRight
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.data.SeedData
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TicketBoardUITest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DataSourcePreferences.setMode(context, DataSourceMode.LOCAL_SQLITE)
        RepositoryProvider.reset()
    }

    @After
    fun tearDown() {
        UserSession.logout(context)
        RepositoryProvider.reset()
    }

    @Test
    fun workerRole_canSubmitNewTicket_butSwipeHintIsHidden() {
        UserSession.saveUser(context, SeedData.findUser("dolgozo")!!)

        ActivityScenario.launch(TicketBoardActivity::class.java).use {
            Thread.sleep(300)
            onView(withId(R.id.btnNewTicket)).check(matches(isDisplayed()))
            onView(withId(R.id.tvTicketSwipeHint))
                .check(matches(withEffectiveVisibility(Visibility.GONE)))

            val uniqueTitle = "Cérnahiány Teszt ${System.currentTimeMillis()}"
            onView(withId(R.id.btnNewTicket)).perform(click())
            onView(withId(R.id.etTicketTitle))
                .perform(replaceText(uniqueTitle), closeSoftKeyboard())
            onView(withId(R.id.etTicketDescription))
                .perform(replaceText("3-as varrógépnél elfogyott a fehér overlock cérna."), closeSoftKeyboard())
            onView(withId(R.id.btnSubmitTicket)).perform(click())

            Thread.sleep(400)
            onView(withId(R.id.ticketsRecyclerView))
                .check(matches(hasDescendant(withText(uniqueTitle))))
        }
    }

    @Test
    fun shiftManagerRole_canSwipeRightToResolveTicket() {
        UserSession.saveUser(context, SeedData.findUser("muszakvezeto")!!)

        ActivityScenario.launch(TicketBoardActivity::class.java).use {
            Thread.sleep(300)
            onView(withId(R.id.tvTicketSwipeHint)).check(matches(isDisplayed()))

            val uniqueTitle = "Géphiba Swipe Teszt ${System.currentTimeMillis()}"
            onView(withId(R.id.btnNewTicket)).perform(click())
            onView(withId(R.id.rbCatMachine)).perform(click())
            onView(withId(R.id.etTicketTitle))
                .perform(replaceText(uniqueTitle), closeSoftKeyboard())
            onView(withId(R.id.etTicketDescription))
                .perform(replaceText("Szálvágó kés cseréje szükséges."), closeSoftKeyboard())
            onView(withId(R.id.btnSubmitTicket)).perform(click())

            Thread.sleep(400)
            onView(withText(uniqueTitle)).perform(swipeRight())
            Thread.sleep(400)

            onView(withId(R.id.btnFilterResolved)).perform(click())
            Thread.sleep(400)
            onView(withId(R.id.ticketsRecyclerView))
                .check(matches(hasDescendant(withText(uniqueTitle))))
        }
    }
}
