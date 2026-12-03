import re

with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "r") as f:
    content = f.read()

old_when = """        val startDateStr = when (period) {
            com.example.presentation.analytics.DatePeriod.TODAY -> todayStr
            com.example.presentation.analytics.DatePeriod.LAST_7_DAYS -> {
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -7)
                dateFormat.format(c.time)
            }
            com.example.presentation.analytics.DatePeriod.THIS_MONTH,
            com.example.presentation.analytics.DatePeriod.LAST_30_DAYS,
            com.example.presentation.analytics.DatePeriod.THIS_YEAR -> java.util.Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000)
            DatePeriod.CUSTOM -> {
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -30)
                dateFormat.format(c.time)
            }
        }"""

new_when = """        val startDateStr = when (period) {
            com.example.presentation.analytics.DatePeriod.TODAY -> todayStr
            com.example.presentation.analytics.DatePeriod.LAST_7_DAYS -> {
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -7)
                dateFormat.format(c.time)
            }
            com.example.presentation.analytics.DatePeriod.THIS_MONTH,
            com.example.presentation.analytics.DatePeriod.LAST_30_DAYS -> {
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -30)
                dateFormat.format(c.time)
            }
            com.example.presentation.analytics.DatePeriod.THIS_YEAR -> {
                val c = java.util.Calendar.getInstance()
                c.set(java.util.Calendar.DAY_OF_YEAR, 1)
                dateFormat.format(c.time)
            }
            com.example.presentation.analytics.DatePeriod.CUSTOM -> {
                val c = java.util.Calendar.getInstance()
                c.add(java.util.Calendar.DAY_OF_YEAR, -30)
                dateFormat.format(c.time)
            }
        }"""

if old_when in content:
    content = content.replace(old_when, new_when)
else:
    print("WARNING: Could not find the specific when block to replace.")

with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "w") as f:
    f.write(content)

