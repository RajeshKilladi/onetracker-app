package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ChecklistDao
import com.example.data.local.dao.JobDao
import com.example.data.local.dao.NoteDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.dao.WorkBlockSessionDao
import com.example.data.local.dao.WorkBlockTemplateDao
import com.example.data.local.model.ChecklistEntity
import com.example.data.local.model.ChecklistItemEntity
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.data.local.model.NoteEntity
import com.example.data.local.model.TaskEntity
import com.example.data.local.model.TemplateCycle
import com.example.data.local.model.WorkBlockSession
import com.example.data.local.model.WorkBlockTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ChecklistEntity::class,
        ChecklistItemEntity::class,
        TaskEntity::class,
        JobEntity::class,
        JobLogEntity::class,
        NoteEntity::class,
        WorkBlockTemplate::class,
        TemplateCycle::class,
        WorkBlockSession::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun checklistDao(): ChecklistDao
    abstract fun taskDao(): TaskDao
    abstract fun jobDao(): JobDao
    abstract fun noteDao(): NoteDao
    abstract fun workBlockTemplateDao(): WorkBlockTemplateDao
    abstract fun workBlockSessionDao(): WorkBlockSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Room Database Migration from version 2 to 3.
         * Creates the `notes` table with optional foreign key relations to `jobs` and `tasks` (onDelete = SET_NULL).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `colorTag` INTEGER,
                        `isPinned` INTEGER NOT NULL DEFAULT 0,
                        `linkedJobId` INTEGER,
                        `linkedTaskId` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`linkedJobId`) REFERENCES `jobs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`linkedTaskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_linkedJobId` ON `notes` (`linkedJobId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_linkedTaskId` ON `notes` (`linkedTaskId`)")
            }
        }

        /**
         * Room Database Migration from version 3 to 4.
         * Creates `work_block_templates`, `template_cycles`, and `work_block_sessions` tables,
         * and pre-seeds the default "OneT Work Block" 5-cycle template.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `work_block_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `template_cycles` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `templateId` INTEGER NOT NULL,
                        `cycleIndex` INTEGER NOT NULL,
                        `focusMinutes` INTEGER NOT NULL,
                        `restMinutes` INTEGER NOT NULL,
                        FOREIGN KEY(`templateId`) REFERENCES `work_block_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_template_cycles_templateId` ON `template_cycles` (`templateId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `work_block_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `templateId` INTEGER NOT NULL,
                        `linkedJobId` INTEGER,
                        `linkedTaskId` INTEGER,
                        `status` TEXT NOT NULL,
                        `currentCycleIndex` INTEGER NOT NULL,
                        `currentIntervalType` TEXT NOT NULL,
                        `remainingSecondsInInterval` INTEGER NOT NULL,
                        `awaitingAcknowledgment` INTEGER NOT NULL DEFAULT 0,
                        `startedAt` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        FOREIGN KEY(`templateId`) REFERENCES `work_block_templates`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(`linkedJobId`) REFERENCES `jobs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`linkedTaskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_block_sessions_templateId` ON `work_block_sessions` (`templateId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_block_sessions_linkedJobId` ON `work_block_sessions` (`linkedJobId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_block_sessions_linkedTaskId` ON `work_block_sessions` (`linkedTaskId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_block_sessions_status` ON `work_block_sessions` (`status`)")

                // Pre-seed "OneT Work Block" default template
                val now = System.currentTimeMillis()
                db.execSQL(
                    "INSERT INTO `work_block_templates` (`name`, `isDefault`, `createdAt`) VALUES ('OneT Work Block', 1, $now)"
                )
                // Retrieve the inserted template ID
                val cursor = db.query("SELECT `id` FROM `work_block_templates` WHERE `name` = 'OneT Work Block' LIMIT 1")
                if (cursor.moveToFirst()) {
                    val templateId = cursor.getLong(0)
                    // Insert the 5 cycles:
                    // Cycle 1: 24 focus / 7 rest
                    // Cycle 2: 34 focus / 7 rest
                    // Cycle 3: 24 focus / 6 rest
                    // Cycle 4: 24 focus / 10 rest
                    // Cycle 5: 14 focus / 0 rest
                    db.execSQL("INSERT INTO `template_cycles` (`templateId`, `cycleIndex`, `focusMinutes`, `restMinutes`) VALUES ($templateId, 1, 24, 7)")
                    db.execSQL("INSERT INTO `template_cycles` (`templateId`, `cycleIndex`, `focusMinutes`, `restMinutes`) VALUES ($templateId, 2, 34, 7)")
                    db.execSQL("INSERT INTO `template_cycles` (`templateId`, `cycleIndex`, `focusMinutes`, `restMinutes`) VALUES ($templateId, 3, 24, 6)")
                    db.execSQL("INSERT INTO `template_cycles` (`templateId`, `cycleIndex`, `focusMinutes`, `restMinutes`) VALUES ($templateId, 4, 24, 10)")
                    db.execSQL("INSERT INTO `template_cycles` (`templateId`, `cycleIndex`, `focusMinutes`, `restMinutes`) VALUES ($templateId, 5, 14, 0)")
                }
                cursor.close()
            }
        }

        /**
         * Room Database Migration from version 4 to 5.
         * Adds `holdDueDate` column to `jobs` table, and maps any existing `BLOCKED` status to `ON_HOLD`.
         * Preserves all user data and progress logs intact without destructive reset.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add holdDueDate column (nullable INTEGER) to jobs table
                db.execSQL("ALTER TABLE `jobs` ADD COLUMN `holdDueDate` INTEGER DEFAULT NULL")
                // Migrate any legacy BLOCKED status to ON_HOLD
                db.execSQL("UPDATE `jobs` SET `status` = 'ON_HOLD' WHERE `status` = 'BLOCKED'")
            }
        }

        /**
         * Room Database Migration from version 5 to 6.
         * Adds `rank` column to `jobs` table to support within-group reordering (up/down/top/bottom).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `jobs` ADD COLUMN `rank` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Room Database Migration from version 6 to 7.
         * Adds `reminderTimeMillis`, `reminderReason`, and `isReminderFired` columns to `jobs` table
         * to support alarm and reminder scheduling with reason log entries.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `jobs` ADD COLUMN `reminderTimeMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `jobs` ADD COLUMN `reminderReason` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `jobs` ADD COLUMN `isReminderFired` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "one_tracker.db"
                )
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed initial handy checklists, tasks, jobs, notes, and default work block template
                        CoroutineScope(Dispatchers.IO).launch {
                            val database = getInstance(context)
                            seedInitialData(database)
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun seedInitialData(db: AppDatabase) {
            val checklistDao = db.checklistDao()
            val taskDao = db.taskDao()
            val jobDao = db.jobDao()

            // Seed Sample Reusable Checklist: "Travel Packing"
            val travelChecklistId = checklistDao.insertChecklist(
                ChecklistEntity(
                    title = "Travel Packing",
                    description = "Reusable travel essentials & documents checklist",
                    colorTag = 0
                )
            )
            val travelItems = listOf(
                "Passport / National ID & Visa",
                "Laptop, Charger & Travel Adapter",
                "Noise-cancelling headphones",
                "Toiletries & medications kit",
                "Change of clothes & jacket",
                "Wallet, cards & local currency"
            )
            travelItems.forEachIndexed { index, itemText ->
                checklistDao.insertItem(
                    ChecklistItemEntity(
                        checklistId = travelChecklistId,
                        text = itemText,
                        isChecked = index == 0,
                        position = index
                    )
                )
            }

            // Seed Sample Reusable Checklist: "Weekly Work Review"
            val workReviewId = checklistDao.insertChecklist(
                ChecklistEntity(
                    title = "Weekly Work Review",
                    description = "End-of-week reflection and planning checklist",
                    colorTag = 1
                )
            )
            val workItems = listOf(
                "Clear inbox to zero & review calendar",
                "Review completed tasks and blocker logs",
                "Update team status & roadmap notes",
                "Set top 3 priorities for next week",
                "Archive completed files & clean desktop"
            )
            workItems.forEachIndexed { index, itemText ->
                checklistDao.insertItem(
                    ChecklistItemEntity(
                        checklistId = workReviewId,
                        text = itemText,
                        isChecked = false,
                        position = index
                    )
                )
            }

            // Seed Initial Tasks
            taskDao.insertTask(
                TaskEntity(
                    title = "Review project deliverables for Q3",
                    notes = "Check milestone readiness, architecture documents, and test coverage.",
                    dueDateMillis = System.currentTimeMillis() + 86400000L * 2, // 2 days later
                    dueTimeString = "5:00 PM",
                    isCompleted = false
                )
            )
            taskDao.insertTask(
                TaskEntity(
                    title = "Prepare weekly status update",
                    notes = "Summarize blocker resolutions and key action items for the week.",
                    dueDateMillis = System.currentTimeMillis() + 86400000L,
                    dueTimeString = "11:00 AM",
                    isCompleted = false
                )
            )
            taskDao.insertTask(
                TaskEntity(
                    title = "Set up One Tracker workspace",
                    notes = "Configured local database and customized reusable checklists.",
                    isCompleted = true,
                    completedAtMillis = System.currentTimeMillis() - 3600000L
                )
            )

            // Seed Initial Jobs & Progress Logs
            val job1Id = jobDao.insertJob(
                JobEntity(
                    title = "Mobile Application Modernization",
                    companyOrTeam = "Core Engineering",
                    description = "Migrating legacy codebase to modern Jetpack Compose architecture with local Room persistence.",
                    status = JobStatus.IN_PROGRESS.name,
                    priority = JobPriority.HIGH.name,
                    startDateMillis = System.currentTimeMillis() - 86400000L * 5,
                    targetEndDateMillis = System.currentTimeMillis() + 86400000L * 15,
                    colorTag = 0,
                    rank = 1
                )
            )
            jobDao.insertLog(
                JobLogEntity(
                    jobId = job1Id,
                    dateMillis = System.currentTimeMillis() - 86400000L * 2,
                    dateString = "Aug 20, 2026",
                    summary = "Set up Room Database entities, DAOs, and repository patterns for local storage.",
                    blockers = "",
                    nextSteps = "Wire UI screens with ViewModel state flows and reactive collectors.",
                    statusUpdate = "ON_TRACK"
                )
            )
            jobDao.insertLog(
                JobLogEntity(
                    jobId = job1Id,
                    dateMillis = System.currentTimeMillis() - 86400000L * 1,
                    dateString = "Aug 21, 2026",
                    summary = "Implemented Job Tracker, Tasks, and Reusable Checklists screens with Material 3 components.",
                    blockers = "Awaiting API specification confirmation for cloud sync endpoint.",
                    nextSteps = "Finalize UI layouts and implement responsive window size adaptions.",
                    statusUpdate = "BLOCKED"
                )
            )
            jobDao.insertLog(
                JobLogEntity(
                    jobId = job1Id,
                    dateMillis = System.currentTimeMillis(),
                    dateString = "Aug 22, 2026",
                    summary = "Refactored theme tokens to Geometric Balance aesthetic and polished navigation drawer.",
                    blockers = "",
                    nextSteps = "Run regression tests and verify interaction responsiveness.",
                    statusUpdate = "ON_TRACK"
                )
            )

            val job2Id = jobDao.insertJob(
                JobEntity(
                    title = "Q3 Performance Optimization",
                    companyOrTeam = "Infrastructure Team",
                    description = "Profiling cold startup time, optimizing database queries, and reducing main-thread overhead.",
                    status = JobStatus.IN_PROGRESS.name,
                    priority = JobPriority.MEDIUM.name,
                    startDateMillis = System.currentTimeMillis() - 86400000L * 8,
                    targetEndDateMillis = System.currentTimeMillis() + 86400000L * 10,
                    colorTag = 1,
                    rank = 2
                )
            )
            jobDao.insertLog(
                JobLogEntity(
                    jobId = job2Id,
                    dateMillis = System.currentTimeMillis() - 86400000L * 4,
                    dateString = "Aug 18, 2026",
                    summary = "Analyzed memory allocations during heavy list scrolling and identified redundant recompositions.",
                    blockers = "",
                    nextSteps = "Apply derivedStateOf and key indexing on LazyLists.",
                    statusUpdate = "ON_TRACK"
                )
            )

            val job3Id = jobDao.insertJob(
                JobEntity(
                    title = "Design System & Theming V2",
                    companyOrTeam = "Product Design",
                    description = "Establishing Geometric Balance visual language across typography, color palettes, and container elevations.",
                    status = JobStatus.COMPLETED.name,
                    priority = JobPriority.LOW.name,
                    startDateMillis = System.currentTimeMillis() - 86400000L * 14,
                    targetEndDateMillis = System.currentTimeMillis() - 86400000L * 1,
                    completedDateMillis = System.currentTimeMillis() - 86400000L * 1,
                    colorTag = 2,
                    rank = 1
                )
            )
            jobDao.insertLog(
                JobLogEntity(
                    jobId = job3Id,
                    dateMillis = System.currentTimeMillis() - 86400000L * 1,
                    dateString = "Aug 21, 2026",
                    summary = "Finalized Material 3 color schemes, typography hierarchy, and shape tokens across all screens.",
                    blockers = "",
                    nextSteps = "Handed off specs to development team.",
                    statusUpdate = "MILESTONE_MET"
                )
            )

            val job4Id = jobDao.insertJob(
                JobEntity(
                    title = "Offline Cloud Sync Architecture",
                    companyOrTeam = "Platform Services",
                    description = "Evaluate conflict-free replicated data types and protocol buffer schemas for future cloud sync.",
                    status = JobStatus.BACKLOG.name,
                    priority = JobPriority.MEDIUM.name,
                    startDateMillis = System.currentTimeMillis(),
                    targetEndDateMillis = System.currentTimeMillis() + 86400000L * 30,
                    colorTag = 3,
                    rank = 1
                )
            )

            // Seed Initial Notes
            val noteDao = db.noteDao()
            noteDao.insertNote(
                NoteEntity(
                    title = "Architecture Guidelines & Principles",
                    content = "**Core Architecture Rules:**\n- Always use Kotlin Coroutines and StateFlow\n- Keep ViewModels decoupled from UI rendering\n- *Markdown formatting supported* in Notes\n- Mutually exclusive linking to Jobs or Tasks",
                    colorTag = 0,
                    isPinned = true,
                    linkedJobId = job1Id,
                    linkedTaskId = null
                )
            )
            noteDao.insertNote(
                NoteEntity(
                    title = "Meeting Takeaways: Roadmap Sync",
                    content = "- Q3 deliverables on track for September launch\n- Performance profiling complete with **0 jank frames**\n- Need to verify database migrations on upgrade",
                    colorTag = 1,
                    isPinned = false,
                    linkedJobId = null,
                    linkedTaskId = null
                )
            )

            // Seed Pre-Seeded Default Work Block Template: "OneT Work Block"
            val templateDao = db.workBlockTemplateDao()
            val existingDefault = templateDao.getDefaultTemplateWithCycles()
            if (existingDefault == null) {
                val templateId = templateDao.insertTemplate(
                    WorkBlockTemplate(
                        name = "OneT Work Block",
                        isDefault = true,
                        createdAt = System.currentTimeMillis()
                    )
                )
                templateDao.insertCycles(
                    listOf(
                        TemplateCycle(templateId = templateId, cycleIndex = 1, focusMinutes = 24, restMinutes = 7),
                        TemplateCycle(templateId = templateId, cycleIndex = 2, focusMinutes = 34, restMinutes = 7),
                        TemplateCycle(templateId = templateId, cycleIndex = 3, focusMinutes = 24, restMinutes = 6),
                        TemplateCycle(templateId = templateId, cycleIndex = 4, focusMinutes = 24, restMinutes = 10),
                        TemplateCycle(templateId = templateId, cycleIndex = 5, focusMinutes = 14, restMinutes = 0)
                    )
                )
            }
        }
    }
}
