import re

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "r") as f:
    content = f.read()

old_ranges = """            DatePeriod.THIS_WEEK -> {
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

new_ranges = """            DatePeriod.LAST_7_DAYS -> {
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

content = content.replace(old_ranges, new_ranges)

with open("app/src/main/java/com/example/presentation/analytics/TeacherAnalyticsViewModel.kt", "w") as f:
    f.write(content)
