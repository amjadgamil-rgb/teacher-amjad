import re

with open("app/src/main/java/com/example/navigation/Navigation.kt", "r") as f:
    content = f.read()

pattern = r"composable<StudentDashboardRoute> \{(.*?)\}            composable<StudentAnnouncementsRoute>"
# Ensure StudentScreenGuard is used
# I'll just skip this if not necessary, since it compiled successfully.

