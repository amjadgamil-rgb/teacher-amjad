import re

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

# Add a missing closing brace to QuranRingMonthlyView
content = content.replace('''            }
    }
}''', '''            }
        }
    }
}''')

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
    f.write(content)
