import re

with open("app/src/main/java/com/example/presentation/attendance/AttendanceScreen.kt", "r") as f:
    content = f.read()

pattern = r"(@Composable\nfun StudentAttendanceCard\([\s\S]*?fun AttendanceSegmentButton)"

replacement = """@Composable
fun StudentAttendanceCard(
    index: Int,
    student: Student,
    status: AttendanceStatus,
    note: String,
    historicalStat: StudentHistoricalAttendanceStat?,
    onStatusChange: (AttendanceStatus) -> Unit,
    onOpenNote: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val statusName = when (status) {
        AttendanceStatus.PRESENT -> "حاضر"
        AttendanceStatus.ABSENT -> "غائب"
        AttendanceStatus.LATE -> "متأخر"
        AttendanceStatus.EXCUSED -> "بعذر"
    }
    
    val statusColor = when (status) {
        AttendanceStatus.PRESENT -> SuccessGreen
        AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.error
        AttendanceStatus.LATE -> WarningAmber
        AttendanceStatus.EXCUSED -> com.example.ui.theme.NeonBlue
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${student.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Name and Info
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Avatar
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (student.studentNumber.isNotBlank()) {
                            Text(
                                text = "رقم: ${student.studentNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.width(8.dp))

                // Status Dropdown
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { expanded = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusName,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        AttendanceStatus.values().forEach { option ->
                            val optName = when (option) {
                                AttendanceStatus.PRESENT -> "حاضر"
                                AttendanceStatus.ABSENT -> "غائب"
                                AttendanceStatus.LATE -> "متأخر"
                                AttendanceStatus.EXCUSED -> "بعذر"
                            }
                            DropdownMenuItem(
                                text = { Text(optName) },
                                onClick = {
                                    onStatusChange(option)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
            
            // Note and stats Row
            if (note.isNotBlank() || historicalStat != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (historicalStat != null) {
                        val rate = historicalStat.attendanceRate
                        val rateColor = if (rate >= 90f) SuccessGreen else if (rate >= 75f) WarningAmber else MaterialTheme.colorScheme.error
                        Text(
                            text = "نسبة الحضور: ${rate.toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = rateColor,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                        if (note.isNotBlank()) {
                            Text(
                                text = "ملاحظة: $note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                            )
                        }
                        IconButton(onClick = onOpenNote, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = if (note.isNotBlank()) Icons.Default.EditNote else Icons.Outlined.NoteAdd,
                                contentDescription = "ملاحظة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                 // Even if empty, allow adding note
                 Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                     TextButton(onClick = onOpenNote, contentPadding = PaddingValues(0.dp), modifier = Modifier.height(28.dp)) {
                         Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                         Spacer(modifier = Modifier.width(4.dp))
                         Text("إضافة ملاحظة", fontSize = 11.sp)
                     }
                 }
            }
        }
    }
}

@Composable
fun AttendanceSegmentButton"""

content = re.sub(pattern, replacement, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/presentation/attendance/AttendanceScreen.kt", "w") as f:
    f.write(content)
