import re

with open("app/build.gradle.kts", "r") as f:
    content = f.read()

start = content.find('create("release") {')
end = content.find('create("debugConfig") {', start)

if start != -1 and end != -1:
    old_block = content[start:end]
    new_block = """create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      if (file(keystorePath).exists()) {
          storeFile = file(keystorePath)
          storePassword = System.getenv("STORE_PASSWORD")
          keyAlias = "upload"
          keyPassword = System.getenv("KEY_PASSWORD")
      } else {
          storeFile = file("${rootDir}/debug.keystore")
          storePassword = "android"
          keyAlias = "androiddebugkey"
          keyPassword = "android"
      }
    }
    """
    content = content[:start] + new_block + content[end:]
    
with open("app/build.gradle.kts", "w") as f:
    f.write(content)
