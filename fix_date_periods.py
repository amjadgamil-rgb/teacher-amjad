import re

with open("app/src/main/java/com/example/presentation/analytics/AnalyticsModels.kt", "r") as f:
    content = f.read()

old_enum = """enum class DatePeriod(val displayName: String) {
    TODAY("اليوم"),
    THIS_WEEK("هذا الأسبوع"),
    THIS_MONTH("هذا الشهر"),
    LAST_30_DAYS("آخر 30 يوماً"),
    CUSTOM("مخصص")
}"""

new_enum = """enum class DatePeriod(val displayName: String) {
    TODAY("اليوم"),
    LAST_7_DAYS("آخر 7 أيام"),
    LAST_30_DAYS("آخر 30 يوماً"),
    THIS_MONTH("هذا الشهر"),
    THIS_YEAR("هذا العام"),
    CUSTOM("مخصص")
}"""

content = content.replace(old_enum, new_enum)

with open("app/src/main/java/com/example/presentation/analytics/AnalyticsModels.kt", "w") as f:
    f.write(content)
