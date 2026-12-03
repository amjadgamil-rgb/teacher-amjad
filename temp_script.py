import re

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

# I will add a new method exportDetailedStudentPdf
new_method = """
    // ==========================================
    // DETAILED STUDENT REPORT
    // ==========================================
    fun exportDetailedStudentPdf(
        context: Context,
        student: Student,
        className: String,
        performance: StudentPerformance,
        period: String,
        teacherNotes: String = "",
        includeAttendance: Boolean = true,
        includeRecitation: Boolean = true,
        includeExams: Boolean = true,
        includeAssignments: Boolean = true,
        attendanceRecords: List<com.example.domain.model.AttendanceRecord> = emptyList(),
        recitations: List<com.example.domain.model.QuranRecitationRecord> = emptyList(),
        exams: List<com.example.domain.model.ExamSubmission> = emptyList(),
        examDetails: List<com.example.domain.model.Exam> = emptyList(),
        assignments: List<com.example.domain.model.Submission> = emptyList(),
        assignmentDetails: List<com.example.domain.model.Assignment> = emptyList()
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            val paint = Paint()
            val textPaint = Paint().apply { color = darkTextColor; textSize = 11f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = primaryColor; textSize = 13f; isFakeBoldText = true; isAntiAlias = true }
            val titlePaint = Paint().apply { color = primaryColor; textSize = 16f; isFakeBoldText = true; isAntiAlias = true }
            val successPaint = Paint().apply { color = AndroidColor.rgb(46, 125, 50); textSize = 11f; isAntiAlias = true }
            val warnPaint = Paint().apply { color = AndroidColor.rgb(211, 47, 47); textSize = 11f; isAntiAlias = true }
            val linePaint = Paint().apply { color = borderColor; strokeWidth = 1f }

            var y = 30f
            
            fun checkNewPage() {
                if (y > 780f) {
                    pdfDocument.finishPage(page)
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = 40f
                }
            }

            // Top Header Banner
            paint.color = primaryColor
            canvas.drawRect(25f, y, 570f, y + 55f, paint)

            val bannerTitlePaint = Paint().apply { color = AndroidColor.WHITE; textSize = 18f; isFakeBoldText = true; isAntiAlias = true }
            canvas.drawText("تطبيق الأستاذ أمجد - تقرير أداء الطالب التفصيلي", 40f, y + 35f, bannerTitlePaint)
            y += 70f

            // Student Info Card
            paint.color = headerBgColor
            canvas.drawRect(25f, y, 570f, y + 90f, paint)
            canvas.drawText("اسم الطالب: ${student.name}", 40f, y + 26f, headerPaint)
            canvas.drawText("الفصل الدراسي: ${className.ifBlank { "غير محدد" }}", 40f, y + 48f, textPaint)
            canvas.drawText("الفترة الزمنية: $period", 40f, y + 70f, textPaint)
            
            val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar"))
            canvas.drawText("تاريخ التقرير: ${dateFormat.format(Date())}", 350f, y + 70f, textPaint)
            y += 110f

            // Summary Section
            canvas.drawText("ملخص الأداء", 25f, y, titlePaint)
            canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
            y += 25f
            
            canvas.drawText("التقييم العام: ${performance.evaluationLevel.title} (${performance.compositeScore.toInt()}%)", 30f, y, headerPaint)
            canvas.drawText("الاختبارات: ${performance.avgExamScore.toInt()}%", 30f, y + 20f, textPaint)
            canvas.drawText("الواجبات: ${performance.avgAssignmentScore.toInt()}%", 150f, y + 20f, textPaint)
            canvas.drawText("التسميع: ${performance.quranRecitationAvgScore.toInt()}%", 270f, y + 20f, textPaint)
            canvas.drawText("الحضور: ${performance.attendanceRate.toInt()}%", 390f, y + 20f, textPaint)
            y += 50f

            if (includeAttendance) {
                checkNewPage()
                canvas.drawText("سجل الحضور والمواظبة", 25f, y, titlePaint)
                canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
                y += 25f
                if (attendanceRecords.isEmpty()) {
                    canvas.drawText("لا توجد بيانات خلال الفترة المحددة.", 30f, y, textPaint)
                    y += 20f
                } else {
                    canvas.drawText("التاريخ", 40f, y, headerPaint)
                    canvas.drawText("الحالة", 150f, y, headerPaint)
                    canvas.drawText("الملاحظات", 300f, y, headerPaint)
                    y += 15f
                    attendanceRecords.take(15).forEach { record ->
                        checkNewPage()
                        canvas.drawText(SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(record.createdAt)), 40f, y, textPaint)
                        val statusText = when(record.status.name) {
                            "PRESENT" -> "حاضر"
                            "ABSENT" -> "غائب"
                            "LATE" -> "متأخر"
                            "EXCUSED" -> "بعذر"
                            else -> "غير معروف"
                        }
                        canvas.drawText(statusText, 150f, y, if (record.status.name == "ABSENT") warnPaint else if(record.status.name == "PRESENT") successPaint else textPaint)
                        canvas.drawText(record.notes ?: "-", 300f, y, textPaint)
                        y += 20f
                    }
                    if(attendanceRecords.size > 15) {
                        canvas.drawText("... و ${attendanceRecords.size - 15} سجلات أخرى", 40f, y, textPaint)
                        y += 20f
                    }
                }
                y += 10f
            }

            if (includeRecitation) {
                checkNewPage()
                canvas.drawText("سجل القرآن والتسميع", 25f, y, titlePaint)
                canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
                y += 25f
                if (recitations.isEmpty()) {
                    canvas.drawText("لا توجد بيانات خلال الفترة المحددة.", 30f, y, textPaint)
                    y += 20f
                } else {
                    canvas.drawText("التاريخ", 40f, y, headerPaint)
                    canvas.drawText("السورة والآيات", 130f, y, headerPaint)
                    canvas.drawText("الدرجة", 330f, y, headerPaint)
                    canvas.drawText("الأخطاء", 400f, y, headerPaint)
                    y += 15f
                    recitations.take(15).forEach { rec ->
                        checkNewPage()
                        canvas.drawText(SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(rec.createdAt)), 40f, y, textPaint)
                        val range = if (rec.ayahsRange.isNotBlank()) "(${rec.ayahsRange})" else ""
                        canvas.drawText("${rec.surahName} $range", 130f, y, textPaint)
                        canvas.drawText("${rec.score}", 330f, y, textPaint)
                        canvas.drawText("${rec.mistakesCount}", 400f, y, if(rec.mistakesCount > 0) warnPaint else textPaint)
                        y += 20f
                    }
                }
                y += 10f
            }

            if (includeExams) {
                checkNewPage()
                canvas.drawText("سجل الاختبارات", 25f, y, titlePaint)
                canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
                y += 25f
                if (exams.isEmpty()) {
                    canvas.drawText("لا توجد بيانات خلال الفترة المحددة.", 30f, y, textPaint)
                    y += 20f
                } else {
                    canvas.drawText("التاريخ", 40f, y, headerPaint)
                    canvas.drawText("اسم الاختبار", 130f, y, headerPaint)
                    canvas.drawText("الدرجة", 350f, y, headerPaint)
                    y += 15f
                    exams.take(15).forEach { sub ->
                        checkNewPage()
                        val exam = examDetails.find { it.id == sub.examId }
                        val examName = exam?.title ?: "اختبار"
                        val maxScore = exam?.totalScore ?: 100
                        canvas.drawText(SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(sub.submittedAt)), 40f, y, textPaint)
                        canvas.drawText(examName, 130f, y, textPaint)
                        canvas.drawText("${sub.score} / $maxScore", 350f, y, textPaint)
                        y += 20f
                    }
                }
                y += 10f
            }

            if (includeAssignments) {
                checkNewPage()
                canvas.drawText("سجل الواجبات", 25f, y, titlePaint)
                canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
                y += 25f
                if (assignments.isEmpty()) {
                    canvas.drawText("لا توجد بيانات خلال الفترة المحددة.", 30f, y, textPaint)
                    y += 20f
                } else {
                    canvas.drawText("التاريخ", 40f, y, headerPaint)
                    canvas.drawText("اسم الواجب", 130f, y, headerPaint)
                    canvas.drawText("الدرجة", 400f, y, headerPaint)
                    y += 15f
                    assignments.take(15).forEach { sub ->
                        checkNewPage()
                        val assignment = assignmentDetails.find { it.id == sub.assignmentId }
                        val assignName = assignment?.title ?: "واجب"
                        canvas.drawText(SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(sub.submittedAt)), 40f, y, textPaint)
                        canvas.drawText(assignName, 130f, y, textPaint)
                        val scoreText = if (sub.score != null) "${sub.score} / 100" else "غير مقيّم"
                        canvas.drawText(scoreText, 400f, y, textPaint)
                        y += 20f
                    }
                }
                y += 10f
            }

            if (teacherNotes.isNotBlank()) {
                checkNewPage()
                canvas.drawText("ملاحظات وتوجيهات المعلم", 25f, y, titlePaint)
                canvas.drawLine(25f, y + 5f, 570f, y + 5f, linePaint)
                y += 25f
                val words = teacherNotes.split(" ")
                var currentLine = ""
                for (word in words) {
                    if (textPaint.measureText("$currentLine $word") < 500f) {
                        currentLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                    } else {
                        canvas.drawText(currentLine, 30f, y, textPaint)
                        y += 20f
                        checkNewPage()
                        currentLine = word
                    }
                }
                if (currentLine.isNotEmpty()) {
                    canvas.drawText(currentLine, 30f, y, textPaint)
                    y += 20f
                }
            }

            pdfDocument.finishPage(page)
            
            val fileName = "StudentReport_${student.name}_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.pdf"
            saveAndOpenPdf(context, pdfDocument, fileName)
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل تصدير التقرير: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
"""

content = content.replace("    private fun saveAndOpenPdf", new_method + "\n    private fun saveAndOpenPdf")

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)

