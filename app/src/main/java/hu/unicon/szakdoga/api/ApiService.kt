package hu.unicon.szakdoga.api

import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.ArchiveAnnouncementRequest
import hu.unicon.szakdoga.model.ArchiveResponse
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.DeleteResponse
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.StatusUpdateResponse
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.UpdateTicketStatusRequest
import hu.unicon.szakdoga.model.User
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiService {

    @GET("login")
    fun login(@Query("username") username: String): Call<User>

    @GET("categories")
    fun getCategories(): Call<List<Category>>

    @GET("materials")
    fun getMaterials(@Query("search") search: String? = null): Call<List<Material>>

    @GET("materials/{id}")
    fun getMaterialById(@Path("id") id: Long): Call<Material>

    @GET("folders")
    fun getFolders(@Query("parentId") parentId: Long? = null): Call<List<Folder>>

    @GET("documents")
    fun getDocuments(@Query("folderId") folderId: Long? = null): Call<List<Document>>

    @GET("documents/search")
    fun searchDocuments(@Query("query") query: String): Call<List<Document>>

    @GET("documents/{id}/download")
    @Streaming
    fun downloadDocument(@Path("id") id: Long): Call<ResponseBody>

    @GET("announcements")
    fun getAnnouncements(@Query("archived") archived: Boolean = false): Call<List<Announcement>>

    @POST("announcements")
    fun createAnnouncement(@Body request: CreateAnnouncementRequest): Call<Announcement>

    @PATCH("announcements/{id}/archive")
    fun archiveAnnouncement(
        @Path("id") id: Long,
        @Body request: ArchiveAnnouncementRequest,
    ): Call<ArchiveResponse>

    @DELETE("announcements/{id}")
    fun deleteAnnouncement(@Path("id") id: Long): Call<DeleteResponse>

    @GET("tickets")
    fun getTickets(): Call<List<Ticket>>

    @POST("tickets")
    fun createTicket(@Body request: CreateTicketRequest): Call<Ticket>

    @PATCH("tickets/{id}/status")
    fun updateTicketStatus(
        @Path("id") id: Long,
        @Body request: UpdateTicketStatusRequest,
    ): Call<StatusUpdateResponse>

    @DELETE("tickets/{id}")
    fun deleteTicket(@Path("id") id: Long): Call<DeleteResponse>
}
