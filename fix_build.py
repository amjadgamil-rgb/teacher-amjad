import re

with open("app/build.gradle.kts", "r") as f:
    content = f.read()

pattern = """val keystorePath = System.getenv("KEYSTORE_PATH") ?: "\\${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")"""
      
replacement = """val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      if (file(keystorePath).exists()) {
          storeFile = file(keystorePath)
          storePassword = System.getenv("STORE_PASSWORD")
          keyAlias = "upload"
          keyPassword = System.getenv("KEY_PASSWORD")
      } else {
          // Fallback to debug keystore for local release builds if upload key is missing
          storeFile = file("${rootDir}/debug.keystore")
          storePassword = "android"
          keyAlias = "androiddebugkey"
          keyPassword = "android"
      }"""

content = content.replace(pattern, replacement)

with open("app/build.gradle.kts", "w") as f:
    f.write(content)
