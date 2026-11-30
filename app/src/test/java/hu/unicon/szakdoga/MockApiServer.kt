package hu.unicon.szakdoga

import com.google.gson.Gson
import hu.unicon.szakdoga.data.SamplePdf
import hu.unicon.szakdoga.data.SeedData
import hu.unicon.szakdoga.model.User
import hu.unicon.szakdoga.model.UserRole
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Helyi HTTP mock szerver az Oracle DB REST API szimulálásához.
 *
 * A helyi SQLite adatbázissal megegyező [SeedData] adatkészletből szolgál ki,
 * így a két adatforrás válaszideje azonos adatokon és azonos szűrési logikával mérhető.
 */
class MockApiServer {

    companion object {
        private val gson = Gson()

        @JvmStatic
        fun main(args: Array<String>) {
            val port = 8080
            val serverSocket = ServerSocket(port)
            println("==================================================")
            println("  Oracle DB REST API Mock Server elindult!")
            println("  Cím: http://localhost:$port/api/")
            println("  Emulátorból: http://10.0.2.2:$port/api/")
            println("  Cérnák száma: ${SeedData.materials.size}")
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
                socket.getInputStream().use { inputStream ->
                    val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8))
                    val requestLine = reader.readLine() ?: return
                    val parts = requestLine.split(" ")
                    if (parts.size < 2) return
                    val pathWithQuery = parts[1]
                    val path = pathWithQuery.substringBefore('?')

                    println("Kérés érkezett: $pathWithQuery")

                    socket.getOutputStream().use { outputStream ->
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
                            path == "/api/categories" -> {
                                sendJsonResponse(outputStream, gson.toJson(SeedData.categories))
                            }
                            path == "/api/materials" -> {
                                val search = getQueryParam(pathWithQuery, "search")
                                val filtered = SeedData.searchMaterials(search)
                                sendJsonResponse(outputStream, gson.toJson(filtered))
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
                            path.endsWith("/download") -> {
                                sendPdfResponse(outputStream, SamplePdf.bytes())
                            }
                            path == "/api/documents/search" -> {
                                val query = getQueryParam(pathWithQuery, "query").orEmpty()
                                sendJsonResponse(outputStream, gson.toJson(SeedData.searchDocuments(query)))
                            }
                            path == "/api/documents" -> {
                                val folderIdStr = getQueryParam(pathWithQuery, "folderId")
                                val folderId = if (folderIdStr.isNullOrBlank() || folderIdStr == "null") null else folderIdStr.toLongOrNull()
                                sendJsonResponse(outputStream, gson.toJson(SeedData.documentsByFolder(folderId)))
                            }
                            else -> {
                                sendJsonResponse(outputStream, "[]")
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Connection closed
            }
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
