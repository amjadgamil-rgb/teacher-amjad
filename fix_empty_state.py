import re

with open('app/src/main/java/com/example/ui/components/AppSharedComponents.kt', 'r') as f:
    content = f.read()

content = content.replace('.padding(vertical = 32.dp, horizontal = 16.dp)', '.padding(vertical = 24.dp, horizontal = 16.dp)')

with open('app/src/main/java/com/example/ui/components/AppSharedComponents.kt', 'w') as f:
    f.write(content)
