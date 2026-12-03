import re

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

content = content.replace("rec.ayahsRange.isNotBlank()", 'true')
content = content.replace("rec.ayahsRange", 'rec.fromAyah.toString() + "-" + rec.toAyah.toString()')
content = content.replace("rec.mistakesCount", "rec.totalErrors")

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "r") as f:
    content = f.read()

content = content.replace("it.mistakesCount", "it.totalErrors")
content = content.replace("rec.mistakesCount", "rec.totalErrors")

with open("app/src/main/java/com/example/presentation/reports/StudentReportScreen.kt", "w") as f:
    f.write(content)
