import re

with open("firestore.rules", "r") as f:
    content = f.read()

# Submissions Create Rule
sub_create_pattern = r"allow create: if isAuthenticated\(\) && \(\s*isTeacher\(\) \|\|\s*request\.resource\.data\.studentId == request\.auth\.uid \|\|\s*request\.resource\.data\.uid == request\.auth\.uid\s*\);"
sub_create_replacement = """allow create: if isAuthenticated() && (
        isTeacher() ||
        (
          (request.resource.data.studentId == request.auth.uid || request.resource.data.uid == request.auth.uid) &&
          request.resource.data.get('score', null) == null &&
          request.resource.data.get('feedback', null) == null &&
          request.resource.data.get('teacherFeedback', null) == null &&
          request.resource.data.get('teacherNotes', null) == null
        )
      );"""
content = re.sub(sub_create_pattern, sub_create_replacement, content)

# ExamSubmissions Create Rule - Prevent tampering with answers if they are supposed to be empty initially, 
# BUT usually in this app, they submit the whole completed exam at once. If so, they need to submit score. 
# Let's just make sure they can't submit an exam for someone else.
# The current examSubmissions rule checks `studentId == request.auth.uid`.

with open("firestore.rules", "w") as f:
    f.write(content)
