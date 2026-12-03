import re

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "r") as f:
    content = f.read()

pattern = r"                    if \(student != null\) \{.*?                    \}"

new_code = """                    if (student != null) {
                        IconButton(onClick = { showFilterDialog = true }) {
                            Icon(Icons.Default.FilterList, contentDescription = "تصفية الأقسام", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotes,
                                    includeAttendance = includeAttendance,
                                    includeRecitation = includeRecitation,
                                    includeExams = includeExams,
                                    includeAssignments = includeAssignments,
                                    attendanceRecords = attendance,
                                    recitations = recitations,
                                    exams = exams,
                                    examDetails = state.exams,
                                    assignments = assignments,
                                    assignmentDetails = state.assignments,
                                    action = Intent.ACTION_SEND
                                )
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة التقرير", tint = NeonCyan)
                        }
                        IconButton(
                            onClick = {
                                ReportExportUtils.exportDetailedStudentPdf(
                                    context = context,
                                    student = student,
                                    className = className,
                                    performance = performance,
                                    period = state.selectedPeriod,
                                    teacherNotes = teacherNotes,
                                    includeAttendance = includeAttendance,
                                    includeRecitation = includeRecitation,
                                    includeExams = includeExams,
                                    includeAssignments = includeAssignments,
                                    attendanceRecords = attendance,
                                    recitations = recitations,
                                    exams = exams,
                                    examDetails = state.exams,
                                    assignments = assignments,
                                    assignmentDetails = state.assignments,
                                    action = Intent.ACTION_VIEW
                                )
                            }
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "تصدير PDF", tint = SuccessGreen)
                        }
                    }"""

content = re.sub(pattern, new_code, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "w") as f:
    f.write(content)

