import re

with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'r') as f:
    content = f.read()

target = """        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionGridCard(
                title = "الطلاب",
                icon = Icons.Default.Groups,
                color = Color(0xFF00E5FF),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToStudents
            )
            QuickActionGridCard(
                title = "الحضور",
                icon = Icons.Default.FactCheck,
                color = Color(0xFF10B981),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToAttendance
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionGridCard(
                title = "الاختبارات",
                icon = Icons.Default.Quiz,
                color = Color(0xFF818CF8),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToExams
            )
            QuickActionGridCard(
                title = "الواجبات",
                icon = Icons.Default.Assignment,
                color = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToAssignments
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionGridCard(
                title = "الحفظ",
                icon = Icons.Default.MenuBook,
                color = Color(0xFF00E5FF),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToQuran
            )
            QuickActionGridCard(
                title = "المراجعة",
                icon = Icons.Default.Autorenew,
                color = Color(0xFFA855F7),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToQuran
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionGridCard(
                title = "الجدول",
                icon = Icons.Default.CalendarMonth,
                color = Color(0xFF38BDF8),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToSchedule
            )
            QuickActionGridCard(
                title = "التقارير",
                icon = Icons.Default.Summarize,
                color = Color(0xFFE879F9),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToReports
            )
        }"""

replacement = """        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الطلاب",
                    icon = Icons.Default.Groups,
                    color = Color(0xFF00E5FF),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToStudents
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الحضور",
                    icon = Icons.Default.FactCheck,
                    color = Color(0xFF10B981),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToAttendance
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الاختبارات",
                    icon = Icons.Default.Quiz,
                    color = Color(0xFF818CF8),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToExams
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الواجبات",
                    icon = Icons.Default.Assignment,
                    color = Color(0xFFF59E0B),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToAssignments
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الحفظ",
                    icon = Icons.Default.MenuBook,
                    color = Color(0xFF00E5FF),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToQuran
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "المراجعة",
                    icon = Icons.Default.Autorenew,
                    color = Color(0xFFA855F7),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToQuran
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "الجدول",
                    icon = Icons.Default.CalendarMonth,
                    color = Color(0xFF38BDF8),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToSchedule
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                QuickActionGridCard(
                    title = "التقارير",
                    icon = Icons.Default.Summarize,
                    color = Color(0xFFE879F9),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onNavigateToReports
                )
            }
        }"""

if target in content:
    content = content.replace(target, replacement)
    with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'w') as f:
        f.write(content)
    print("Replaced successfully in DashboardScreen.kt")
else:
    print("Target not found in DashboardScreen.kt")
