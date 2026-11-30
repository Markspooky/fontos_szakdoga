package hu.unicon.szakdoga.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.User

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long,
    val username: String,
    val name: String,
    val role: String
) {
    fun toModel(): User = User(id, username, name, role)

    companion object {
        fun fromModel(m: User) = UserEntity(m.id, m.username, m.name, m.role)
    }
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val description: String
) {
    fun toModel(): Category = Category(id, name, description)

    companion object {
        fun fromModel(m: Category) = CategoryEntity(m.id, m.name, m.description.orEmpty())
    }
}

@Entity(tableName = "materials")
data class MaterialEntity(
    @PrimaryKey val id: Long,
    val categoryId: Long?,
    val categoryName: String?,
    val name: String,
    val skuCode: String?,
    val details: String?,
    val lastUpdate: String?
) {
    fun toModel(): Material = Material(id, categoryId, categoryName, name, skuCode, details, lastUpdate)

    companion object {
        fun fromModel(m: Material) = MaterialEntity(m.id, m.categoryId, m.categoryName, m.name, m.skuCode, m.details, m.lastUpdate)
    }
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val parentId: Long?
) {
    fun toModel(): Folder = Folder(id, name, parentId)

    companion object {
        fun fromModel(m: Folder) = FolderEntity(m.id, m.name, m.parentId)
    }
}

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: Long,
    val folderId: Long?,
    val title: String,
    val fileName: String,
    val storagePath: String?,
    val fileSize: Long?,
    val uploadDate: String?
) {
    fun toModel(): Document = Document(id, folderId, title, fileName, storagePath, fileSize, uploadDate)

    companion object {
        fun fromModel(m: Document) = DocumentEntity(m.id, m.folderId, m.title, m.fileName, m.storagePath, m.fileSize, m.uploadDate)
    }
}

@Entity(tableName = "performance_metrics")
data class PerformanceMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operationType: String,
    val dataSourceMode: String,
    /** Kerekített ezredmásodperc – olvashatóság és visszafelé kompatibilitás miatt. */
    val durationMs: Long,
    /** Pontos mért időtartam nanoszekundumban (monoton óra, v3 sémától). */
    @ColumnInfo(defaultValue = "0") val durationNs: Long = durationMs * 1_000_000L,
    val isSuccess: Boolean,
    val queryText: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
