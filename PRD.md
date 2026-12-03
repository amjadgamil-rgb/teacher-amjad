# Product Requirement Document (PRD)
## Smart Educational Platform & Quranic Learning Management System (Ustadh Amjad Platform)

---

### Document Information
- **Product Name:** Smart Educational Platform (Ustadh Amjad Edition / منصة الأستاذ أمجد التعليمية)
- **Document Version:** 1.0.0 (Enterprise Production Release)
- **Target Platform:** Android (Native Kotlin & Jetpack Compose), Cloud-Synchronized (Firebase & Room DB)
- **Architecture:** MVVM + Clean Architecture, Offline-First with Two-Way Synchronization
- **Primary Language:** Arabic (UI & Content), English (Technical Documentation & APIs)
- **Target Audience:** Quranic Teachers, Academic Educators, Students, Parents, and Educational Supervisors

---

## 1. Executive Summary & Product Vision

### 1.1 Executive Summary
The **Smart Educational Platform** is a specialized, mobile-first Learning Management System (LMS) engineered to modernize classroom administration, academic performance tracking, and Quranic memorization (*Hifz* & *Tajweed*) workflows. Designed for seamless on-premise classroom operations and remote learning, the application bridges the gap between offline classroom convenience and cloud-backed enterprise data security.

### 1.2 Product Vision
To provide educators with an intuitive, unified command center for students, attendance, homework, exams, and detailed Quran recitation audits—functioning reliably with or without internet connectivity while safeguarding institutional data with multi-tenant isolation.

### 1.3 Key Value Propositions
- **Unified Academic & Quranic Tracking:** Consolidates standard scholastic workflows (assignments, quizzes, attendance) with specialized Quranic evaluation tools (Tajweed error classification, Ayah-level tracking).
- **Offline-First Reliability:** Complete offline operational capability using a local Room Database and transactional Sync Queue that auto-resolves when network connectivity resumes.
- **Strict Multi-Tenant Data Isolation:** Hardened Firestore security rules ensuring total privacy between teachers, student-restricted data views, and tamper-proof gradebooks.
- **AI-Powered Educational Acceleration:** Integration with Google Gemini API for automated assessment generation, personalized performance summaries, and recitation analytics.

---

## 2. User Personas & Target Roles

```
                      ┌───────────────────────────────────────┐
                      │           User Roles Matrix           │
                      └──────────────────┬────────────────────┘
                                         │
                 ┌───────────────────────┼────────────────────────┐
                 ▼                       ▼                        ▼
        ┌─────────────────┐     ┌─────────────────┐     ┌──────────────────┐
        │  Teacher/Admin  │     │     Student     │     │ Parent / Auditor │
        │  (Full Control) │     │ (Personal View) │     │  (Reports View)  │
        └─────────────────┘     └─────────────────┘     └──────────────────┘
```

### 2.1 Persona 1: The Quran & Academic Teacher (*Ustadh / Mudarris*)
- **Needs:** Fast batch attendance, granular recitation grading (recording errors in Tashkeel, Tajweed, Waqf, Hifz), automated quiz generation, quick homework grading, and one-tap PDF report generation.
- **Pain Points:** Tedious paper logs, calculating attendance percentages manually, inconsistent memorization tracking across dozens of students.

### 2.2 Persona 2: The Student (*Talib*)
- **Needs:** Clear daily timetable, immediate visibility of assigned homework, interactive Quran revision targets, self-testing via quizzes, and real-time grades/feedback.
- **Pain Points:** Missed assignment deadlines, lack of clarity on Quranic revision portions, delayed exam results.

### 2.3 Persona 3: The Educational Administrator / Auditor (*Mushrif*)
- **Needs:** School-wide or circle-wide performance analytics, audit trails for grade modifications, student retention metrics, and verified data backups.

---

## 3. System Architecture & Tech Stack

```
┌────────────────────────────────────────────────────────────────────────┐
│                        Presentation Layer                              │
│  Jetpack Compose • Material Design 3 • Navigation Compose (Type-Safe)  │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ UI State / Flow
┌───────────────────────────────────▼────────────────────────────────────┐
│                        ViewModel & Domain Layer                        │
│   ViewModels • UserRoleManager • Clean Architecture Use Cases/Models   │
└───────────────────┬────────────────────────────────┬───────────────────┘
                    │                                │
┌───────────────────▼──────────────┐  ┌──────────────▼───────────────────┐
│     Local Data Layer (Room)      │  │     Remote Data Layer (Cloud)    │
│  - AmjadAppDatabase (Room DB)    │  │  - Firebase Authentication       │
│  - Offline DAO Repositories      │  │  - Cloud Firestore (Multi-Tenant)│
│  - SyncQueue Transaction Engine  │  │  - Firebase Cloud Messaging (FCM)│
│  - SharedPreferences / DataStore │  │  - Gemini Generative AI REST API │
└──────────────────────────────────┘  └──────────────────────────────────┘
```

### 3.1 Technology Stack Details
- **Programming Language:** Kotlin 2.0+ (100% Coroutines & Flow)
- **UI Framework:** Jetpack Compose with Material 3 (M3) Design System
- **State Management:** Android Architecture Components `ViewModel`, `StateFlow`, `SharedFlow`, `collectAsStateWithLifecycle`
- **Local Persistence:** Room Database (SQLite Engine with KSP code generation)
- **Remote Backend & Auth:** Firebase Auth (Email/Password & Reauthentication), Cloud Firestore (NoSQL, Realtime Listeners), Firebase Cloud Messaging (FCM)
- **Artificial Intelligence:** Google Gemini API (Server-Side Key Integration via BuildConfig)
- **Networking & Serialization:** Retrofit / Ktor, KotlinX Serialization (JSON)
- **Build System:** Gradle (Kotlin DSL `.gradle.kts` with Version Catalog `libs.versions.toml`)
- **Testing Frameworks:** JUnit 4, Robolectric, Roborazzi (Visual Regression), Kotlin Coroutines Test

---

## 4. Role-Based Access Control (RBAC) & Security Architecture

### 4.1 Single Source of Truth (`UserRoleManager`)
User role validation is centralized in `UserRoleManager` to eliminate client-side spoofing vulnerabilities:
- **`TEACHER`**: Has full administrative privileges over their created classes, registered students, exams, question banks, attendance records, and announcements.
- **`ADMIN`**: Global administrative rights including systemic auditing and broad educational supervision.
- **`STUDENT`**: Restricted read-only access to their assigned class curriculum, exams, personal submissions, and personal progress logs.
- **`UNASSIGNED`**: Default state for new registrations requiring role onboarding before entering protected screens.

### 4.2 Multi-Tenant Data Isolation Principle
Every document in Cloud Firestore stores a `teacherId` property matching the creator's `request.auth.uid`. Firestore Security Rules enforce:
1. **Teacher Isolation:** Teacher A cannot read, mutate, or delete classes, questions, exams, or student grades belonging to Teacher B.
2. **Student Privacy:** Students can only read records where `studentId == request.auth.uid` or class-wide announcements where `classId == student.classId`.
3. **Immutability of Audit Trails:** Grade submissions and attendance timestamps cannot be tampered with by student clients.

---

## 5. Functional Module Specifications

### 5.1 Authentication & Profile Management
- **Email & Password Authentication:** Standard login, registration with strict password strength validation (minimum 6 characters), and email pattern verification.
- **Password Reset Workflow:** In-app triggers for secure password reset emails via Firebase Authentication.
- **In-App Credential Updates:** Secure email and password change with mandatory re-authentication.
- **Profile Customization:** User display name, contact phone number, and avatar image persistence.

---

### 5.2 Teacher & Student Dashboard
- **Teacher Dashboard:**
  - Real-time KPI cards: Total enrolled students, active classes count, overall attendance percentage today, pending homework submissions for review.
  - Quick action floating shortcuts: Mark attendance, schedule exam, record Quran recitation, create assignment.
  - Recent activity feed and synchronization status badge (Online / Synced / Offline Changes Pending).
- **Student Dashboard:**
  - Personal progress overview: Memorization streak, weekly attendance rate, average GPA/scores.
  - Upcoming events & deadlines list: Next exam countdown, due assignments, scheduled recitation sessions.
  - Recent teacher feedback and announcements carousel.

---

### 5.3 Class & Classroom Management
- **Class CRUD:** Create, update, archive, and delete class groups (e.g., "Halaqah Al-Nukhba", "Tajweed Basics Grade 4").
- **Metadata Fields:** Class Name, Grade/Level, Academic Year, Room/Location, Capacity, Description, Schedule Timetable.
- **Student Enrollment:** One-tap enrollment, student transfer between classes, and batch student removal.

---

### 5.4 Student Roster & Academic Profiles
- **Comprehensive Profile:** Full name, student ID number, guardian name and phone number, enrollment date, medical/personal notes, photo avatar.
- **Student 360° View:**
  - Tab 1: Attendance History & Trends.
  - Tab 2: Quran Memorization Plans & Recitation Performance History.
  - Tab 3: Exam Results & Answer Sheets.
  - Tab 4: Homework Submissions & Teacher Feedback.
  - Tab 5: Cumulative Reports & Certificate Generation.

---

### 5.5 Attendance & Punctuality Engine
- **Attendance States:** `PRESENT` (حاضر), `LATE` (متأخر), `ABSENT` (غائب), `EXCUSED` (مستأذن).
- **Batch Grid & Fast-Swipe Attendance:** Mark an entire classroom in seconds with default 'Present' auto-fill and quick status toggle.
- **Time Tracking:** Check-in time stamping and custom reason notes for tardiness or excused absences.
- **Attendance Statistics:** Real-time calculation of overall attendance percentage, punctuality index, and absent rate over customizable date ranges (weekly, monthly, term).

---

### 5.6 Quran Memorization & Recitation Evaluation (*Al-Tasmie' wal-Hifz*)
- **Surah & Ayah Selection:** Full catalog of 114 Surahs with automatic Ayah count bounds and Arabic Surah names.
- **Plan Management:** Assign distinct Memorization (`HIFZ`), Major Revision (`MURAJA'AH KABIRAH`), or Minor Revision (`MURAJA'AH SAGHIRAH`) targets.
- **Real-Time Error Categorization Engine:**
  - *Memorization Stumble (خطأ حفظ)*
  - *Tajweed Rule Flaw (خطأ تجويد)*
  - *Diacritical/Tashkeel Error (خطأ تشكيل)*
  - *Stopping & Starting Error (خطأ وقف وابتداء)*
  - *Hesitation / Forgetting (تردد ونكوص)*
- **Automatic Scoring & Performance Tiers:**
  - 90% – 100%: **Excellent (ممتاز)**
  - 80% – 89%: **Very Good (جيد جداً)**
  - 70% – 79%: **Good (جيد)**
  - 60% – 69%: **Acceptable (مقبول)**
  - Below 60%: **Needs Follow-Up (يحتاج متابعة)**
- **Audio Feedback:** Audio recording and playback support for asynchronous recitation review.

```
┌────────────────────────────────────────────────────────────────────────┐
│                   Quran Recitation Evaluation Screen                   │
├────────────────────────────────────────────────────────────────────────┤
│ Surah: Al-Baqarah (1 - 25)           Status: In Progress               │
│ [ + ] Memorization: 1  [ + ] Tajweed: 2  [ + ] Tashkeel: 0  [ + ] Waqf: 1 │
│ ────────────────────────────────────────────────────────────────────── │
│ Calculated Score: 92/100  ⭐⭐⭐⭐⭐ (Excellent / ممتاز)              │
│ Notes: "Good adherence to Madd rules; observe Ghunnah on Ayah 18"     │
│ [ 🎙️ Play Recording ]     [ 💾 Save Evaluation to Cloud & Local DB ]   │
└────────────────────────────────────────────────────────────────────────┘
```

---

### 5.7 Examinations, Quizzes & Question Bank
- **Question Bank Repository:** Central repository categorized by subject (Quran, Tajweed, Islamic Studies, Arabic), difficulty level (Easy, Medium, Hard), and tags.
- **Question Types:**
  - Multiple Choice (MCQ) with customizable choice options and single correct answer.
  - True / False (صح / خطأ).
  - Short Answer / Open Text.
- **Exam Configuration:**
  - Title, description, associated class, start date/time, deadline.
  - Time limit countdown timer (e.g., 30 minutes with auto-submission on expiration).
  - Passing score and question shuffling options.
- **Student Exam Experience:**
  - Anti-cheat prevention: Fullscreen exam view, progress bar tracking answered questions, jump-to-question palette.
  - Instant automatic grading for objective questions (MCQ & True/False).
  - Detailed submission breakdown: Correct answers, wrong answers, score percentage, and teacher answer rationale.

---

### 5.8 Homework & Assignments System
- **Assignment Creation:** Title, instructions, target class, maximum score, due date and time.
- **Submission Capabilities:** Text response, document/image upload, or dual submission.
- **Grading Workflow:** Teacher evaluation panel with scoring, rubric notes, corrective guidance, and return-to-student functionality.

---

### 5.9 Announcements & Push Notification Hub
- **Targeted Broadcasting:** Send notices to `ALL` users, a `SPECIFIC_CLASS`, or a `SINGLE_STUDENT`.
- **FCM Push Notification Integration:** Token synchronization with Firestore to deliver real-time notifications on exam announcements, graded assignments, and attendance warnings.
- **In-App Notification Feed:** Category filtering (All, Unread, Academic, System), mark as read, and swipe-to-dismiss.

---

### 5.10 Reports, Analytics & Data Export
- **Report Types:** Individual Student Academic Report, Class Performance Aggregate, Quranic Memorization Progress Sheet, Periodic Attendance Summary.
- **Export Formats:** Print-ready formatting, PDF generation, CSV/Excel tabular export.
- **Visual Analytics:** Performance bar charts, attendance trend curves, and grade distribution histograms.

---

### 5.11 Offline-First Architecture & Sync Queue
- **Local Cache First:** All write operations immediately commit to the local Room database, updating the UI instantaneously (0ms latency).
- **SyncQueue Transaction Engine:**
  - Failed network operations create a `SyncQueueEntity` record with `PENDING` status.
  - Network state listeners trigger background synchronization on connectivity recovery.
  - Automatic retry with exponential backoff and conflict resolution favoring latest authenticated updates.
- **Data Backup & Restore:** Complete offline database snapshot export to encrypted JSON and seamless restore workflow.

---

### 5.12 AI-Assisted Education (Gemini 2.5/Pro Integration)
- **AI Question Generator:** Generates comprehensive quiz questions and distractors based on specific Quranic Surahs or Islamic topics.
- **Automated Performance Summarizer:** Analyzes student attendance and recitation logs to draft personalized progress reports for parents in natural, encouraging Arabic.
- **Tajweed Diagnostic Assistant:** Offers corrective recommendations based on accumulated recitation error patterns.

---

## 6. Data Models & Entity Relationships

```
┌─────────────────┐       1..N       ┌──────────────────┐
│    AppUser      ├──────────────────►    ClassRoom     │
│ (Teacher/Admin) │                  └─────────┬────────┘
└────────┬────────┘                            │ 1..N
         │ 1..N                                │
         ▼                                     ▼
┌─────────────────┐       1..N       ┌──────────────────┐
│      Exam       │                  │     Student      │
└────────┬────────┘                  └─────────┬────────┘
         │ 1..N                                │ 1..N
         ▼                                     ▼
┌─────────────────┐                  ┌──────────────────┐
│ ExamSubmission  │◄─────────────────┤ AttendanceRecord │
└─────────────────┘                  └─────────┬────────┘
                                               │ 1..N
                                               ▼
                                     ┌──────────────────┐
                                     │ RecitationRecord │
                                     └──────────────────┘
```

### 6.1 Core Entities Summary Table

| Entity | Primary Key | Key Attributes | Storage / Sync |
|---|---|---|---|
| **AppUser** | `id` (Firebase UID) | `name`, `email`, `role`, `isTeacher`, `phone`, `avatarUrl`, `isActive` | Firestore (`users/`) + Room |
| **ClassRoom** | `id` (UUID) | `name`, `grade`, `academicYear`, `teacherId`, `schedule`, `capacity` | Firestore (`classes/`) + Room |
| **Student** | `id` (UUID / UID) | `name`, `studentNumber`, `classId`, `teacherId`, `guardianPhone` | Firestore (`students/`) + Room |
| **AttendanceRecord** | `id` (UUID) | `studentId`, `classId`, `teacherId`, `date`, `status`, `checkInTime` | Firestore (`attendance/`) + Room |
| **RecitationRecord** | `id` (UUID) | `studentId`, `teacherId`, `surahNumber`, `fromAyah`, `toAyah`, `score`, `errors` | Firestore (`recitation_records/`) + Room |
| **Exam** | `id` (UUID) | `title`, `classId`, `teacherId`, `durationMinutes`, `passingScore`, `questions` | Firestore (`exams/`) + Room |
| **ExamSubmission** | `id` (UUID) | `examId`, `studentId`, `answers`, `score`, `percentage`, `status` | Firestore (`exam_submissions/`) + Room |
| **Assignment** | `id` (UUID) | `title`, `description`, `classId`, `teacherId`, `maxScore`, `dueDate` | Firestore (`assignments/`) + Room |
| **AssignmentSubmission** | `id` (UUID) | `assignmentId`, `studentId`, `content`, `fileUrl`, `grade`, `feedback` | Firestore (`assignment_submissions/`) + Room |
| **Notification** | `id` (UUID) | `title`, `body`, `targetType`, `targetId`, `senderId`, `isRead`, `timestamp` | Firestore (`notifications/`) + Room |
| **SyncQueueEntity** | `id` (UUID) | `entityType`, `operation`, `payloadJson`, `status`, `retryCount`, `lastError` | Room Local Only (`sync_queue`) |

---

## 7. Non-Functional & Quality Requirements

### 7.1 Performance & Responsiveness
- **Cold App Startup:** < 1.2 seconds on standard Android mid-range hardware.
- **UI Frame Rate:** Smooth 60 FPS / 120 FPS rendering without micro-stutters during LazyColumn scrolls.
- **Local Read Latency:** < 15ms for Room queries with indexed columns.

### 7.2 Reliability & Offline Guarantee
- Zero data loss guarantee during network dropouts; all transactional inputs queue locally with persistent state.
- Graceful degradation when Firebase services are temporarily unreachable.

### 7.3 Security & Compliance
- **TLS 1.3 Encryption** for all network transit.
- **Zero Plaintext Secrets:** API keys strictly stored in environment secrets and injected via `BuildConfig`.
- **Release Keystore Isolation:** Debug keys forbidden in production builds.

### 7.4 Accessibility & Ergonomics
- Minimum interactive touch target size: **48dp x 48dp** (Material 3 compliant).
- Full Right-to-Left (RTL) Arabic typography layout parity.
- Dynamic font scaling support (85% to 150%) without component truncation.

---

## 8. Verification, Testing & Quality Assurance

### 8.1 Automated Test Suites
1. **Security & Logic Suite (`SecurityAndLogicTest.kt`):**
   - RBAC integrity and spoofed `displayName` rejection.
   - Attendance percentage and punctuality calculations.
   - Quran recitation error aggregation and score tier assignment.
   - Automated exam correction and percentage grading.
   - Multi-tenant ownership and data isolation validation.
2. **Local JVM Testing:** High-speed Robolectric test execution without requiring physical emulator boot-up.
3. **Visual Regression:** Roborazzi screenshot verification for critical UI flows.

---

## 9. Release, Deployment & Maintenance Plan

### 9.1 Build Configuration
- **Application ID:** `com.aistudio.educationalapp`
- **Min SDK:** 26 (Android 8.0 Oreo)
- **Target SDK:** 34 / 35 (Android 14 / 15)
- **JVM Target:** Java 11 / 17 compatible

### 9.2 Continuous Monitoring & Maintenance
- Real-time crash diagnostics and FCM delivery health metrics.
- Periodic automated database vacuuming and sync queue compaction.
- Regular synchronization rule audits against evolving educational institutional policies.

---
*Document approved for production deployment and enterprise educational operations.*
