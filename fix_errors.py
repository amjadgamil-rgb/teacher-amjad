import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    nav_content = f.read()

nav_content = nav_content.replace("Icons.AutoMirrored.Filled.MenuBook", "Icons.Default.MenuBook")

with open("app/src/main/java/com/example/navigation/Navigation.kt", "w") as f:
    f.write(nav_content)

with open("app/src/main/java/com/example/presentation/student/dashboard/StudentDashboardScreen.kt", "r") as f:
    dash_content = f.read()

dash_content = dash_content.replace("Icons.AutoMirrored.Filled.KeyboardArrowLeft", "Icons.AutoMirrored.Filled.ArrowBack")
dash_content = dash_content.replace("Icons.AutoMirrored.Filled.MenuBook", "Icons.Default.MenuBook")
dash_content = dash_content.replace("Icons.AutoMirrored.Filled.Assignment", "Icons.Default.Assignment")

# Fix AttendanceStatus displayName
status_replacement = """val statusText = when (lastAttendance.status) {
                        AttendanceStatus.PRESENT -> "حاضر"
                        AttendanceStatus.LATE -> "متأخر"
                        AttendanceStatus.ABSENT -> "غائب"
                        AttendanceStatus.EXCUSED -> "معذور"
                    }
                    PremiumCard {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(text = "نسبة الحضور: ${personalStats.attendanceRate.toInt()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "آخر حالة: $statusText (${lastAttendance.date})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)"""

status_pattern = r"PremiumCard \{\n\s*Row\(modifier = Modifier.fillMaxWidth\(\).padding\(16.dp\), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically\) \{\n\s*Column \{\n\s*Text\(text = \"نسبة الحضور: \$\{personalStats.attendanceRate.toInt\(\)\}%\".*?\n\s*Spacer\(modifier = Modifier.height\(4.dp\)\)\n\s*Text\(text = \"آخر حالة: \$\{lastAttendance.status.displayName\} \(\$\{lastAttendance.date\}\)\".*?"

dash_content = re.sub(status_pattern, status_replacement, dash_content, flags=re.DOTALL)

with open("app/src/main/java/com/example/presentation/student/dashboard/StudentDashboardScreen.kt", "w") as f:
    f.write(dash_content)

