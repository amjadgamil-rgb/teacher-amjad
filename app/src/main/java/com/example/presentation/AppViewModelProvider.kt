package com.example.presentation

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AmjadAppDatabase
import com.example.data.network.NetworkMonitor
import com.example.data.repository.FirestoreAppRepository
import com.example.data.repository.OfflineFirstAppRepository
import com.example.data.source.*
import com.example.data.sync.SyncManager
import com.example.domain.repository.AppRepository
import com.example.presentation.students.StudentsViewModel
import com.example.presentation.students.AddEditStudentViewModel
import com.example.presentation.students.StudentDetailViewModel
import com.example.presentation.dashboard.DashboardViewModel
import com.example.presentation.assignments.AssignmentsViewModel
import com.example.presentation.assignments.AddEditAssignmentViewModel
import com.example.presentation.assignments.AssignmentDetailViewModel
import com.example.presentation.assignments.SubmissionsViewModel
import com.example.presentation.exams.ExamsViewModel
import com.example.presentation.exams.AddEditExamViewModel
import com.example.presentation.exams.ExamDetailViewModel
import com.example.presentation.exams.ExamResultsViewModel
import com.example.presentation.classes.ClassesViewModel
import com.example.presentation.classes.ClassDetailViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AppContainer {
    @Volatile
    var isInitialized = false
    lateinit var appContext: Context
    lateinit var database: AmjadAppDatabase
    lateinit var networkMonitor: NetworkMonitor
    lateinit var syncManager: SyncManager
    lateinit var appRepository: AppRepository
    lateinit var certificateDataSource: FirestoreCertificateDataSource

    fun initialize(context: Context) {
        if (isInitialized) return
        appContext = context.applicationContext
        database = AmjadAppDatabase.getDatabase(context)
        networkMonitor = NetworkMonitor(context)
        networkMonitor.startMonitoring()

        val studentDS = FirestoreStudentDataSource()
        val classDS = FirestoreClassDataSource()
        val assignmentDS = FirestoreAssignmentDataSource()
        val examDS = FirestoreExamDataSource()
        val attendanceDS = FirestoreAttendanceDataSource()
        val notifDS = FirestoreNotificationDataSource()
        val quranDS = FirestoreQuranDataSource()
        val reportDS = FirestoreReportDataSource()
        val settingsDS = FirestoreSettingsDataSource()
        val scheduleDS = FirestoreScheduleDataSource()
        val auditDS = FirestoreAuditLogDataSource()
        val certificateDS = FirestoreCertificateDataSource()
        certificateDataSource = certificateDS

        syncManager = SyncManager(
            database = database,
            networkMonitor = networkMonitor,
            studentDataSource = studentDS,
            classDataSource = classDS,
            assignmentDataSource = assignmentDS,
            examDataSource = examDS,
            attendanceDataSource = attendanceDS,
            notificationDataSource = notifDS,
            quranDataSource = quranDS,
            reportDataSource = reportDS,
            settingsDataSource = settingsDS,
            scheduleDataSource = scheduleDS,
            auditDataSource = auditDS
        )
        syncManager.start()

        appRepository = OfflineFirstAppRepository(
            database = database,
            syncManager = syncManager,
            auditDataSource = auditDS
        )

        // Seed/Update canonical students (7 Quran, 6 School) safely in background
        val initExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
            android.util.Log.e("AppContainer", "Canonical sync coroutine error: ${throwable.message}")
        }
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO + initExceptionHandler).launch {
            try {
                com.example.data.source.StudentDataManager.syncCanonicalData(database)
            } catch (e: Throwable) {
                android.util.Log.w("AppContainer", "Canonical data sync background note: ${e.message}")
            }
        }

        isInitialized = true
    }
}

val AppViewModelProvider = viewModelFactory {
    initializer {
        StudentsViewModel(AppContainer.appRepository)
    }
    initializer {
        AddEditStudentViewModel(AppContainer.appRepository)
    }
    initializer {
        StudentDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        DashboardViewModel(AppContainer.appRepository)
    }
    initializer {
        AssignmentsViewModel(AppContainer.appRepository)
    }
    initializer {
        AddEditAssignmentViewModel(AppContainer.appRepository)
    }
    initializer {
        AssignmentDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        SubmissionsViewModel(AppContainer.appRepository)
    }
    initializer {
        ExamsViewModel(AppContainer.appRepository)
    }
    initializer {
        AddEditExamViewModel(AppContainer.appRepository)
    }
    initializer {
        ExamDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        ExamResultsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.exams.importexam.ExamImportViewModel(
            this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as android.app.Application,
            AppContainer.appRepository
        )
    }
    initializer {
        com.example.presentation.exams.report.TeacherExamResultReportViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.exams.questionbank.QuestionBankViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.exams.session.TeacherOralExamSessionViewModel(AppContainer.appRepository)
    }
    initializer {
        ClassesViewModel(AppContainer.appRepository)
    }
    initializer {
        ClassDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.dashboard.StudentDashboardViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.assignments.StudentAssignmentsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.assignments.StudentAssignmentDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.exams.StudentExamsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.exams.StudentExamDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.exams.TakeExamViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.exams.StudentExamResultViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.exams.ReviewExamViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.attendance.AttendanceViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.attendance.AttendanceHistoryViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.attendance.AttendanceReportsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.notifications.NotificationsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.notifications.NotificationDetailViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.notifications.NotificationSettingsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.announcements.AnnouncementsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.announcements.AddEditAnnouncementViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.reports.ReportsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.reports.MonthlyReportsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.analytics.TeacherAnalyticsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.quran.QuranRecitationViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.quran.QuranReportsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.quran.StudentQuranViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.settings.SettingsViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.schedule.ScheduleViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.student.schedule.StudentScheduleViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.auth.AuthViewModel()
    }
    initializer {
        com.example.presentation.backup.BackupViewModel()
    }
    initializer {
        com.example.presentation.audit.AuditLogViewModel()
    }
    initializer {
        com.example.presentation.performance.StudentPerformanceTrackerViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.dailylog.TeacherDailyLogViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.communication.CommunicationViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.dailycommand.TeacherDailyCommandCenterViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.search.GlobalSearchViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.dailyfollowup.TeacherDailyFollowUpViewModel(AppContainer.appRepository)
    }
    initializer {
        com.example.presentation.honor.HonorRollViewModel(
            repository = AppContainer.appRepository,
            certificateDataSource = AppContainer.certificateDataSource
        )
    }
    initializer {
        com.example.presentation.honor.CertificatesViewModel(
            repository = AppContainer.appRepository,
            certificateDataSource = AppContainer.certificateDataSource
        )
    }
}

