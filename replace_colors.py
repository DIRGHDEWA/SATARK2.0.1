import os
import re

color_mappings = {
    'SatarkNavy': 'LocalSatarkColors.current.primaryText',
    'SatarkSlate': 'LocalSatarkColors.current.secondaryText',
    'SatarkMuted': 'LocalSatarkColors.current.tertiaryText',
    'SatarkBlue': 'LocalSatarkColors.current.primary',
    'SatarkLightBlue': 'LocalSatarkColors.current.primaryLight',
    'SatarkGreen': 'LocalSatarkColors.current.success',
    'SatarkAmber': 'LocalSatarkColors.current.warning',
    'SatarkRed': 'LocalSatarkColors.current.danger',
    'SatarkPage': 'LocalSatarkColors.current.background',
    'SatarkCard': 'LocalSatarkColors.current.surface',
    'SatarkBorder': 'LocalSatarkColors.current.border',
    'Color.White': 'LocalSatarkColors.current.surface',
    'Color.Black': 'LocalSatarkColors.current.primaryText',
    'Color(0xFFF8FAFC)': 'LocalSatarkColors.current.background',
    'Color(0xFF0F172A)': 'LocalSatarkColors.current.primaryText',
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

    # Replace usages
    for key, value in color_mappings.items():
        if not key.startswith('Color'):
            # Just plain replace for variables
            content = re.sub(r'\b' + key + r'\b', value, content)

    # Note: We won't blindly replace Color.White since it might be used correctly (e.g. SOS button text).
    
    with open(filepath, 'w') as f:
        f.write(content)

for root, _, files in os.walk('app/src/main/java/com/example/ui'):
    for file in files:
        if file.endswith('.kt') and 'Theme.kt' not in file and 'Color.kt' not in file and 'SatarkTheme.kt' not in file:
            process_file(os.path.join(root, file))
