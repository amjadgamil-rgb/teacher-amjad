import re

with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Add necessary imports
imports_to_add = """
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import com.example.domain.model.Student
import com.example.domain.model.Notification
import com.example.domain.model.QuranRecitationRecord
import java.util.Calendar
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
"""

if "import androidx.compose.runtime.mutableStateOf" not in content:
    content = content.replace("import androidx.compose.runtime.Composable", imports_to_add + "\nimport androidx.compose.runtime.Composable")

# Add new components at the end
new_components = """

// ---------------------------------------------------------------------------
// NEW DASHBOARD COMPONENTS
// ---------------------------------------------------------------------------

@Composable
private fun GreetingHeaderSection(
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val user = try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null }
            val displayName = user?.displayName?.removePrefix("TEACHER:") ?: "أستاذ"
            
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val greeting = if (hour in 5..11) "صباح الخير" else if (hour in 12..17) "مساء الخير" else "السلام عليكم"
            val icon = if (hour in 5..17) "☀️" else "🌙"

            Text(
                text = "$greeting، أستاذ $displayName $icon",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "إليك ملخص يومك",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Row {
            IconButton(onClick = onNavigateToSettings) {
                Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل خروج", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchStudentSection(
    students: List<Student>,
    onNavigateToStudentDetail: (String) -> Unit
) {
    var searchQuery by androidx.compose.runtime.remember { mutableStateOf("") }
    
    Column {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("🔎 البحث عن طالب...") },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            colors = TextFieldDefaults.outlinedTextFieldColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                unfocusedBorderColor = Color.Transparent
            )
        )
        
        if (searchQuery.isNotBlank()) {
            val results = students.filter { it.name.contains(searchQuery, ignoreCase = true) }.take(4)
            if (results.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        results.forEach { student ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        searchQuery = ""
                                        onNavigateToStudentDetail(student.id) 
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(student.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.weight(1f))
                                Text(student.classRoom.ifBlank { student.grade }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainStatsSection(
    stats: TeacherDashboardStats,
    quranStats: QuranDashboardStats,
    pendingCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactStatCard(
            modifier = Modifier.weight(1f),
            title = "الطلاب",
            value = if (stats.totalStudents > 0) stats.totalStudents.toString() else "لا بيانات",
            icon = Icons.Default.Groups,
            color = MaterialTheme.colorScheme.primary
        )
        CompactStatCard(
            modifier = Modifier.weight(1f),
            title = "حضور اليوم",
            value = "${stats.attendanceRate.toInt()}%",
            icon = Icons.Default.FactCheck,
            color = SuccessGreen
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactStatCard(
            modifier = Modifier.weight(1f),
            title = "التسميع",
            value = if (quranStats.todaySessionsCount > 0) quranStats.todaySessionsCount.toString() else "لا بيانات",
            icon = Icons.Default.MenuBook,
            color = Color(0xFF64B5F6)
        )
        CompactStatCard(
            modifier = Modifier.weight(1f),
            title = "المهام",
            value = if (pendingCount > 0) pendingCount.toString() else "0",
            icon = Icons.Default.Assignment,
            color = WarningAmber
        )
    }
}

@Composable
private fun CompactStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            }
        }
    }
}

@Composable
private fun TodayAttendanceCompactSection(
    todayAttendance: Map<com.example.domain.model.AttendanceStatus, Int>,
    onNavigateToAttendance: () -> Unit
) {
    val present = todayAttendance[com.example.domain.model.AttendanceStatus.PRESENT] ?: 0
    val absent = todayAttendance[com.example.domain.model.AttendanceStatus.ABSENT] ?: 0
    val late = todayAttendance[com.example.domain.model.AttendanceStatus.LATE] ?: 0
    val excused = todayAttendance[com.example.domain.model.AttendanceStatus.EXCUSED] ?: 0
    val total = present + absent + late + excused

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "📋 حضور اليوم", actionText = "عرض الحضور الكامل", onAction = onNavigateToAttendance)
        
        if (total == 0) {
            EmptyDashboardCard("لا توجد سجلات حضور لليوم")
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AttendanceStatItem("حاضر", present, SuccessGreen)
                    AttendanceStatItem("غائب", absent, MaterialTheme.colorScheme.error)
                    AttendanceStatItem("بعذر", excused, Color(0xFFCE93D8))
                    AttendanceStatItem("متأخر", late, WarningAmber)
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatItem(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NeedsFollowUpSection(
    students: List<FollowUpStudent>,
    onNavigateToStudentDetail: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "⚠️ يحتاجون إلى متابعة")
        
        if (students.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                    Text("ممتاز! لا توجد حالات تحتاج إلى متابعة حاليًا.", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            students.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToStudentDetail(item.student.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.student.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(item.reason, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f))
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRecitationsSection(
    recitations: List<QuranRecitationRecord>,
    students: List<Student>,
    onNavigateToStudentDetail: (String) -> Unit,
    onNavigateToQuran: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "📖 آخر عمليات التسميع", actionText = "عرض سجل التسميع", onAction = onNavigateToQuran)
        
        if (recitations.isEmpty()) {
            EmptyDashboardCard("لا توجد عمليات تسميع حديثة")
        } else {
            recitations.forEach { rec ->
                val student = students.find { it.id == rec.studentId }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { student?.id?.let { onNavigateToStudentDetail(it) } },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF64B5F6).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(rec.score.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF64B5F6))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student?.name ?: "طالب غير معروف", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${rec.effectiveSurahName} (الآيات ${rec.fromAyah}-${rec.toAyah})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(rec.date.takeLast(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingTasksSection(
    tasks: List<PendingTask>,
    onNavigateToAssignments: () -> Unit,
    onNavigateToExams: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "📝 يحتاج إلى متابعة (المهام)")
        
        if (tasks.isEmpty()) {
            EmptyDashboardCard("لا توجد واجبات أو اختبارات تحتاج متابعة")
        } else {
            tasks.forEach { task ->
                val isExam = task.type == "اختبار"
                val color = if (isExam) WarningAmber else Color(0xFFCE93D8)
                val icon = if (isExam) Icons.Default.Quiz else Icons.Default.Assignment
                
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { if (isExam) onNavigateToExams() else onNavigateToAssignments() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                            Text(task.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentNotificationsSection(
    notifications: List<Notification>,
    unreadCount: Int,
    onNavigateToNotifications: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = "🔔 آخر الإشعارات", actionText = "عرض الكل", onAction = onNavigateToNotifications)
        
        if (notifications.isEmpty()) {
            EmptyDashboardCard("لا توجد إشعارات حديثة")
        } else {
            notifications.take(2).forEach { notif ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToNotifications() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape).background(if (!notif.isRead) MaterialTheme.colorScheme.error else Color.Transparent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onAction() }.padding(4.dp)
            )
        }
    }
}

@Composable
private fun EmptyDashboardCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
    ) {
        Box(modifier = Modifier.padding(24.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
"""

with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content + new_components)
