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
        AnnouncementEntity::class,
        TicketEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun materialDao(): MaterialDao
    abstract fun folderDao(): FolderDao
    abstract fun documentDao(): DocumentDao
    abstract fun performanceMetricDao(): PerformanceMetricDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun ticketDao(): TicketDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `announcements` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`priority` TEXT NOT NULL, " +
                        "`authorName` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`expiresAt` INTEGER)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `announcements` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migráció v5 → v6:
         * - Létrehozza a `tickets` táblát az üzemi hibabejelentések / hiányjelzések tárolásához.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tickets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`reporterName` TEXT NOT NULL, " +
                        "`relatedItemRef` TEXT, " +
                        "`handledBy` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_sqlite_database.db",
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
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

            if (db.announcementDao().getAnnouncementCount() == 0) {
                db.announcementDao().insertAll(SeedData.defaultAnnouncements().map(AnnouncementEntity::fromModel))
            }

            if (db.ticketDao().getTicketCount() == 0) {
                db.ticketDao().insertAll(SeedData.defaultTickets().map(TicketEntity::fromModel))
            }
        }
    }
}
