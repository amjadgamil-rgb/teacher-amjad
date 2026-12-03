import re

with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "r") as f:
    dashboard_screen = f.read()
dashboard_screen = dashboard_screen.replace("DatePeriod.THIS_WEEK", "DatePeriod.LAST_7_DAYS")
with open("app/src/main/java/com/example/presentation/dashboard/DashboardScreen.kt", "w") as f:
    f.write(dashboard_screen)

with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "r") as f:
    dashboard_viewmodel = f.read()

# Fix 'when (period)' in DashboardViewModel
old_dashboard_when = """        return when (period) {
            DatePeriod.TODAY -> Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000)
            DatePeriod.THIS_WEEK -> Date(System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000)
            DatePeriod.THIS_MONTH -> Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
            DatePeriod.LAST_30_DAYS -> Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
            DatePeriod.CUSTOM -> Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000) // Default for custom if not set
        }"""
new_dashboard_when = """        return when (period) {
            DatePeriod.TODAY -> Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000)
            DatePeriod.LAST_7_DAYS -> Date(System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000)
            DatePeriod.THIS_MONTH -> Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
            DatePeriod.LAST_30_DAYS -> Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
            DatePeriod.THIS_YEAR -> Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000)
            DatePeriod.CUSTOM -> Date(System.currentTimeMillis() - 365L * 24 * 60 * 60 * 1000) // Default for custom if not set
        }"""
dashboard_viewmodel = dashboard_viewmodel.replace(old_dashboard_when, new_dashboard_when)
dashboard_viewmodel = dashboard_viewmodel.replace("DatePeriod.THIS_WEEK", "DatePeriod.LAST_7_DAYS")
with open("app/src/main/java/com/example/presentation/dashboard/DashboardViewModel.kt", "w") as f:
    f.write(dashboard_viewmodel)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "r") as f:
    analytics_viewmodel = f.read()

# Find the "when" block again and replace correctly
old_analytics_when = """            DatePeriod.THIS_WEEK -> {
                val currentCal = Calendar.getInstance()
                currentCal.set(Calendar.DAY_OF_WEEK, currentCal.firstDayOfWeek)
                val weekStartStr = dateFormat.format(currentCal.time)
                
                // Prev Week
                currentCal.add(Calendar.WEEK_OF_YEAR, -1)
                val prevWeekStartStr = dateFormat.format(currentCal.time)
                currentCal.add(Calendar.DAY_OF_MONTH, 6)
                val prevWeekEndStr = dateFormat.format(currentCal.time)
                arrayOf(weekStartStr, todayStr, prevWeekStartStr, prevWeekEndStr)
            }"""
            
new_analytics_when = """            DatePeriod.LAST_7_DAYS -> {
                val currentCal = Calendar.getInstance()
                currentCal.add(Calendar.DAY_OF_MONTH, -7)
                val weekStartStr = dateFormat.format(currentCal.time)
                
                // Prev Week
                currentCal.add(Calendar.DAY_OF_MONTH, -7)
                val prevWeekStartStr = dateFormat.format(currentCal.time)
                currentCal.add(Calendar.DAY_OF_MONTH, 6)
                val prevWeekEndStr = dateFormat.format(currentCal.time)
                arrayOf(weekStartStr, todayStr, prevWeekStartStr, prevWeekEndStr)
            }
            DatePeriod.THIS_YEAR -> {
                val currentCal = Calendar.getInstance()
                currentCal.set(Calendar.DAY_OF_YEAR, 1)
                val yearStartStr = dateFormat.format(currentCal.time)
                
                // Prev Year
                currentCal.add(Calendar.YEAR, -1)
                val prevYearStartStr = dateFormat.format(currentCal.time)
                currentCal.set(Calendar.MONTH, Calendar.DECEMBER)
                currentCal.set(Calendar.DAY_OF_MONTH, 31)
                val prevYearEndStr = dateFormat.format(currentCal.time)
                arrayOf(yearStartStr, todayStr, prevYearStartStr, prevYearEndStr)
            }"""
analytics_viewmodel = analytics_viewmodel.replace(old_analytics_when, new_analytics_when)
with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "w") as f:
    f.write(analytics_viewmodel)

