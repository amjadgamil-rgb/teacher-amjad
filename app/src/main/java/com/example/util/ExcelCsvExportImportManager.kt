package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Student
import com.example.domain.model.StudentStatus
import com.example.presentation.reports.MonthlyQuranRingSummary
import com.example.presentation.reports.MonthlySchoolSummary
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

/**
 * 📊 Official Excel / CSV Export & Import Engine (UTF-8 with BOM)
 *
 * Prepends `\uFEFF` (UTF-8 Byte Order Mark) so Microsoft Excel, Google Sheets,
 * and LibreOffice Calc render Arabic RTL characters cleanly without Mojibake.
 */
object ExcelCsvExportImportManager {

    private const val UTF8_BOM = "\uFEFF"

    /**
     * Escapes a cell value according to RFC 4180 CSV rules.
     */
    fun escapeCsvCell(value: Any?): String {
        val raw = value?.toString()?.trim() ?: ""
        val sanitized = raw.replace("\r\n", " | ").replace("\n", " | ").replace("\r", " | ")
        return if (sanitized.contains(",") || sanitized.contains("\"") || sanitized.contains(";")) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    fun formatCsvRow(cells: List<Any?>): String {
        return cells.joinToString(",") { escapeCsvCell(it) }
    }

    /**
     * Parses a single CSV line supporting quoted cells and commas/semicolons.
     */
    fun parseCsvLine(line: String): List<String> {
        val cleaned = line.removePrefix(UTF8_BOM).trim()
        if (cleaned.isEmpty()) return emptyList()
        val delimiter = if (cleaned.count { it == ';' } > cleaned.count { it == ',' }) ';' else ','
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < cleaned.length && cleaned[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    /**
     * 1. Export Monthly Quran Ring Report to Excel-compatible CSV
     */
    fun exportMonthlyQuranCsv(
        context: Context,
        summary: MonthlyQuranRingSummary,
        monthLabel: String
    ) {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(formatCsvRow(listOf("التقرير الشهري الشامل - حلقة ربيعة بن كعب الأسلمي", monthLabel, "إشراف الأستاذ أمجد المحمدي")))
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "إجمالي الطلاب: ${summary.totalStudents}",
                    "أيام التسجيل: ${summary.totalRecordedDays}",
                    "نسبة الحضور العامة: ${String.format(Locale.US, "%.1f%%", summary.overallAttendanceRate)}",
                    "جلسات الحفظ: ${summary.totalMemorizationSessions}",
                    "جلسات المراجعة: ${summary.totalRevisionSessions}",
                    "إجمالي الآيات المحفوظة: ${summary.totalAyahsMemorized}"
                )
            )
        )
        sb.appendLine()

        // Table Header
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "م",
                    "الرقم الأكاديمي",
                    "اسم الطالب",
                    "أيام الحضور",
                    "أيام الغياب",
                    "أيام الاستئذان",
                    "نسبة المواظبة (%)",
                    "أيام الحفظ",
                    "إجمالي الآيات المحفوظة",
                    "السور المحفوظة",
                    "آخر حفظ مسجل",
                    "أيام المراجعة",
                    "إجمالي الآيات المراجعة",
                    "السور المراجعة",
                    "آخر مراجعة مسجلة",
                    "الحالة والمتابعة",
                    "ملاحظات المعلم"
                )
            )
        )

        summary.studentReports.forEachIndexed { index, st ->
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        index + 1,
                        st.studentNumber.ifBlank { st.studentId },
                        st.studentName,
                        st.presentCount,
                        st.absentCount,
                        st.excusedCount,
                        String.format(Locale.US, "%.1f", st.attendanceRate),
                        st.memorizationDaysCount,
                        st.totalAyahsMemorized,
                        st.memorizedSurahs.joinToString(" - ").ifBlank { "—" },
                        st.latestMemorization,
                        st.revisionDaysCount,
                        st.totalAyahsRevised,
                        st.revisedSurahs.joinToString(" - ").ifBlank { "—" },
                        st.latestRevision,
                        if (st.needsFollowUp) "يحتاج متابعة (${st.followUpReasons.joinToString("، ")})" else "منتظم ومتميز",
                        st.teacherNotes
                    )
                )
            )
        }

        val safeMonth = monthLabel.replace(" ", "_")
        writeAndShareCsv(
            context = context,
            fileName = "تقرير_حلقة_القرآن_${safeMonth}.csv",
            csvContent = sb.toString(),
            chooserTitle = "تصدير كشف الحلقة الشهري (Excel / CSV)"
        )
    }

    /**
     * 2. Export Monthly Government School Report to Excel-compatible CSV
     */
    fun exportMonthlySchoolCsv(
        context: Context,
        summary: MonthlySchoolSummary,
        monthLabel: String
    ) {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(formatCsvRow(listOf("التقرير الشهري الشامل - المدرسة الحكومية", monthLabel, "إشراف الأستاذ أمجد المحمدي")))
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "إجمالي الطلاب: ${summary.totalStudents}",
                    "أيام الدراسة المسجلة: ${summary.totalRecordedDays}",
                    "نسبة الحضور العامة: ${String.format(Locale.US, "%.1f%%", summary.overallAttendanceRate)}",
                    "معدل الاختبارات: ${String.format(Locale.US, "%.1f%%", summary.averageExamScore)}",
                    "نسبة النجاح: ${String.format(Locale.US, "%.1f%%", summary.examPassRate)}",
                    "إنجاز الواجبات: ${String.format(Locale.US, "%.1f%%", summary.assignmentCompletionRate)}"
                )
            )
        )
        sb.appendLine()

        sb.appendLine(
            formatCsvRow(
                listOf(
                    "م",
                    "الرقم الأكاديمي",
                    "اسم الطالب",
                    "أيام الحضور",
                    "أيام الغياب",
                    "أيام الاستئذان",
                    "نسبة المواظبة (%)",
                    "عدد الاختبارات",
                    "متوسط الاختبارات (%)",
                    "أعلى درجة",
                    "أقل درجة",
                    "الواجبات المسلمة",
                    "الواجبات المتأخرة",
                    "الواجبات غير المسلمة",
                    "نسبة إنجاز الواجبات (%)",
                    "الحالة والمتابعة",
                    "ملاحظات المعلم"
                )
            )
        )

        summary.studentReports.forEachIndexed { index, st ->
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        index + 1,
                        st.studentNumber.ifBlank { st.studentId },
                        st.studentName,
                        st.presentCount,
                        st.absentCount,
                        st.excusedCount,
                        String.format(Locale.US, "%.1f", st.attendanceRate),
                        st.examsTakenCount,
                        String.format(Locale.US, "%.1f", st.avgExamScore),
                        String.format(Locale.US, "%.1f", st.highestExamScore),
                        String.format(Locale.US, "%.1f", st.lowestExamScore),
                        st.homeworkSubmittedCount,
                        st.homeworkLateCount,
                        st.homeworkUnsubmittedCount,
                        String.format(Locale.US, "%.1f", st.homeworkCompletionRate),
                        if (st.needsFollowUp) "يحتاج متابعة (${st.followUpReasons.joinToString("، ")})" else "منتظم",
                        st.teacherNotes
                    )
                )
            )
        }

        val safeMonth = monthLabel.replace(" ", "_")
        writeAndShareCsv(
            context = context,
            fileName = "تقرير_المدرسة_الحكومية_${safeMonth}.csv",
            csvContent = sb.toString(),
            chooserTitle = "تصدير كشف المدرسة الشهري (Excel / CSV)"
        )
    }

    /**
     * 3. Export Daily Attendance Sheet to Excel-compatible CSV
     */
    fun exportDailyAttendanceCsv(
        context: Context,
        className: String,
        date: String,
        students: List<Student>,
        attendanceMap: Map<String, AttendanceStatus>,
        notesMap: Map<String, String>
    ) {
        val sb = StringBuilder(UTF8_BOM)
        val sectionTitle = className.ifBlank { "جميع الفصول والحلقات" }
        val presentCount = students.count { (attendanceMap[it.id] ?: AttendanceStatus.PRESENT) == AttendanceStatus.PRESENT }
        val absentCount = students.count { attendanceMap[it.id] == AttendanceStatus.ABSENT }
        val lateCount = students.count { attendanceMap[it.id] == AttendanceStatus.LATE }
        val excusedCount = students.count { attendanceMap[it.id] == AttendanceStatus.EXCUSED }

        sb.appendLine(formatCsvRow(listOf("كشف الحضور والغياب اليومي", sectionTitle, "التاريخ: $date")))
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "إجمالي الطلاب: ${students.size}",
                    "حاضر: $presentCount",
                    "غائب: $absentCount",
                    "متأخر: $lateCount",
                    "مستأذن: $excusedCount"
                )
            )
        )
        sb.appendLine()

        sb.appendLine(
            formatCsvRow(
                listOf(
                    "م",
                    "الرقم الأكاديمي",
                    "اسم الطالب",
                    "القسم / الفصل",
                    "حالة الحضور",
                    "ملاحظات اليوم",
                    "اسم ولي الأمر",
                    "جوال ولي الأمر"
                )
            )
        )

        students.forEachIndexed { index, student ->
            val status = attendanceMap[student.id] ?: AttendanceStatus.PRESENT
            val statusArabic = when (status) {
                AttendanceStatus.PRESENT -> "حاضر"
                AttendanceStatus.ABSENT -> "غائب"
                AttendanceStatus.LATE -> "متأخر"
                AttendanceStatus.EXCUSED -> "مستأذن / بعذر"
            }
            val note = notesMap[student.id].orEmpty()
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        index + 1,
                        student.studentNumber.ifBlank { student.id },
                        student.name,
                        student.classRoom.ifBlank { student.sectionDisplayName },
                        statusArabic,
                        note.ifBlank { "—" },
                        student.parentName.ifBlank { "ولي أمر ${student.name}" },
                        student.phone.ifBlank { "—" }
                    )
                )
            )
        }

        val safeDate = date.replace("/", "-").replace(" ", "_")
        writeAndShareCsv(
            context = context,
            fileName = "كشف_حضور_${safeDate}.csv",
            csvContent = sb.toString(),
            chooserTitle = "تصدير كشف الحضور اليومي (Excel / CSV)"
        )
    }

    /**
     * 4. Export Full Student Roster to Excel-compatible CSV
     */
    fun exportStudentsListCsv(
        context: Context,
        students: List<Student>,
        sectionTitle: String = "جميع الطلاب"
    ) {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "الاسم الكامل",
                    "الرقم الأكاديمي",
                    "القسم (quran/school)",
                    "الفصل أو الحلقة",
                    "الصف الدراسي",
                    "اسم ولي الأمر",
                    "رقم الجوال",
                    "المعدل العام",
                    "الحالة",
                    "ملاحظات"
                )
            )
        )

        students.forEach { st ->
            sb.appendLine(
                formatCsvRow(
                    listOf(
                        st.name,
                        st.studentNumber.ifBlank { st.id },
                        if (st.isQuranStudent) "quran" else "school",
                        st.classRoom.ifBlank { st.sectionDisplayName },
                        st.grade.ifBlank { if (st.isQuranStudent) "حلقة تحفيظ" else "الصف الأول" },
                        st.parentName,
                        st.phone,
                        String.format(Locale.US, "%.1f", st.averageScore),
                        st.status.title,
                        st.notes
                    )
                )
            )
        }

        val safeTitle = sectionTitle.replace(" ", "_")
        writeAndShareCsv(
            context = context,
            fileName = "قائمة_الطلاب_${safeTitle}.csv",
            csvContent = sb.toString(),
            chooserTitle = "تصدير قائمة الطلاب (Excel / CSV)"
        )
    }

    /**
     * 5. Export Sample CSV Template for Bulk Student Import
     */
    fun exportSampleStudentsTemplateCsv(context: Context) {
        val sb = StringBuilder(UTF8_BOM)
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "الاسم الكامل",
                    "الرقم الأكاديمي",
                    "القسم (quran/school)",
                    "الفصل أو الحلقة",
                    "الصف الدراسي",
                    "اسم ولي الأمر",
                    "رقم الجوال",
                    "ملاحظات"
                )
            )
        )
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "عبدالرحمن خالد المحمدي",
                    "2026101",
                    "quran",
                    "حلقة ربيعة بن كعب الأسلمي",
                    "حلقة القرآن الكريم",
                    "خالد المحمدي",
                    "0501234567",
                    "طالب متميز في الحفظ"
                )
            )
        )
        sb.appendLine(
            formatCsvRow(
                listOf(
                    "فهد سلطان الحربي",
                    "2026202",
                    "school",
                    "المدرسة الحكومية",
                    "الصف السادس",
                    "سلطان الحربي",
                    "0559876543",
                    "منتظم"
                )
            )
        )

        writeAndShareCsv(
            context = context,
            fileName = "نموذج_استيراد_الطلاب.csv",
            csvContent = sb.toString(),
            chooserTitle = "مشاركة نموذج استيراد الطلاب (Excel / CSV)"
        )
    }

    /**
     * 6. Parse Students from an uploaded CSV InputStream or Raw Text
     */
    fun parseStudentsFromCsvText(
        csvText: String,
        defaultStudentType: String = "quran",
        defaultClassId: String = "class_quran_rabiah",
        defaultClassName: String = "حلقة ربيعة بن كعب الأسلمي"
    ): List<Student> {
        val lines = csvText
            .removePrefix(UTF8_BOM)
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<Student>()
        val now = System.currentTimeMillis()

        lines.forEachIndexed { index, line ->
            val cols = parseCsvLine(line)
            if (cols.isEmpty()) return@forEachIndexed

            val firstCell = cols[0].removePrefix(UTF8_BOM).trim()
            // Skip header row if detected
            if (index == 0 && (
                        firstCell.contains("الاسم") ||
                        firstCell.equals("name", ignoreCase = true) ||
                        firstCell == "م"
                    )
            ) {
                return@forEachIndexed
            }

            val name = firstCell
            if (name.length < 2) return@forEachIndexed

            val studentNum = cols.getOrNull(1)?.trim().orEmpty()
                .ifBlank { "2026${(100 + index)}" }

            val rawSection = cols.getOrNull(2)?.trim().orEmpty()
            val isQuran = when {
                rawSection.contains("quran", ignoreCase = true) ||
                        rawSection.contains("قرآن") ||
                        rawSection.contains("حلقة") ||
                        rawSection.contains("ربيعة") -> true
                rawSection.contains("school", ignoreCase = true) ||
                        rawSection.contains("مدرس") ||
                        rawSection.contains("عام") -> false
                else -> defaultStudentType.equals("quran", ignoreCase = true)
            }

            val classRoom = cols.getOrNull(3)?.trim().orEmpty().ifBlank {
                if (isQuran) "حلقة ربيعة بن كعب الأسلمي" else defaultClassName.ifBlank { "المدرسة الحكومية" }
            }
            val grade = cols.getOrNull(4)?.trim().orEmpty().ifBlank {
                if (isQuran) "حلقة تحفيظ القرآن" else "التعليم العام"
            }
            val parentName = cols.getOrNull(5)?.trim().orEmpty().ifBlank {
                val parts = name.split(" ").filter { it.isNotBlank() }
                if (parts.size >= 2) parts.drop(1).joinToString(" ") else "ولي أمر $name"
            }
            val phone = cols.getOrNull(6)?.trim().orEmpty()
            val notes = cols.getOrNull(7)?.trim().orEmpty()

            val resolvedClassId = if (isQuran) {
                "class_quran_rabiah"
            } else {
                defaultClassId.takeIf { it.isNotBlank() && !it.contains("quran") } ?: "class_school_main"
            }

            result.add(
                Student(
                    id = "stu_imp_${UUID.randomUUID().toString().take(8)}",
                    name = name,
                    studentNumber = studentNum,
                    studentType = if (isQuran) "quran" else "school",
                    classId = resolvedClassId,
                    classRoom = classRoom,
                    grade = grade,
                    parentName = parentName,
                    phone = phone,
                    notes = notes,
                    averageScore = 95.0,
                    status = StudentStatus.ACTIVE,
                    createdAt = now + index
                )
            )
        }

        return result
    }

    fun parseStudentsFromUri(
        context: Context,
        uri: Uri,
        defaultStudentType: String = "quran",
        defaultClassId: String = "class_quran_rabiah",
        defaultClassName: String = "حلقة ربيعة بن كعب الأسلمي"
    ): List<Student> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                parseStudentsFromInputStream(
                    inputStream = inputStream,
                    defaultStudentType = defaultStudentType,
                    defaultClassId = defaultClassId,
                    defaultClassName = defaultClassName
                )
            } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun parseStudentsFromInputStream(
        inputStream: InputStream,
        defaultStudentType: String = "quran",
        defaultClassId: String = "class_quran_rabiah",
        defaultClassName: String = "حلقة ربيعة بن كعب الأسلمي"
    ): List<Student> {
        val text = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)).use { it.readText() }
        return parseStudentsFromCsvText(
            csvText = text,
            defaultStudentType = defaultStudentType,
            defaultClassId = defaultClassId,
            defaultClassName = defaultClassName
        )
    }

    private fun writeAndShareCsv(
        context: Context,
        fileName: String,
        csvContent: String,
        chooserTitle: String
    ) {
        try {
            val exportDir = File(context.cacheDir, "reports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val file = File(exportDir, fileName)
            FileOutputStream(file).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write(csvContent)
                    writer.flush()
                }
            }

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName.removeSuffix(".csv"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                context,
                "تعذر تصدير ملف Excel/CSV: ${e.localizedMessage}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
