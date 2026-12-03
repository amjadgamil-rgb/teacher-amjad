import re

with open("firestore.rules", "r") as f:
    content = f.read()

quiz_pattern = r"match /quiz_attempts/\{attemptId\} \{(.*?)\}\s*match /quiz_answers/\{answerId\} \{"

quiz_replacement = """match /quiz_attempts/{attemptId} {
      allow read: if isAuthenticated() && (
        isTeacher() || 
        (resource != null && (
          resource.data.studentId == request.auth.uid || 
          resource.data.studentId == request.auth.token.email ||
          resource.data.uid == request.auth.uid
        ))
      );
      allow create: if isAuthenticated() && (
        isTeacher() || 
        request.resource.data.studentId == request.auth.uid ||
        request.resource.data.uid == request.auth.uid
      );
      allow update: if isAuthenticated() && (
        isTeacher() || 
        (
          resource.data.studentId == request.auth.uid &&
          resource.data.status != 'COMPLETED' &&
          (!request.resource.data.diff(resource.data).affectedKeys().hasAny(['teacherNotes', 'feedback']))
        )
      );
      allow delete: if isTeacher();
    }
    match /quiz_answers/{answerId} {"""

content = re.sub(quiz_pattern, quiz_replacement, content, flags=re.DOTALL)

with open("firestore.rules", "w") as f:
    f.write(content)

