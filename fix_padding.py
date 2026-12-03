with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'r') as f:
    content = f.read()

content = content.replace("contentPadding = PaddingValues(bottom = 24.dp),", "contentPadding = PaddingValues(bottom = 120.dp),")

with open('app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt', 'w') as f:
    f.write(content)
