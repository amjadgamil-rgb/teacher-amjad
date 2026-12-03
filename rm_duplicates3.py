with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
tabs_count = 0
for line in lines:
    if "val tabs = listOf(" in line:
        tabs_count += 1
        if tabs_count > 1:
            continue
    if "var selectedTabIndex by remember" in line:
        if tabs_count > 1: # if we just skipped tabs, skip this too
            tabs_count = 1 # reset to 1
            continue
    new_lines.append(line)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.writelines(new_lines)

