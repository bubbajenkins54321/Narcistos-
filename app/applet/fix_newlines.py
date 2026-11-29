import os
import re

def fix_file(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    # If the file has no newlines or very few newlines relative to length (squashed)
    if content.count('\n') < 10 and len(content) > 200:
        print(f"Fixing squashed file: {filepath}")
        # Insert newlines before common keywords
        keywords = ['package ', 'import ', 'class ', 'object ', 'interface ', 'enum class ', 'data class ', 'val ', 'var ', 'fun ', '@Composable ', 'private ', 'public ', 'sealed interface ', 'companion object ', 'override ', 'init {', 'when (', 'if (', 'for (', 'val uiState', 'Surface(', 'Column(', 'Row(', 'Box(', 'Text(', 'Button(']
        
        # A safer approach: insert newline before these keywords if preceded by alphanumeric or closing brace/paren
        for kw in keywords:
            # Avoid duplicating if already preceded by newline
            pattern = re.compile(r'(?<!\n)(' + re.escape(kw) + ')')
            content = pattern.sub(r'\n\1', content)
            
        # Also fix closing braces
        content = content.replace('}', '}\n')
        content = content.replace('{', '{\n')
        content = content.replace(';', ';\n')
        
        # Clean up multiple newlines
        content = re.sub(r'\n\s*\n\s*\n', '\n\n', content)
        
        with open(filepath, 'w', encoding='utf-8') as f:
        f.write(content)

for root, dirs, files in os.walk('app/src/main/java'):
    for file in files:
        if file.endswith('.kt'):
        fix_file(os.path.join(root, file))

print("Newline fix complete.")
