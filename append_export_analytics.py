import re

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

new_method = """
    fun exportAnalyticsPdf(
        context: Context,
        uiState: com.example.presentation.analytics.TeacherAnalyticsUiState
    ) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas
            val paint = Paint()
            val textPaint = Paint().apply { color = darkTextColor; textSize = 12f; isAntiAlias = true }
            val headerPaint = Paint().apply { color = primaryColor; textSize = 14f; isFakeBoldText = true; isAntiAlias = true }
            val linePaint = Paint().apply { color = borderColor; strokeWidth = 1f }
            
            var y = 30f
            
            // Top Header Bar
            paint.color = primaryColor
            canvas.drawRect(25f, y, 570f, y + 55f, paint)
            val bannerTitlePaint = Paint().apply { color = AndroidColor.WHITE; textSize = 18f; isFakeBoldText = true; isAntiAlias = true }
            canvas.drawText("تطبيق الأستاذ أمجد - تقرير الإحصائيات المتقدمة", 40f, y + 35f, bannerTitlePaint)
            y += 70f
            
            // Period and Class Info
            canvas.drawText("الفترة: ${uiState.selectedPeriod.displayName}", 40f, y, headerPaint)
            val classText = uiState.classes.find { it.id == uiState.selectedClassId }?.name ?: "جميع الفصول"
            canvas.drawText("الفصل: $classText", 400f, y, textPaint)
            y += 25f
            canvas.drawLine(25f, y, 570f, y, linePaint)
            y += 25f
            
            // Summary Stats
            canvas.drawText("ملخص الأداء", 40f, y, headerPaint)
            y += 20f
            val summary = uiState.summary
            canvas.drawText("عدد الطلاب: ${summary.totalStudents}", 40f, y, textPaint)
            canvas.drawText("نسبة الحضور: ${summary.attendanceRate}", 200f, y, textPaint)
            y += 20f
            canvas.drawText("متوسط التسميع: ${summary.recitationAvg}", 40f, y, textPaint)
            canvas.drawText("متوسط الاختبارات: ${summary.examAvg}", 200f, y, textPaint)
            y += 30f
            canvas.drawLine(25f, y, 570f, y, linePaint)
            y += 25f
            
            // Attendance Stats
            canvas.drawText("تحليل الحضور", 40f, y, headerPaint)
            y += 20f
            val att = uiState.attendance
            canvas.drawText("سجلات الحضور: ${att.totalRecords} | حاضر: ${att.presentCount} | غائب: ${att.absentCount}", 40f, y, textPaint)
            y += 30f
            canvas.drawLine(25f, y, 570f, y, linePaint)
            y += 25f
            
            // Quran Stats
            canvas.drawText("تحليل التسميع", 40f, y, headerPaint)
            y += 20f
            val rec = uiState.recitation
            canvas.drawText("الجلسات: ${rec.totalSessions} | متوسط الدرجة: ${String.format(Locale.US, "%.1f", rec.averageScore ?: 0.0)}", 40f, y, textPaint)
            y += 30f
            canvas.drawLine(25f, y, 570f, y, linePaint)
            y += 25f
            
            // Exams Stats
            canvas.drawText("تحليل الاختبارات", 40f, y, headerPaint)
            y += 20f
            val exm = uiState.exams
            canvas.drawText("المحاولات: ${exm.totalSubmissions} | متوسط الدرجات: ${String.format(Locale.US, "%.1f%%", exm.averageScore ?: 0.0)}", 40f, y, textPaint)
            y += 30f
            
            // Follow up Students
            if (uiState.followUpStudents.isNotEmpty()) {
                if (y > 750f) {
                    pdfDocument.finishPage(page)
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = 40f
                }
                canvas.drawText("طلاب يحتاجون المتابعة:", 40f, y, headerPaint)
                y += 20f
                uiState.followUpStudents.take(15).forEach { alert ->
                    if (y > 800f) {
                        pdfDocument.finishPage(page)
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        y = 40f
                    }
                    canvas.drawText("- ${alert.studentName}: ${alert.reason} (${alert.indicator})", 40f, y, textPaint)
                    y += 20f
                }
            }
            
            pdfDocument.finishPage(page)
            
            // Save to File
            val fileName = "Analytics_Report_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.pdf"
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()
            
            Toast.makeText(context, "تم تصدير التقرير إلى التنزيلات: $fileName", Toast.LENGTH_LONG).show()
            
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "فشل تصدير التقرير: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
"""

# add it before the last closing brace
last_brace_index = content.rfind("}")
content = content[:last_brace_index] + new_method + content[last_brace_index:]

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)

