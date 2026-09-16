import os
import re

color_mappings = {
    'SatarkCyan': 'LocalSatarkColors.current.primary',
    'SatarkLightCyan': 'LocalSatarkColors.current.primaryLight',
    'SatarkSafeGreen': 'LocalSatarkColors.current.success',
    'SatarkEmergencyCrimson': 'LocalSatarkColors.current.danger',
    'SatarkWarningAmber': 'LocalSatarkColors.current.warning',
    'SatarkSafetyTeal': 'LocalSatarkColors.current.primary',
    'SatarkText': 'LocalSatarkColors.current.primaryText',
    'SatarkLightCapsule': 'LocalSatarkColors.current.surface',
    'SatarkLightBorder': 'LocalSatarkColors.current.border',
    'SatarkSelectedPill': 'LocalSatarkColors.current.primaryLight',
}

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    # Add import if missing and colors are used
    if 'LocalSatarkColors' not in content:
        needs_import = False
        for key in color_mappings.keys():
            if key in content and not key.startswith('Color'):
                needs_import = True
                break
        
        if needs_import:
            # Insert import after package
            content = re.sub(r'package (.*?)\n', r'package \1\n\nimport com.example.ui.theme.LocalSatarkColors\n', content, count=1)

    # Remove private val color definitions
    content = re.sub(r'private val Satark[a-zA-Z]+ = Color\([^)]+\)\n?', '', content)
    content = re.sub(r'val Satark[a-zA-Z]+ = Color\([^)]+\)\n?', '', content) # just in case

    # Replace usages
    for key, value in color_mappings.items():
        if not key.startswith('Color'):
            # Just plain replace for variables
            content = re.sub(r'\b' + key + r'\b', value, content)

    with open(filepath, 'w') as f:
        f.write(content)

for root, _, files in os.walk('app/src/main/java/com/example/ui'):
    for file in files:
        if file.endswith('.kt') and 'Theme.kt' not in file and 'Color.kt' not in file and 'SatarkTheme.kt' not in file:
            process_file(os.path.join(root, file))
