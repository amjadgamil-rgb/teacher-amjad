with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "r") as f:
    lines = f.readlines()

for i, line in enumerate(lines):
    if "onNavigateToAnalytics" in line:
        print(f"{i}: {line.strip()}")
