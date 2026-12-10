package hu.unicon.szakdoga.repository

import android.content.Context
import hu.unicon.szakdoga.analytics.AnalyticsManager
import hu.unicon.szakdoga.analytics.Stopwatch
import hu.unicon.szakdoga.api.ApiClient
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.ArchiveAnnouncementRequest
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.model.UpdateTicketStatusRequest
import hu.unicon.szakdoga.model.User
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RemoteOracleRepository(private val context: Context) : AppRepository {

    override fun login(username: String, callback: (Result<User>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).login(username),
            operationType = "LOGIN",
            queryText = username,
            errorMessage = { code -> "Sikertelen bejelentkezés (HTTP $code)" },
            callback = callback,
        )
    }

    override fun getCategories(callback: (Result<List<Category>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getCategories(),
            operationType = "GET_CATEGORIES",
            errorMessage = { "Hiba a kategóriák lekérésekor" },
            callback = callback,
        )
    }

    override fun getMaterials(query: String?, callback: (Result<List<Material>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getMaterials(query),
            operationType = "SEARCH_MATERIAL",
            queryText = query,
            errorMessage = { "Hiba az anyagok lekérésekor" },
            callback = callback,
        )
    }

    override fun getMaterialById(id: Long, callback: (Result<Material>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getMaterialById(id),
            operationType = "GET_MATERIAL_BY_ID",
            queryText = id.toString(),
            errorMessage = { "Material nem található" },
            callback = callback,
        )
    }

    override fun getFolders(parentId: Long?, callback: (Result<List<Folder>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getFolders(parentId),
            operationType = "GET_FOLDERS",
            queryText = parentId?.toString(),
            errorMessage = { "Hiba a mappák lekérésekor" },
            callback = callback,
        )
    }

    override fun getDocuments(folderId: Long?, callback: (Result<List<Document>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getDocuments(folderId),
            operationType = "GET_DOCUMENTS",
            queryText = folderId?.toString(),
            errorMessage = { "Hiba a dokumentumok lekérésekor" },
            callback = callback,
        )
    }

    override fun searchDocuments(query: String, callback: (Result<List<Document>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).searchDocuments(query),
            operationType = "SEARCH_DOCUMENT",
            queryText = query,
            errorMessage = { "Hiba a kereséskor" },
            callback = callback,
        )
    }

    override fun downloadDocument(id: Long, callback: (Result<ResponseBody>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).downloadDocument(id),
            operationType = "DOWNLOAD_DOCUMENT",
            queryText = id.toString(),
            errorMessage = { "Hiba a fájl letöltésekor" },
            callback = callback,
        )
    }

    override fun getAnnouncements(callback: (Result<List<Announcement>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getAnnouncements(archived = false),
            operationType = "GET_ANNOUNCEMENTS",
            errorMessage = { "Hiba a közlemények lekérésekor" },
            callback = callback,
        )
    }

    override fun getArchivedAnnouncements(callback: (Result<List<Announcement>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getAnnouncements(archived = true),
            operationType = "GET_ARCHIVED_ANNOUNCEMENTS",
            errorMessage = { "Hiba az archivált közlemények lekérésekor" },
            callback = callback,
        )
    }

    override fun createAnnouncement(
        request: CreateAnnouncementRequest,
        callback: (Result<Announcement>) -> Unit,
    ) {
        enqueueTracked(
            call = ApiClient.getService(context).createAnnouncement(request),
            operationType = "CREATE_ANNOUNCEMENT",
            queryText = request.priority,
            errorMessage = { "Hiba a közlemény mentésekor" },
            callback = callback,
        )
    }

    override fun setAnnouncementArchived(
        id: Long,
        archived: Boolean,
        callback: (Result<Boolean>) -> Unit,
    ) {
        enqueueTracked(
            call = ApiClient.getService(context).archiveAnnouncement(
                id,
                ArchiveAnnouncementRequest(archived),
            ),
            operationType = if (archived) "ARCHIVE_ANNOUNCEMENT" else "UNARCHIVE_ANNOUNCEMENT",
            queryText = id.toString(),
            errorMessage = { "Hiba az archiválás során" },
            callback = { result -> callback(result.map { it.updated }) },
        )
    }

    override fun deleteAnnouncement(id: Long, callback: (Result<Boolean>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).deleteAnnouncement(id),
            operationType = "DELETE_ANNOUNCEMENT",
            queryText = id.toString(),
            errorMessage = { "Hiba a közlemény törlésekor" },
            callback = { result -> callback(result.map { it.deleted }) },
        )
    }

    override fun getTickets(callback: (Result<List<Ticket>>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).getTickets(),
            operationType = "GET_TICKETS",
            errorMessage = { "Hiba a hibajegyek lekérésekor" },
            callback = callback,
        )
    }

    override fun createTicket(
        request: CreateTicketRequest,
        callback: (Result<Ticket>) -> Unit,
    ) {
        enqueueTracked(
            call = ApiClient.getService(context).createTicket(request),
            operationType = "CREATE_TICKET",
            queryText = request.category,
            errorMessage = { "Hiba a hibajegy beküldésekor" },
            callback = callback,
        )
    }

    override fun updateTicketStatus(
        id: Long,
        status: TicketStatus,
        handledBy: String?,
        callback: (Result<Boolean>) -> Unit,
    ) {
        enqueueTracked(
            call = ApiClient.getService(context).updateTicketStatus(
                id,
                UpdateTicketStatusRequest(status = status.name, handledBy = handledBy),
            ),
            operationType = "UPDATE_TICKET_STATUS",
            queryText = "${id}:${status.name}",
            errorMessage = { "Hiba a státusz módosításakor" },
            callback = { result -> callback(result.map { it.updated }) },
        )
    }

    override fun deleteTicket(id: Long, callback: (Result<Boolean>) -> Unit) {
        enqueueTracked(
            call = ApiClient.getService(context).deleteTicket(id),
            operationType = "DELETE_TICKET",
            queryText = id.toString(),
            errorMessage = { "Hiba a hibajegy törlésekor" },
            callback = { result -> callback(result.map { it.deleted }) },
        )
    }

    private fun <T : Any> enqueueTracked(
        call: Call<T>,
        operationType: String,
        queryText: String? = null,
        errorMessage: (Int) -> String,
        callback: (Result<T>) -> Unit,
    ) {
        val stopwatch = Stopwatch()
        call.enqueue(object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                val durationNs = stopwatch.elapsedNanos()
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    AnalyticsManager.trackOperation(context, operationType, DataSourceMode.ORACLE_REST, durationNs, true, queryText)
                    callback(Result.success(body))
                } else {
                    AnalyticsManager.trackOperation(context, operationType, DataSourceMode.ORACLE_REST, durationNs, false, queryText)
                    callback(Result.failure(Exception(errorMessage(response.code()))))
                }
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                val durationNs = stopwatch.elapsedNanos()
                AnalyticsManager.trackOperation(context, operationType, DataSourceMode.ORACLE_REST, durationNs, false, queryText)
                callback(Result.failure(t))
            }
        })
    }
}
