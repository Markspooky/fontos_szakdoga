package hu.unicon.szakdoga.repository

import android.content.Context
import android.os.Handler
import android.os.Looper
import hu.unicon.szakdoga.analytics.AnalyticsManager
import hu.unicon.szakdoga.analytics.Stopwatch
import hu.unicon.szakdoga.data.SamplePdf
import hu.unicon.szakdoga.db.AppDatabase
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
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
}
