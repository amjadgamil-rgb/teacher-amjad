with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

target = """        // List of the 7 Quran students
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            summary.studentReports.forEachIndexed { index, studentReport ->
                QuranStudentCard(
                    index = index + 1,
                    report = studentReport,
                    onViewReport = { onViewStudent(studentReport) }
                )
            }
        }"""

content = content.replace(target, "")

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
    f.write(content)
