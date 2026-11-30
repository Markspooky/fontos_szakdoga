package hu.unicon.szakdoga.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import hu.unicon.szakdoga.data.SeedData

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        MaterialEntity::class,
        FolderEntity::class,
        DocumentEntity::class,
        PerformanceMetricEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun materialDao(): MaterialDao
    abstract fun folderDao(): FolderDao
    abstract fun documentDao(): DocumentDao
    abstract fun performanceMetricDao(): PerformanceMetricDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Migráció v2 → v3:
         * - Megőrzi a `performance_metrics` táblában már rögzített méréseket, és feltölti az új `durationNs` oszlopot (`durationMs * 1_000_000`).
         * - Kiüríti a törzsadat-táblákat, hogy a [seedInitialData] a közös, cérna-alapú [SeedData]-ból töltse újra őket.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE performance_metrics ADD COLUMN durationNs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE performance_metrics SET durationNs = durationMs * 1000000 WHERE durationNs = 0")
                db.execSQL("DELETE FROM users")
                db.execSQL("DELETE FROM categories")
                db.execSQL("DELETE FROM materials")
                db.execSQL("DELETE FROM folders")
                db.execSQL("DELETE FROM documents")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_sqlite_database.db",
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries()
                    .build()
                    .also { instance ->
                        INSTANCE = instance
                        seedInitialData(instance)
                    }
            }
        }

        private fun seedInitialData(db: AppDatabase) {
            if (db.userDao().getUserCount() == 0) {
                db.userDao().insertAll(SeedData.users.map(UserEntity::fromModel))
            }

            if (db.categoryDao().getCategoryCount() == 0) {
                db.categoryDao().insertAll(SeedData.categories.map(CategoryEntity::fromModel))
            }

            if (db.materialDao().getMaterialCount() != SeedData.materials.size) {
                db.materialDao().deleteAll()
                db.materialDao().insertAll(SeedData.materials.map(MaterialEntity::fromModel))
            }

            if (db.folderDao().getFolderCount() == 0) {
                db.folderDao().insertAll(SeedData.folders.map(FolderEntity::fromModel))
            }

            if (db.documentDao().getDocumentCount() == 0) {
                db.documentDao().insertAll(SeedData.documents.map(DocumentEntity::fromModel))
            }
        }
    }
}
