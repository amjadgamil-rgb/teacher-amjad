with open("firestore.rules", "r") as f:
    content = f.read()

new_rules = """
    // -------------------------------------------------------------
    // 18. Backups (Teacher ONLY)
    // -------------------------------------------------------------
    match /backups/{backupId} {
      allow read: if isAuthenticated() && isTeacher() && resource.data.ownerId == request.auth.uid;
      allow create: if isAuthenticated() && isTeacher() && request.resource.data.ownerId == request.auth.uid;
      allow delete: if isAuthenticated() && isTeacher() && resource.data.ownerId == request.auth.uid;
      allow update: if false; // Backups are immutable
    }

    // -------------------------------------------------------------
    // 19. Audit Logs (Teacher ONLY)
    // -------------------------------------------------------------
    match /audit_logs/{logId} {
      allow read: if isAuthenticated() && isTeacher() && resource.data.userId == request.auth.uid;
      allow create: if isAuthenticated() && isTeacher() && request.resource.data.userId == request.auth.uid;
      allow delete, update: if false; // Logs are immutable and cannot be deleted from app
    }
  }
}"""

content = content.replace("  }\n}", new_rules)

with open("firestore.rules", "w") as f:
    f.write(content)
