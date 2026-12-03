import re

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

content = content.replace("assignmentDetails: List<com.example.domain.model.Assignment> = emptyList()", "assignmentDetails: List<com.example.domain.model.Assignment> = emptyList(),\n        action: String = Intent.ACTION_VIEW")
content = content.replace("saveAndOpenPdf(context, pdfDocument, fileName, Intent.ACTION_VIEW)", "saveAndOpenPdf(context, pdfDocument, fileName, action)")

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)
