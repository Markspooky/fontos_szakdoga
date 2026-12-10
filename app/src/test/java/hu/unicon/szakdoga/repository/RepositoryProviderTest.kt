package hu.unicon.szakdoga.repository

import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.model.User
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

class RepositoryProviderTest {

    private class StubRepository(val mode: DataSourceMode) : AppRepository {
        override fun login(username: String, callback: (Result<User>) -> Unit) = Unit
        override fun getCategories(callback: (Result<List<Category>>) -> Unit) = Unit
        override fun getMaterials(query: String?, callback: (Result<List<Material>>) -> Unit) = Unit
        override fun getMaterialById(id: Long, callback: (Result<Material>) -> Unit) = Unit
        override fun getFolders(parentId: Long?, callback: (Result<List<Folder>>) -> Unit) = Unit
        override fun getDocuments(folderId: Long?, callback: (Result<List<Document>>) -> Unit) = Unit
        override fun searchDocuments(query: String, callback: (Result<List<Document>>) -> Unit) = Unit
        override fun downloadDocument(id: Long, callback: (Result<ResponseBody>) -> Unit) = Unit
        override fun getAnnouncements(callback: (Result<List<Announcement>>) -> Unit) = Unit
        override fun getArchivedAnnouncements(callback: (Result<List<Announcement>>) -> Unit) = Unit
        override fun createAnnouncement(request: CreateAnnouncementRequest, callback: (Result<Announcement>) -> Unit) = Unit
        override fun setAnnouncementArchived(id: Long, archived: Boolean, callback: (Result<Boolean>) -> Unit) = Unit
        override fun deleteAnnouncement(id: Long, callback: (Result<Boolean>) -> Unit) = Unit
        override fun getTickets(callback: (Result<List<Ticket>>) -> Unit) = Unit
        override fun createTicket(request: CreateTicketRequest, callback: (Result<Ticket>) -> Unit) = Unit
        override fun updateTicketStatus(id: Long, status: TicketStatus, handledBy: String?, callback: (Result<Boolean>) -> Unit) = Unit
        override fun deleteTicket(id: Long, callback: (Result<Boolean>) -> Unit) = Unit
    }

    @Before
    fun setUp() {
        RepositoryProvider.reset()
    }

    @After
    fun tearDown() {
        RepositoryProvider.reset()
    }

    @Test
    fun dataSourceModeEnum_hasExpectedDisplayNames() {
        assertEquals("Oracle DB (REST API)", DataSourceMode.ORACLE_REST.displayName)
        assertEquals("Helyi SQLite Adatbázis", DataSourceMode.LOCAL_SQLITE.displayName)
    }

    @Test
    fun getRepository_cachesInstanceForSameMode_andRecreatesOnModeSwitchOrReset() {
        var creations = 0
        val factory: (DataSourceMode) -> AppRepository = { mode ->
            creations++
            StubRepository(mode)
        }

        val first = RepositoryProvider.getRepository(DataSourceMode.ORACLE_REST, factory)
        val second = RepositoryProvider.getRepository(DataSourceMode.ORACLE_REST, factory)
        assertSame(first, second)
        assertEquals(1, creations)

        val sqliteRepo = RepositoryProvider.getRepository(DataSourceMode.LOCAL_SQLITE, factory)
        assertNotSame(first, sqliteRepo)
        assertEquals(DataSourceMode.LOCAL_SQLITE, (sqliteRepo as StubRepository).mode)
        assertEquals(2, creations)

        RepositoryProvider.reset()
        val afterReset = RepositoryProvider.getRepository(DataSourceMode.LOCAL_SQLITE, factory)
        assertNotSame(sqliteRepo, afterReset)
        assertEquals(3, creations)
    }
}
