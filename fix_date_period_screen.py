import re
with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("DatePeriod.THIS_WEEK", "DatePeriod.LAST_7_DAYS")

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsScreen.kt", "w") as f:
    f.write(content)
