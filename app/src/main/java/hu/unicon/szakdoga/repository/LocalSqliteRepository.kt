package hu.unicon.szakdoga.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import hu.unicon.szakdoga.analytics.AnalyticsManager
import hu.unicon.szakdoga.analytics.Stopwatch
import hu.unicon.szakdoga.data.SamplePdf
import hu.unicon.szakdoga.db.AnnouncementEntity
import hu.unicon.szakdoga.db.AppDatabase
import hu.unicon.szakdoga.db.TicketEntity
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.model.User
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.Executors

/**
 * Helyi SQLite (Room) alapú Repository.
 *
 * Mérési definíció (B4/B5): a [Stopwatch] az executor-szálon, közvetlenül az adatbázis-művelet
 * megkezdésekor indul (így az egyszálú executorban való esetleges sorban állás nem torzítja a mérést),
 * és a főszálra való visszatéréskor (`mainHandler.post`), közvetlenül a UI callback előtt áll meg –
 * pontosan úgy, ahogy a Retrofit `onResponse` is a főszálon fut le.
 */
class LocalSqliteRepository(private val context: Context) : AppRepository {
    private val db = AppDatabase.getInstance(context)
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun login(username: String, callback: (Result<User>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val userEntity = db.userDao().getUserByUsername(username)
            val isSuccess = userEntity != null

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "LOGIN", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), isSuccess, username)
                if (userEntity != null) {
                    callback(Result.success(userEntity.toModel()))
                } else {
                    callback(Result.failure(Exception("Nem található ilyen felhasználó az SQLite adatbázisban: $username")))
                }
            }
        }
    }

    override fun getCategories(callback: (Result<List<Category>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.categoryDao().getAllCategories().map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_CATEGORIES", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true)
                callback(Result.success(list))
            }
        }
    }

    override fun getMaterials(query: String?, callback: (Result<List<Material>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.materialDao().getMaterials(query).map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "SEARCH_MATERIAL", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true, query)
                callback(Result.success(list))
            }
        }
    }

    override fun getMaterialById(id: Long, callback: (Result<Material>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val item = db.materialDao().getMaterialById(id)
            val isSuccess = item != null

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_MATERIAL_BY_ID", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), isSuccess, id.toString())
                if (item != null) {
                    callback(Result.success(item.toModel()))
                } else {
                    callback(Result.failure(Exception("Nem található alkatrész az azonosítóval: $id")))
                }
            }
        }
    }

    override fun getFolders(parentId: Long?, callback: (Result<List<Folder>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.folderDao().getFoldersByParentId(parentId).map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_FOLDERS", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true, parentId?.toString())
                callback(Result.success(list))
            }
        }
    }

    override fun getDocuments(folderId: Long?, callback: (Result<List<Document>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.documentDao().getDocumentsByFolderId(folderId).map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_DOCUMENTS", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true, folderId?.toString())
                callback(Result.success(list))
            }
        }
    }

    override fun searchDocuments(query: String, callback: (Result<List<Document>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.documentDao().searchDocuments(query).map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "SEARCH_DOCUMENT", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true, query)
                callback(Result.success(list))
            }
        }
    }

    override fun downloadDocument(id: Long, callback: (Result<ResponseBody>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val pdfBytes = SamplePdf.bytes("SQLite Dokumentum #$id")
            val responseBody = pdfBytes.toResponseBody("application/pdf".toMediaTypeOrNull())

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "DOWNLOAD_DOCUMENT", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true, id.toString())
                callback(Result.success(responseBody))
            }
        }
    }

    override fun getAnnouncements(callback: (Result<List<Announcement>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val now = System.currentTimeMillis()
            val list = db.announcementDao().getActiveAnnouncements(now).map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_ANNOUNCEMENTS", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true)
                callback(Result.success(list))
            }
        }
    }

    override fun getArchivedAnnouncements(callback: (Result<List<Announcement>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.announcementDao().getArchivedAnnouncements().map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_ARCHIVED_ANNOUNCEMENTS", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true)
                callback(Result.success(list))
            }
        }
    }

    override fun createAnnouncement(
        request: CreateAnnouncementRequest,
        callback: (Result<Announcement>) -> Unit,
    ) {
        executor.execute {
            val stopwatch = Stopwatch()
            val now = System.currentTimeMillis()
            val canonicalPriority = AnnouncementPriority.fromValue(request.priority).name
            val entity = AnnouncementEntity(
                title = request.title.trim(),
                content = request.content.trim(),
                priority = canonicalPriority,
                authorName = request.authorName.trim(),
                createdAt = now,
                expiresAt = request.computeExpiresAt(now),
                isArchived = false,
            )
            val newId = db.announcementDao().insert(entity)
            val created = entity.copy(id = newId).toModel()

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    "CREATE_ANNOUNCEMENT",
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    true,
                    canonicalPriority,
                )
                callback(Result.success(created))
            }
        }
    }

    override fun setAnnouncementArchived(
        id: Long,
        archived: Boolean,
        callback: (Result<Boolean>) -> Unit,
    ) {
        executor.execute {
            val stopwatch = Stopwatch()
            val affected = db.announcementDao().setArchived(id, archived)
            val updated = affected > 0
            val opName = if (archived) "ARCHIVE_ANNOUNCEMENT" else "UNARCHIVE_ANNOUNCEMENT"

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    opName,
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    updated,
                    id.toString(),
                )
                if (updated) {
                    callback(Result.success(true))
                } else {
                    callback(Result.failure(Exception("A közlemény nem található (#$id)")))
                }
            }
        }
    }

    override fun deleteAnnouncement(id: Long, callback: (Result<Boolean>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val affected = db.announcementDao().deleteById(id)
            val deleted = affected > 0

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    "DELETE_ANNOUNCEMENT",
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    deleted,
                    id.toString(),
                )
                if (deleted) {
                    callback(Result.success(true))
                } else {
                    callback(Result.failure(Exception("A közlemény nem található (#$id)")))
                }
            }
        }
    }

    override fun getTickets(callback: (Result<List<Ticket>>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val list = db.ticketDao().getAllTickets().map { it.toModel() }

            mainHandler.post {
                AnalyticsManager.trackOperation(context, "GET_TICKETS", DataSourceMode.LOCAL_SQLITE, stopwatch.elapsedNanos(), true)
                callback(Result.success(list))
            }
        }
    }

    override fun createTicket(
        request: CreateTicketRequest,
        callback: (Result<Ticket>) -> Unit,
    ) {
        executor.execute {
            val stopwatch = Stopwatch()
            val now = System.currentTimeMillis()
            val canonicalCategory = TicketCategory.fromValue(request.category).name
            val entity = TicketEntity(
                title = request.title.trim(),
                description = request.description.trim(),
                category = canonicalCategory,
                status = TicketStatus.OPEN.name,
                reporterName = request.reporterName.trim(),
                relatedItemRef = request.relatedItemRef?.trim()?.takeIf { it.isNotEmpty() },
                handledBy = null,
                createdAt = now,
                updatedAt = now,
            )
            val newId = db.ticketDao().insert(entity)
            val created = entity.copy(id = newId).toModel()

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    "CREATE_TICKET",
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    true,
                    canonicalCategory,
                )
                callback(Result.success(created))
            }
        }
    }

    override fun updateTicketStatus(
        id: Long,
        status: TicketStatus,
        handledBy: String?,
        callback: (Result<Boolean>) -> Unit,
    ) {
        executor.execute {
            val stopwatch = Stopwatch()
            val now = System.currentTimeMillis()
            val affected = db.ticketDao().updateStatus(id, status.name, handledBy, now)
            val updated = affected > 0

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    "UPDATE_TICKET_STATUS",
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    updated,
                    "${id}:${status.name}",
                )
                if (updated) {
                    callback(Result.success(true))
                } else {
                    callback(Result.failure(Exception("A hibajegy nem található (#$id)")))
                }
            }
        }
    }

    override fun deleteTicket(id: Long, callback: (Result<Boolean>) -> Unit) {
        executor.execute {
            val stopwatch = Stopwatch()
            val affected = db.ticketDao().deleteById(id)
            val deleted = affected > 0

            mainHandler.post {
                AnalyticsManager.trackOperation(
                    context,
                    "DELETE_TICKET",
                    DataSourceMode.LOCAL_SQLITE,
                    stopwatch.elapsedNanos(),
                    deleted,
                    id.toString(),
                )
                if (deleted) {
                    callback(Result.success(true))
                } else {
                    callback(Result.failure(Exception("A hibajegy nem található (#$id)")))
                }
            }
        }
    }
}
