with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'r') as f:
    content = f.read()

target = """                }
            }
        }


        }
    }
}"""

replacement = """                }
            }
        }
    }
}"""

content = content.replace(target, replacement)

with open('app/src/main/java/com/example/presentation/reports/MonthlyReportsSection.kt', 'w') as f:
    f.write(content)
