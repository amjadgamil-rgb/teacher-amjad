import re

with open("firestore.rules", "r") as f:
    content = f.read()

exam_sub_pattern = r"match /examSubmissions/\{submissionId\} \{(.*?)\}\s*match /quiz_attempts/\{attemptId\} \{"

exam_sub_replacement = """match /examSubmissions/{submissionId} {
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
    match /quiz_attempts/{attemptId} {"""

content = re.sub(exam_sub_pattern, exam_sub_replacement, content, flags=re.DOTALL)

with open("firestore.rules", "w") as f:
    f.write(content)

