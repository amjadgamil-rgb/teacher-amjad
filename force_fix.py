import re

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "r") as f:
    analytics_viewmodel = f.read()
analytics_viewmodel = analytics_viewmodel.replace("DatePeriod.THIS_WEEK", "DatePeriod.LAST_7_DAYS")
# check if THIS_YEAR is missing in when (period)
if "DatePeriod.THIS_YEAR" not in analytics_viewmodel:
    analytics_viewmodel = analytics_viewmodel.replace(
        "DatePeriod.CUSTOM -> {",
        "DatePeriod.THIS_YEAR -> {\n                val currentCal = java.util.Calendar.getInstance()\n                currentCal.set(java.util.Calendar.DAY_OF_YEAR, 1)\n                val yearStartStr = dateFormat.format(currentCal.time)\n                currentCal.add(java.util.Calendar.YEAR, -1)\n                val prevYearStartStr = dateFormat.format(currentCal.time)\n                currentCal.set(java.util.Calendar.MONTH, java.util.Calendar.DECEMBER)\n                currentCal.set(java.util.Calendar.DAY_OF_MONTH, 31)\n                val prevYearEndStr = dateFormat.format(currentCal.time)\n                arrayOf(yearStartStr, todayStr, prevYearStartStr, prevYearEndStr)\n            }\n            DatePeriod.CUSTOM -> {"
    )
with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "w") as f:
    f.write(analytics_viewmodel)

with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "r") as f:
    dashboard_viewmodel = f.read()

dashboard_viewmodel = dashboard_viewmodel.replace("DatePeriod.THIS_WEEK", "DatePeriod.LAST_7_DAYS")
if "DatePeriod.THIS_YEAR" not in dashboard_viewmodel:
    dashboard_viewmodel = dashboard_viewmodel.replace(
        "DatePeriod.CUSTOM ->",
        "DatePeriod.THIS_YEAR -> java.util.Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000)\n            DatePeriod.CUSTOM ->"
    )

with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "w") as f:
    f.write(dashboard_viewmodel)

