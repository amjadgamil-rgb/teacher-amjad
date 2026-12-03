import re

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

# Make sure to import ReportExportUtils if it's not imported
if "com.example.presentation.reports.ReportExportUtils" not in content:
    content = content.replace("import com.example.ui.theme.WarningAmber", "import com.example.ui.theme.WarningAmber\nimport com.example.presentation.reports.ReportExportUtils")

old_actions = """                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {"""

new_actions = """                actions = {
                    IconButton(onClick = { 
                        ReportExportUtils.exportAnalyticsPdf(context, uiState)
                    }) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "تصدير كملف PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.refresh() }) {"""

content = content.replace(old_actions, new_actions)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)

