with open("app/src/main/java/com/example/presentation/AppViewModelProvider.kt", "r") as f:
    content = f.read()

new_initializers = """    initializer {
        com.example.presentation.auth.AuthViewModel()
    }
    initializer {
        com.example.presentation.backup.BackupViewModel()
    }
    initializer {
        com.example.presentation.audit.AuditLogViewModel()
    }"""

content = content.replace("    initializer {\n        com.example.presentation.auth.AuthViewModel()\n    }", new_initializers)

with open("app/src/main/java/com/example/presentation/AppViewModelProvider.kt", "w") as f:
    f.write(content)

