import re

with open('app/src/main/java/com/example/presentation/assignments/AssignmentsScreen.kt', 'r') as f:
    content = f.read()

start_marker = r'                // Status Tabs\n                ScrollableTabRow\('
end_marker = r'                // Class Filter Chips'

match = re.search(f'({start_marker}.*?)({end_marker})', content, re.DOTALL)

if match:
    replacement = """                // Status Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { viewModel.updateSelectedTab(index) },
                            label = { 
                                Text(
                                    text = title, 
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                ) 
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
""" + match.group(2)
    new_content = content[:match.start()] + replacement + content[match.end(2):]
    with open('app/src/main/java/com/example/presentation/assignments/AssignmentsScreen.kt', 'w') as f:
        f.write(new_content)
    print("Fixed tabs successfully.")
else:
    print("Could not find tabs.")
