package hu.unicon.szakdoga

import com.google.gson.Gson
import hu.unicon.szakdoga.data.SamplePdf
import hu.unicon.szakdoga.data.SeedData
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.ArchiveAnnouncementRequest
import hu.unicon.szakdoga.model.ArchiveResponse
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.DeleteResponse
import hu.unicon.szakdoga.model.StatusUpdateResponse
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.model.UpdateTicketStatusRequest
import hu.unicon.szakdoga.model.User
import hu.unicon.szakdoga.model.UserRole
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

/**
 * Helyi HTTP mock szerver az Oracle DB REST API szimulálásához.
 *
 * A helyi SQLite adatbázissal megegyező [SeedData] adatkészletből szolgál ki,
 * így a két adatforrás válaszideje azonos adatokon és azonos szűrési logikával mérhető.
 */
class MockApiServer {

    companion object {
        private val gson = Gson()
        private val announcements = CopyOnWriteArrayList(SeedData.defaultAnnouncements())
        private val announcementIdGenerator = AtomicLong(100L)
        private val tickets = CopyOnWriteArrayList(SeedData.defaultTickets())
        private val ticketIdGenerator = AtomicLong(100L)

        @JvmStatic
        fun main(args: Array<String>) {
            val port = 8080
            val serverSocket = ServerSocket(port)
            println("==================================================")
            println("  Oracle DB REST API Mock Server elindult!")
            println("  Cím: http://localhost:$port/api/")
            println("  Emulátorból: http://10.0.2.2:$port/api/")
            println("  Cérnák száma: ${SeedData.materials.size}")
            println("  Kezdeti közlemények: ${announcements.size}")
            println("  Kezdeti hibajegyek: ${tickets.size}")
            println("==================================================")

            while (true) {
                try {
                    val clientSocket = serverSocket.accept()
                    Thread { handleClient(clientSocket) }.start()
                } catch (e: Exception) {
                    println("Szerver hiba: ${e.message}")
                }
            }
        }

        private fun handleClient(socket: Socket) {
            try {
                socket.getInputStream().use { rawInput ->
                    val input = BufferedInputStream(rawInput)
                    val requestLine = readHttpLine(input) ?: return
                    val parts = requestLine.split(" ")
                    if (parts.size < 2) return
                    val method = parts[0].uppercase(Locale.ROOT)
                    val pathWithQuery = parts[1]
                    val path = pathWithQuery.substringBefore('?')

                    var contentLength = 0
                    while (true) {
                        val headerLine = readHttpLine(input) ?: break
                        if (headerLine.isEmpty()) break
                        if (headerLine.lowercase(Locale.ROOT).startsWith("content-length:")) {
                            contentLength = headerLine.substringAfter(':').trim().toIntOrNull() ?: 0
                        }
                    }
                    val bodyText = if (contentLength > 0) readExactBytes(input, contentLength) else ""

                    println("Kérés érkezett: $method $pathWithQuery")

                    socket.getOutputStream().use { outputStream ->
                        routeRequest(method, path, pathWithQuery, bodyText, outputStream)
                    }
                }
            } catch (_: Exception) {
                // Connection closed
            }
        }

        private fun routeRequest(
            method: String,
            path: String,
            pathWithQuery: String,
            bodyText: String,
            outputStream: OutputStream,
        ) {
            when {
                path == "/api/login" -> {
                    val username = getQueryParam(pathWithQuery, "username").orEmpty()
                    val user = SeedData.findUser(username) ?: when (UserRole.fromValue(username)) {
                        UserRole.ADMIN -> SeedData.findUser("admin")!!
                        UserRole.MUSZAKVEZETO -> SeedData.findUser("muszakvezeto")!!
                        UserRole.DOLGOZO -> User(3L, username.ifBlank { "dolgozo" }, "Szabó János", UserRole.DOLGOZO.name)
                    }
                    sendJsonResponse(outputStream, gson.toJson(user))
                }
                path == "/api/categories" -> sendJsonResponse(outputStream, gson.toJson(SeedData.categories))
                path == "/api/materials" -> {
                    val search = getQueryParam(pathWithQuery, "search")
                    sendJsonResponse(outputStream, gson.toJson(SeedData.searchMaterials(search)))
                }
                path.startsWith("/api/materials/") -> {
                    val id = path.removePrefix("/api/materials/").toLongOrNull()
                    val item = SeedData.materials.firstOrNull { it.id == id }
                    if (item != null) {
                        sendJsonResponse(outputStream, gson.toJson(item))
                    } else {
                        sendJsonResponse(outputStream, """{"error":"Not found"}""", status = "404 Not Found")
                    }
                }
                path == "/api/folders" -> {
                    val parentIdStr = getQueryParam(pathWithQuery, "parentId")
                    val parentId = if (parentIdStr.isNullOrBlank() || parentIdStr == "null") null else parentIdStr.toLongOrNull()
                    sendJsonResponse(outputStream, gson.toJson(SeedData.foldersByParent(parentId)))
                }
                path.endsWith("/download") -> sendPdfResponse(outputStream, SamplePdf.bytes())
                path == "/api/documents/search" -> {
                    val query = getQueryParam(pathWithQuery, "query").orEmpty()
                    sendJsonResponse(outputStream, gson.toJson(SeedData.searchDocuments(query)))
                }
                path == "/api/documents" -> {
                    val folderIdStr = getQueryParam(pathWithQuery, "folderId")
                    val folderId = if (folderIdStr.isNullOrBlank() || folderIdStr == "null") null else folderIdStr.toLongOrNull()
                    sendJsonResponse(outputStream, gson.toJson(SeedData.documentsByFolder(folderId)))
                }
                path.startsWith("/api/announcements") -> {
                    routeAnnouncements(method, path, pathWithQuery, bodyText, outputStream)
                }
                path.startsWith("/api/tickets") -> {
                    routeTickets(method, path, bodyText, outputStream)
                }
                else -> sendJsonResponse(outputStream, "[]")
            }
        }

        private fun routeAnnouncements(
            method: String,
            path: String,
            pathWithQuery: String,
            bodyText: String,
            outputStream: OutputStream,
        ) {
            when {
                path == "/api/announcements" && method == "GET" -> {
                    val wantArchived = getQueryParam(pathWithQuery, "archived") == "true"
                    val now = System.currentTimeMillis()
                    val filtered = if (wantArchived) {
                        announcements.filter { it.isArchived }.sortedByDescending { it.createdAt }
                    } else {
                        announcements.filter { it.isActive(now) }.sortedWith(
                            compareByDescending<Announcement> { it.priorityLevel.weight }
                                .thenByDescending { it.createdAt }
                        )
                    }
                    sendJsonResponse(outputStream, gson.toJson(filtered))
                }
                path == "/api/announcements" && method == "POST" -> {
                    val req = gson.fromJson(bodyText, CreateAnnouncementRequest::class.java)
                    val now = System.currentTimeMillis()
                    val created = Announcement(
                        id = announcementIdGenerator.incrementAndGet(),
                        title = req.title.trim(),
                        content = req.content.trim(),
                        priority = AnnouncementPriority.fromValue(req.priority).name,
                        authorName = req.authorName.trim(),
                        createdAt = now,
                        expiresAt = req.computeExpiresAt(now),
                        isArchived = false,
                    )
                    announcements.add(created)
                    sendJsonResponse(outputStream, gson.toJson(created), status = "201 Created")
                }
                path.startsWith("/api/announcements/") && path.endsWith("/archive") && method == "PATCH" -> {
                    val id = path.removePrefix("/api/announcements/").removeSuffix("/archive").toLongOrNull()
                    val req = gson.fromJson(bodyText, ArchiveAnnouncementRequest::class.java)
                    val idx = if (id != null) announcements.indexOfFirst { it.id == id } else -1
                    if (idx >= 0) {
                        announcements[idx] = announcements[idx].copy(isArchived = req.archived)
                        sendJsonResponse(outputStream, gson.toJson(ArchiveResponse(true)))
                    } else {
                        sendJsonResponse(outputStream, gson.toJson(ArchiveResponse(false)), status = "404 Not Found")
                    }
                }
                path.startsWith("/api/announcements/") && method == "DELETE" -> {
                    val id = path.removePrefix("/api/announcements/").toLongOrNull()
                    val removed = id != null && announcements.removeIf { it.id == id }
                    val status = if (removed) "200 OK" else "404 Not Found"
                    sendJsonResponse(outputStream, gson.toJson(DeleteResponse(removed)), status = status)
                }
                else -> sendJsonResponse(outputStream, "[]")
            }
        }

        private fun routeTickets(
            method: String,
            path: String,
            bodyText: String,
            outputStream: OutputStream,
        ) {
            when {
                path == "/api/tickets" && method == "GET" -> {
                    val sorted = tickets.sortedWith(
                        compareByDescending<Ticket> { it.ticketStatus.sortWeight }
                            .thenByDescending { it.createdAt }
                    )
                    sendJsonResponse(outputStream, gson.toJson(sorted))
                }
                path == "/api/tickets" && method == "POST" -> {
                    val req = gson.fromJson(bodyText, CreateTicketRequest::class.java)
                    val now = System.currentTimeMillis()
                    val created = Ticket(
                        id = ticketIdGenerator.incrementAndGet(),
                        title = req.title.trim(),
                        description = req.description.trim(),
                        category = TicketCategory.fromValue(req.category).name,
                        status = TicketStatus.OPEN.name,
                        reporterName = req.reporterName.trim(),
                        relatedItemRef = req.relatedItemRef?.trim()?.takeIf { it.isNotEmpty() },
                        handledBy = null,
                        createdAt = now,
                        updatedAt = now,
                    )
                    tickets.add(created)
                    sendJsonResponse(outputStream, gson.toJson(created), status = "201 Created")
                }
                path.startsWith("/api/tickets/") && path.endsWith("/status") && method == "PATCH" -> {
                    val id = path.removePrefix("/api/tickets/").removeSuffix("/status").toLongOrNull()
                    val req = gson.fromJson(bodyText, UpdateTicketStatusRequest::class.java)
                    val idx = if (id != null) tickets.indexOfFirst { it.id == id } else -1
                    if (idx >= 0) {
                        val canonicalStatus = TicketStatus.fromValue(req.status).name
                        tickets[idx] = tickets[idx].copy(
                            status = canonicalStatus,
                            handledBy = req.handledBy,
                            updatedAt = System.currentTimeMillis(),
                        )
                        sendJsonResponse(outputStream, gson.toJson(StatusUpdateResponse(true)))
                    } else {
                        sendJsonResponse(outputStream, gson.toJson(StatusUpdateResponse(false)), status = "404 Not Found")
                    }
                }
                path.startsWith("/api/tickets/") && method == "DELETE" -> {
                    val id = path.removePrefix("/api/tickets/").toLongOrNull()
                    val removed = id != null && tickets.removeIf { it.id == id }
                    val status = if (removed) "200 OK" else "404 Not Found"
                    sendJsonResponse(outputStream, gson.toJson(DeleteResponse(removed)), status = status)
                }
                else -> sendJsonResponse(outputStream, "[]")
            }
        }

        private fun readHttpLine(input: InputStream): String? {
            val buffer = ByteArrayOutputStream()
            var readAny = false
            while (true) {
                val b = input.read()
                if (b == -1) {
                    return if (readAny) buffer.toString(StandardCharsets.UTF_8.name()) else null
                }
                readAny = true
                if (b == '\n'.code) break
                if (b != '\r'.code) buffer.write(b)
            }
            return buffer.toString(StandardCharsets.UTF_8.name())
        }

        private fun readExactBytes(input: InputStream, count: Int): String {
            val bytes = ByteArray(count)
            var offset = 0
            while (offset < count) {
                val read = input.read(bytes, offset, count - offset)
                if (read == -1) break
                offset += read
            }
            return String(bytes, 0, offset, StandardCharsets.UTF_8)
        }

        private fun getQueryParam(url: String, param: String): String? {
            val queryIdx = url.indexOf('?')
            if (queryIdx == -1) return null
            val query = url.substring(queryIdx + 1)
            for (pair in query.split("&")) {
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2 && parts[0] == param) {
                    return URLDecoder.decode(parts[1], "UTF-8")
                }
            }
            return null
        }

        private fun sendJsonResponse(outputStream: OutputStream, json: String, status: String = "200 OK") {
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            val header = "HTTP/1.1 $status\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n"
            outputStream.write(header.toByteArray(StandardCharsets.UTF_8))
            outputStream.write(bytes)
            outputStream.flush()
        }

        private fun sendPdfResponse(outputStream: OutputStream, pdfBytes: ByteArray) {
            val header = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: application/pdf\r\n" +
                "Content-Length: ${pdfBytes.size}\r\n" +
                "Connection: close\r\n\r\n"
            outputStream.write(header.toByteArray(StandardCharsets.UTF_8))
            outputStream.write(pdfBytes)
            outputStream.flush()
        }
    }
}
