import re

with open('app/src/main/java/com/example/presentation/reports/ReportsScreen.kt', 'r') as f:
    content = f.read()

start_marker = r'        // Section Title\n        Text\(\n            text = "📂 بطاقات التقارير التفصيلية المتاحة:"'
end_marker = r'            onClickShare = onShareGeneralReport\n        \)\n    \}\n\}'

match = re.search(f'({start_marker}.*?{end_marker})', content, re.DOTALL)

if match:
    replacement = """        // Section Title
        Text(
            text = "📂 بطاقات التقارير التفصيلية المتاحة:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Reports Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير طالب تفصيلي",
                    badgeText = "${stats.totalStudents} طالب",
                    icon = Icons.Default.Person,
                    iconColor = NeonCyan,
                    gradientColors = listOf(Color(0xFF0072FF), Color(0xFF00C6FF)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(1) }
                )
                CompactReportLauncherCard(
                    title = "تقرير الفصل الدراسي",
                    badgeText = "${stats.totalClasses} فصول",
                    icon = Icons.Default.Class,
                    iconColor = NeonBlue,
                    gradientColors = listOf(Color(0xFF4A00E0), Color(0xFF8E2DE2)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(2) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير الحضور والمواظبة",
                    badgeText = "${stats.attendanceRate.toInt()}% مواظبة",
                    icon = Icons.Default.FactCheck,
                    iconColor = SuccessGreen,
                    gradientColors = listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(3) }
                )
                CompactReportLauncherCard(
                    title = "تقرير الواجبات المدرسية",
                    badgeText = "${stats.assignmentCompletionRate.toInt()}% إنجاز",
                    icon = Icons.Default.Assignment,
                    iconColor = NeonPurple,
                    gradientColors = listOf(Color(0xFF7F00FF), Color(0xFFE100FF)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(4) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "تقرير الاختبارات والتقييمات",
                    badgeText = "${stats.examPassRate.toInt()}% نجاح",
                    icon = Icons.Default.Quiz,
                    iconColor = Color(0xFFFF9800),
                    gradientColors = listOf(Color(0xFFFF512F), Color(0xFFF09819)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(5) }
                )
                CompactReportLauncherCard(
                    title = "تقرير القرآن الكريم والتسميع",
                    badgeText = "${stats.totalMemorizedAyahs} آية",
                    icon = Icons.Default.MenuBook,
                    iconColor = Color(0xFF00BFA5),
                    gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(6) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactReportLauncherCard(
                    title = "التقرير الأكاديمي الشامل",
                    badgeText = "${stats.overallAverage.toInt()}% المعدل",
                    icon = Icons.Default.Analytics,
                    iconColor = NeonCyan,
                    gradientColors = listOf(Color(0xFF2193b0), Color(0xFF6dd5ed)),
                    modifier = Modifier.weight(1f),
                    onClickView = { onOpenTab(7) }
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
"""
    
    # Also add the CompactReportLauncherCard Composable at the end
    composable = """
@Composable
fun CompactReportLauncherCard(
    title: String,
    badgeText: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    onClickView: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClickView() }.height(140.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth().fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (badgeText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = iconColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = iconColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
"""
    new_content = content.replace(match.group(1), replacement) + composable
    with open('app/src/main/java/com/example/presentation/reports/ReportsScreen.kt', 'w') as f:
        f.write(new_content)
    print("Successfully replaced ReportCenterLauncherCard with a Grid!")
else:
    print("Could not find the target section")
