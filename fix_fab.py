import re

with open('app/src/main/java/com/example/presentation/assignments/AssignmentsScreen.kt', 'r') as f:
    content = f.read()

old_fab = """            FloatingActionButton(
                onClick = onAddAssignmentClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إنشاء واجب", fontWeight = FontWeight.Bold)
                }
            }"""

new_fab = """            ExtendedFloatingActionButton(
                onClick = onAddAssignmentClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إنشاء واجب", fontWeight = FontWeight.Bold) }
            )"""

content = content.replace(old_fab, new_fab)

with open('app/src/main/java/com/example/presentation/assignments/AssignmentsScreen.kt', 'w') as f:
    f.write(content)
