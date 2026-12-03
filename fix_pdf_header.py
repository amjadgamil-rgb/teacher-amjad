import re
import random
import string

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "r") as f:
    content = f.read()

pattern = r'canvas\.drawText\("اسم الطالب: \$\{student\.name\}", 40f, y \+ 26f, headerPaint\)'

def generate_report_id():
    return ''.join(random.choices(string.ascii_uppercase + string.digits, k=8))

# We will add a report ID and teacher info
new_code = f"""
            val reportId = "REP-" + System.currentTimeMillis().toString().takeLast(6)
            canvas.drawText("معرف التقرير: $reportId", 350f, y + 26f, textPaint)
            canvas.drawText("المعلم: الأستاذ أمجد", 350f, y + 48f, textPaint)
            canvas.drawText("اسم الطالب: ${{student.name}}", 40f, y + 26f, headerPaint)
"""

content = re.sub(pattern, new_code, content)

with open("app/src/main/java/com/example/presentation/reports/ReportExportUtils.kt", "w") as f:
    f.write(content)

