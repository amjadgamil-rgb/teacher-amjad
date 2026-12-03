package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.converter.RoomConverters
import com.example.data.local.dao.*
import com.example.data.local.entity.*

@Database(
    entities = [
        StudentEntity::class,
        StudentNoteEntity::class,
        ClassRoomEntity::class,
        AssignmentEntity::class,
        SubmissionEntity::class,
        ExamEntity::class,
        QuestionEntity::class,
        QuestionBankEntity::class,
        ExamSubmissionEntity::class,
        AttendanceEntity::class,
        NotificationEntity::class,
        AnnouncementEntity::class,
        QuranRecitationEntity::class,
        QuranPlanEntity::class,
        SavedReportEntity::class,
        ScheduleEntity::class,
        InstitutionSettingsEntity::class,
        AppUserEntity::class,
        SyncQueueEntity::class,
        DirectMessageEntity::class
    ],
    version = 8,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AmjadAppDatabase : RoomDatabase() {

    abstract fun studentDao(): StudentDao
    abstract fun classRoomDao(): ClassRoomDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun submissionDao(): SubmissionDao
    abstract fun examDao(): ExamDao
    abstract fun questionDao(): QuestionDao
    abstract fun questionBankDao(): QuestionBankDao
    abstract fun examSubmissionDao(): ExamSubmissionDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun notificationDao(): NotificationDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun quranDao(): QuranDao
    abstract fun reportDao(): ReportDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun settingsDao(): SettingsDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun directMessageDao(): DirectMessageDao

    companion object {
        @Volatile
        private var INSTANCE: AmjadAppDatabase? = null

        private fun applySchemaFixes(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `student_notes` (
                    `id` TEXT NOT NULL PRIMARY KEY,
                    `studentId` TEXT NOT NULL,
                    `teacherId` TEXT NOT NULL,
                    `teacherName` TEXT NOT NULL,
                    `text` TEXT NOT NULL,
                    `content` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `time` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `notifications` (
                    `id` TEXT NOT NULL PRIMARY KEY,
                    `notificationId` TEXT NOT NULL,
                    `recipientId` TEXT NOT NULL,
                    `recipientRole` TEXT NOT NULL,
                    `studentId` TEXT NOT NULL,
                    `studentName` TEXT NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `priority` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `content` TEXT NOT NULL,
                    `message` TEXT NOT NULL,
                    `body` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `time` TEXT NOT NULL,
                    `sender` TEXT NOT NULL,
                    `senderId` TEXT NOT NULL,
                    `teacherId` TEXT NOT NULL,
                    `userId` TEXT NOT NULL,
                    `targetUserId` TEXT NOT NULL,
                    `isRead` INTEGER NOT NULL,
                    `targetId` TEXT,
                    `relatedId` TEXT,
                    `relatedItemId` TEXT,
                    `referenceId` TEXT NOT NULL,
                    `relatedType` TEXT NOT NULL,
                    `expiresAt` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `direct_messages` (
                    `id` TEXT NOT NULL PRIMARY KEY,
                    `conversationId` TEXT NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `senderId` TEXT NOT NULL,
                    `senderName` TEXT NOT NULL,
                    `senderRole` TEXT NOT NULL,
                    `recipientId` TEXT NOT NULL,
                    `recipientName` TEXT NOT NULL,
                    `recipientRole` TEXT NOT NULL,
                    `studentId` TEXT NOT NULL,
                    `studentName` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `body` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    `priority` TEXT NOT NULL,
                    `relatedType` TEXT NOT NULL,
                    `relatedId` TEXT NOT NULL,
                    `relatedTitle` TEXT NOT NULL,
                    `isRead` INTEGER NOT NULL,
                    `readAt` INTEGER NOT NULL,
                    `isStarred` INTEGER NOT NULL,
                    `isPinned` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `date` TEXT NOT NULL,
                    `time` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        private fun applyMigration7to8(db: SupportSQLiteDatabase) {
            try {
                db.execSQL("ALTER TABLE `exam_submissions` ADD COLUMN `manualGradingRequired` INTEGER NOT NULL DEFAULT 0")
            } catch (e: Exception) {}
            try {
                db.execSQL("ALTER TABLE `exam_submissions` ADD COLUMN `teacherNotes` TEXT NOT NULL DEFAULT ''")
            } catch (e: Exception) {}
        }

        private val MIGRATION_1_8 = object : Migration(1, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_2_8 = object : Migration(2, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_3_8 = object : Migration(3, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_4_8 = object : Migration(4, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_5_8 = object : Migration(5, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_6_8 = object : Migration(6, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }
        private val MIGRATION_7_8 = object : Migration(7, 8) { override fun migrate(db: SupportSQLiteDatabase) { applySchemaFixes(db); applyMigration7to8(db) } }

        fun getDatabase(context: Context): AmjadAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AmjadAppDatabase::class.java,
                    "amjad_app_database"
                )
                    .addMigrations(
                        MIGRATION_1_8,
                        MIGRATION_2_8,
                        MIGRATION_3_8,
                        MIGRATION_4_8,
                        MIGRATION_5_8,
                        MIGRATION_6_8,
                        MIGRATION_7_8
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
