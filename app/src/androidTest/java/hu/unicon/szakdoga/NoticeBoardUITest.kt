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
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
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
class NoticeBoardUITest {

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
    fun workerRole_canViewAnnouncementsAndPermissionsMatrix_butCannotManageOrArchive() {
        UserSession.saveUser(context, SeedData.findUser("dolgozo")!!)

        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.btnPermissionsMatrix)).perform(click())
            onView(withText("Szerepkörök és jogosultságok")).check(matches(isDisplayed()))
            onView(withId(R.id.tvActiveRoleSubtitle)).check(matches(withSubstring("Dolgozó")))
            onView(withId(R.id.btnClosePermissions)).perform(click())

            onView(withId(R.id.uzenofalCard)).perform(click())
            Thread.sleep(400)
            onView(withId(R.id.btnNewAnnouncement))
                .check(matches(withEffectiveVisibility(Visibility.GONE)))
            onView(withId(R.id.managerControlsContainer))
                .check(matches(withEffectiveVisibility(Visibility.GONE)))
            onView(withId(R.id.announcementsRecyclerView)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun shiftManagerRole_canPublishAndSwipeRightToArchiveAnnouncement() {
        UserSession.saveUser(context, SeedData.findUser("muszakvezeto")!!)

        ActivityScenario.launch(NoticeBoardActivity::class.java).use {
            Thread.sleep(300)
            onView(withId(R.id.btnNewAnnouncement)).check(matches(isDisplayed()))
            onView(withId(R.id.btnNewAnnouncement)).perform(click())

            val uniqueTitle = "Swipe Archiv Teszt ${System.currentTimeMillis()}"
            onView(withId(R.id.etAnnouncementTitle))
                .perform(replaceText(uniqueTitle), closeSoftKeyboard())
            onView(withId(R.id.etAnnouncementContent))
                .perform(replaceText("14:00-kor sorátadás a 2-es varrodai szakaszon."), closeSoftKeyboard())
            onView(withId(R.id.rbPriorityUrgent)).perform(click())
            onView(withId(R.id.btnPublishAnnouncement)).perform(click())

            Thread.sleep(400)
            onView(withText(uniqueTitle)).check(matches(isDisplayed()))

            // Swipe right to archive
            onView(withText(uniqueTitle)).perform(swipeRight())
            Thread.sleep(400)

            // Switch to Archived tab and verify it moved there
            onView(withId(R.id.btnTabArchived)).perform(click())
            Thread.sleep(400)
            onView(withId(R.id.announcementsRecyclerView))
                .check(matches(hasDescendant(withText(uniqueTitle))))
        }
    }
}
