package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.ChecklistDao
import com.example.data.local.dao.JobDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.model.ChecklistEntity
import com.example.data.local.model.ChecklistItemEntity
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.data.local.model.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ChecklistEntity::class,
        ChecklistItemEntity::class,
        TaskEntity::class,
        JobEntity::class,
        JobLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun checklistDao(): ChecklistDao
    abstract fun taskDao(): TaskDao
    abstract fun jobDao(): JobDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "one_tracker.db"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed initial handy checklists, tasks, and jobs for single user
                        CoroutineScope(Dispatchers.IO).launch {
                            val database = getInstance(context)
                            seedInitialData(database)
                        }
                    }
                })
                .fallbackToDestructiveMigration()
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
                    colorTag = 0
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
                    colorTag = 1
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
                    colorTag = 2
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
        }
    }
}
